// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import nl.pe1mew.thingsmapper.testing.ScriptedNetwork
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** FDS-1.2 and FDS-1.4 as the editor uses them. */
class ProfileLinkingTest {
    private val type = NetworkServerType.TTS_V3
    private val key = Secret("a-long-key")

    /** Answers in turn, and then goes on with the last. */
    private class Lookup(
        private vararg val answers: KeyAnswer,
    ) : KeyLookup {
        val asked = mutableListOf<Pair<String, Secret>>()

        override suspend fun ask(
            host: String,
            key: Secret,
        ): KeyAnswer {
            asked += host to key
            return answers[(asked.size - 1).coerceAtMost(answers.lastIndex)]
        }
    }

    private fun MapperBed.use(lookup: KeyLookup) {
        modules =
            listOf(
                object : NetworkSourceModule by network {
                    override fun keyLookup(http: HttpPort) = lookup
                },
            )
    }

    @Test
    fun asksOnceForAKeyAndAHost() =
        onMapper {
            val lookup = Lookup(KeyAnswer.Unknown)
            use(lookup)
            val linking = app.linking()
            assertTrue(linking.knowsKeys(type))
            repeat(2) { assertEquals(KeyAnswer.Unknown, linking.ask(type, "eu1", key)) }
            assertEquals(listOf("eu1" to key), lookup.asked)
            linking.ask(type, "nam1", key)
            linking.ask(type, "eu1", Secret("other"))
            assertEquals(3, lookup.asked.size)
        }

    @Test
    fun asksAgainWhenThereWasNoAnswer() =
        onMapper {
            val lookup = Lookup(KeyAnswer.NoAnswer, KeyAnswer.Expired)
            use(lookup)
            val linking = app.linking()
            val answers = List(3) { linking.ask(type, "eu1", key) }
            assertEquals(listOf(KeyAnswer.NoAnswer, KeyAnswer.Expired, KeyAnswer.Expired), answers)
            assertEquals(2, lookup.asked.size)
        }

    @Test
    fun aKindOfServerThatCannotTellIsNotAsked() =
        onMapper {
            modules = listOf(ScriptedNetwork())
            assertFalse(app.linking().knowsKeys(type))
            assertFalse(app.linking().knowsKeys(NetworkServerType.CHIRPSTACK_V4))
            assertEquals(KeyAnswer.NoAnswer, app.linking().ask(type, "eu1", key))
        }

    /** A key that is only tried stands in no store, and yet must not reach the log. */
    @Test
    fun aKeyThatIsTriedStaysOutOfTheDiagnostics() =
        onMapper {
            use(Lookup(KeyAnswer.Unknown))
            app.linking().ask(type, "eu1", key)
            app.linking().test(profile, Secret("tested-key"))
            app.diagnostics.record(EventType.LINK_FAILED, "refused a-long-key and tested-key")
            pass()
            assertEquals(listOf("LINK Failed: refused *** and ***"), log())
        }

    @Test
    fun aTestListensToTheWholeApplicationAndStoresNothing() =
        onMapper {
            val states = mutableListOf<ConnectionTestState>()
            later { app.linking().test(profile, key).collect { states += it } }
            assertEquals(LinkState.Connected, states.last().link)
            assertTrue(secrets.names.isEmpty())
            assertEquals(1, network.links.size)
        }
}
