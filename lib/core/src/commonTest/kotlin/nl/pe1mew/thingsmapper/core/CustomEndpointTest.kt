// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlinx.coroutines.test.TestResult
import kotlinx.coroutines.test.runTest
import nl.pe1mew.thingsmapper.testing.MemorySecrets
import nl.pe1mew.thingsmapper.testing.MemorySettings
import nl.pe1mew.thingsmapper.testing.exampleSession
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull

/** FDS-10.4. */
class CustomEndpointTest {
    private val stored = mutableMapOf<String, String>()
    private val secrets = MemorySecrets()
    private val endpoint = CustomEndpoint(MemorySettings(stored), secrets)

    private fun input(
        url: String = "https://example.test/hook/t0ken?a=b",
        vararg headers: Pair<String, String>,
    ) = EndpointInput(Secret(url), headers = headers.map { HttpHeader(it.first, Secret(it.second)) })

    private suspend fun headers(experiment: String? = null) =
        checkNotNull(endpoint.read())
            .headersFor(exampleSession().copy(experimentName = experiment))
            .map { it.name to it.value.reveal() }

    @Test
    fun hasNoAddressAtFirst(): TestResult = runTest { assertNull(endpoint.read()) }

    /** TC-UP-08, REQ-F-170: what may be a token stands in the secure storage only. */
    @Test
    fun keepsItsSecretsApart(): TestResult =
        runTest {
            val headers = input(headers = arrayOf("X-Key" to "k3y", "X-Name" to "n4me")).headers
            endpoint.save(input().copy(auth = EndpointAuth.BEARER, credentials = Secret("b34rer"), headers = headers))
            assertEquals("https://example.test/hook/t0ken?a=b", endpoint.read()?.url?.reveal())
            assertEquals(listOf("Authorization" to "Bearer b34rer", "X-Key" to "k3y", "X-Name" to "n4me"), headers())
            val file = "$stored ${endpoint.config} ${endpoint.read()}"
            listOf("t0ken", "b34rer", "k3y", "n4me").forEach { assertFalse(it in file, it) }
            assertEquals(4, secrets.names.size)
        }

    /** To change it: the user sees again what was given. */
    @Test
    fun givesBackWhatWasGiven(): TestResult =
        runTest {
            assertEquals(EndpointInput(Secret("")), endpoint.input())
            val given = input(headers = arrayOf("X-Key" to "k3y"))
            val all =
                listOf(
                    given,
                    given.copy(auth = EndpointAuth.BASIC, credentials = Secret("user:pw")),
                    EndpointInput(Secret("http://example.test"), insecureAcknowledged = true),
                )
            for (one in all) {
                endpoint.save(one)
                assertEquals(one, endpoint.input())
            }
            endpoint.save(given)
            secrets.delete(SecretRef("upload.custom.header.x-key"))
            assertEquals(
                "",
                endpoint
                    .input()
                    .headers
                    .single()
                    .value
                    .reveal(),
            )
            assertFalse(endpoint.isFixed)
        }

    @Test
    fun basicIsUserAndPassword(): TestResult =
        runTest {
            endpoint.save(input().copy(auth = EndpointAuth.BASIC, credentials = Secret("user:pässword")))
            assertEquals(listOf("Authorization" to "Basic dXNlcjpww6Rzc3dvcmQ="), headers())
        }

    /** A secret that is no longer used does not stay behind. */
    @Test
    fun whatIsTakenAwayIsGone(): TestResult =
        runTest {
            val headers = arrayOf("X-A" to "1", "X-B" to "2")
            endpoint.save(input(headers = headers).copy(auth = EndpointAuth.BEARER, credentials = Secret("x")))
            endpoint.save(input("https://example.test", "x-b" to "3"))
            assertEquals(listOf("x-b" to "3"), headers())
            assertEquals(2, secrets.names.size)
        }

    /** TC-UP-18. */
    @Test
    fun theNameOfTheExperimentStandsInAHeader(): TestResult =
        runTest {
            endpoint.save(
                input(headers = arrayOf("TTNMAPPERORG-EXPERIMENT" to "{experiment}", "X" to "a-{experiment}")),
            )
            assertEquals(listOf("test 1", "a-test 1"), headers("test 1").map { it.second })
            assertEquals(listOf("", "a-"), headers(null).map { it.second })
            // Other characters cannot stand in a header
            assertEquals("Drenthe%0A%C3%A9", headers("Drenthe\né").first().second)
        }

    @Test
    fun findsWhatIsWrong(): TestResult =
        runTest {
            fun problems(input: EndpointInput) = input.problems()
            assertEquals(emptySet(), problems(input()))
            listOf(
                "",
                "example.test",
                "ftp://example.test",
                "https://",
                "https://user:pw@example.test",
                "https://a b",
            ).forEach {
                assertEquals(setOf(EndpointProblem.URL), problems(input(it)), it)
            }
            val plain = input("http://192.0.2.1:8080/up")
            assertEquals(setOf(EndpointProblem.NOT_ENCRYPTED), problems(plain))
            assertEquals(emptySet(), problems(plain.copy(insecureAcknowledged = true)))
            assertEquals(setOf(EndpointProblem.CREDENTIALS), problems(input().copy(auth = EndpointAuth.BEARER)))
            val basic = input().copy(auth = EndpointAuth.BASIC, credentials = Secret("no colon"))
            assertEquals(setOf(EndpointProblem.CREDENTIALS), problems(basic))
            listOf("", "X Y", "X:Y", "Content-Type", "user-agent").forEach {
                assertEquals(setOf(EndpointProblem.HEADER_NAME), problems(input(headers = arrayOf(it to "v"))), it)
            }
            val twice = input(headers = arrayOf("X-A" to "1", "x-a" to "2"))
            assertEquals(setOf(EndpointProblem.HEADER_NAME), problems(twice))
            val broken = input(headers = arrayOf("X-A" to "1\r\nX-B: 2"))
            assertEquals(setOf(EndpointProblem.HEADER_VALUE), problems(broken))
            assertFailsWith<IllegalArgumentException> { endpoint.save(broken) }
            assertNull(endpoint.read())
        }
}
