// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.desktop

import nl.pe1mew.thingsmapper.core.Secret
import nl.pe1mew.thingsmapper.core.SecretRef
import org.freedesktop.dbus.DBusPath
import org.freedesktop.dbus.Struct
import org.freedesktop.dbus.Tuple
import org.freedesktop.dbus.annotations.DBusInterfaceName
import org.freedesktop.dbus.annotations.Position
import org.freedesktop.dbus.connections.impl.DBusConnection
import org.freedesktop.dbus.connections.impl.DBusConnectionBuilder
import org.freedesktop.dbus.exceptions.DBusException
import org.freedesktop.dbus.exceptions.DBusExecutionException
import org.freedesktop.dbus.interfaces.DBusInterface
import org.freedesktop.dbus.interfaces.Properties
import org.freedesktop.dbus.messages.MethodCall
import org.freedesktop.dbus.types.Variant
import kotlin.io.path.Path
import kotlin.io.path.exists

private const val SERVICE = "org.freedesktop.secrets"
private const val NOTHING = "/"

/** A keyring that starts only when it is asked for may never answer; the start of the app cannot wait for that. */
private const val ANSWER_MS = 5_000L

/** The keyring of the desktop did not do what it was asked. */
internal class KeyringException(
    cause: Exception,
) : Exception(cause)

/** Every call may throw a [KeyringException]. */
internal interface Keyring : AutoCloseable {
    fun put(
        ref: SecretRef,
        value: Secret,
    )

    fun get(ref: SecretRef): Secret?

    fun delete(ref: SecretRef)
}

/** The standard keyring of the user, by the Secret Service specification 0.2, such as GNOME Keyring (TDS-5.4). */
internal class SecretServiceKeyring private constructor(
    private val bus: DBusConnection,
    private val session: DBusPath,
    private val collection: DBusPath,
) : Keyring {
    private val items = bus.getRemoteObject(SERVICE, collection.path, SecretCollection::class.java)

    override fun put(
        ref: SecretRef,
        value: Secret,
    ) = asked {
        val properties =
            mapOf<String, Variant<*>>(
                "org.freedesktop.Secret.Item.Label" to Variant("Things Mapper: ${ref.value}"),
                "org.freedesktop.Secret.Item.Attributes" to Variant(attributes(ref), "a{ss}"),
            )
        val bytes = value.reveal().encodeToByteArray()
        val secret = SecretValue(session, ByteArray(0), bytes, "text/plain; charset=utf8")
        val made = items.CreateItem(properties, secret, true)
        check(made.item.path != NOTHING) { "the keyring asks a question first" }
    }

    override fun get(ref: SecretRef): Secret? =
        asked {
            find(ref).firstOrNull()?.let { Secret(item(it).GetSecret(session).value.decodeToString()) }
        }

    override fun delete(ref: SecretRef) = asked { find(ref).forEach { item(it).Delete() } }

    override fun close() = bus.close()

    private fun find(ref: SecretRef): List<DBusPath> = items.SearchItems(attributes(ref))

    private fun item(path: DBusPath) = bus.getRemoteObject(SERVICE, path.path, SecretItem::class.java)

    private fun attributes(ref: SecretRef) = mapOf("application" to "thingsmapper", "name" to ref.value)

    companion object {
        /**
         * Null without a keyring, and when it is locked: opening it takes a question to the user, which a
         * device without a keyboard could not answer.
         */
        fun open(address: String? = sessionBus()): SecretServiceKeyring? {
            if (address == null) return null
            MethodCall.setDefaultTimeout(ANSWER_MS)
            val bus =
                try {
                    DBusConnectionBuilder.forAddress(address).withShared(false).build()
                } catch (_: DBusException) {
                    null
                }
            return bus?.let { connection -> open(connection) ?: null.also { connection.close() } }
        }

        /**
         * Where the system says that it is; null without one. The library would go on and look for it by the name of
         * the computer, and asking the network for that can take minutes.
         */
        internal fun sessionBus(environment: (String) -> String? = System::getenv): String? =
            environment("DBUS_SESSION_BUS_ADDRESS")?.ifBlank { null }
                ?: environment("XDG_RUNTIME_DIR")
                    ?.let { Path(it, "bus") }
                    ?.takeIf { it.exists() }
                    ?.let { "unix:path=$it" }

        private fun open(bus: DBusConnection): SecretServiceKeyring? =
            try {
                asked {
                    val service = bus.getRemoteObject(SERVICE, "/org/freedesktop/secrets", SecretService::class.java)
                    val collection = service.ReadAlias("default")
                    val isOpen =
                        collection.path != NOTHING &&
                            !bus
                                .getRemoteObject(SERVICE, collection.path, Properties::class.java)
                                .Get<Boolean>("org.freedesktop.Secret.Collection", "Locked")
                    if (isOpen) {
                        SecretServiceKeyring(
                            bus,
                            service.OpenSession("plain", Variant("")).session,
                            collection,
                        )
                    } else {
                        null
                    }
                }
            } catch (_: KeyringException) {
                null
            }

        private fun <T> asked(question: () -> T): T =
            try {
                question()
            } catch (e: DBusException) {
                throw KeyringException(e)
            } catch (e: DBusExecutionException) {
                throw KeyringException(e)
            } catch (e: IllegalStateException) {
                throw KeyringException(e)
            }
    }
}

// The names, capitals included, are those of the specification
@Suppress("FunctionName", "ktlint:standard:function-naming")
@DBusInterfaceName("org.freedesktop.Secret.Service")
internal interface SecretService : DBusInterface {
    fun OpenSession(
        algorithm: String,
        input: Variant<*>,
    ): OpenedSession

    fun ReadAlias(name: String): DBusPath
}

@Suppress("FunctionName", "ktlint:standard:function-naming")
@DBusInterfaceName("org.freedesktop.Secret.Collection")
internal interface SecretCollection : DBusInterface {
    fun SearchItems(attributes: Map<String, String>): List<DBusPath>

    fun CreateItem(
        properties: Map<String, Variant<*>>,
        secret: SecretValue,
        replace: Boolean,
    ): MadeItem
}

@Suppress("FunctionName", "ktlint:standard:function-naming")
@DBusInterfaceName("org.freedesktop.Secret.Item")
internal interface SecretItem : DBusInterface {
    fun GetSecret(session: DBusPath): SecretValue

    fun Delete(): DBusPath
}

internal class OpenedSession(
    @field:Position(0) val output: Variant<*>,
    @field:Position(1) val session: DBusPath,
) : Tuple()

internal class MadeItem(
    @field:Position(0) val item: DBusPath,
    @field:Position(1) val prompt: DBusPath,
) : Tuple()

@Suppress("MagicNumber") // The places of the four members
internal class SecretValue(
    @field:Position(0) val session: DBusPath,
    @field:Position(1) val parameters: ByteArray,
    @field:Position(2) val value: ByteArray,
    @field:Position(3) val contentType: String,
) : Struct()
