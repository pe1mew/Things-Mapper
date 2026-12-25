// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.format.tts

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.test.TestResult
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import nl.pe1mew.thingsmapper.core.HttpAnswer
import nl.pe1mew.thingsmapper.core.KeyAnswer
import nl.pe1mew.thingsmapper.core.ProfileField
import nl.pe1mew.thingsmapper.core.Secret
import nl.pe1mew.thingsmapper.testing.ScriptedHttp
import nl.pe1mew.thingsmapper.testing.uploadAnswer
import kotlin.test.Test
import kotlin.test.assertEquals

/** TC-PR-14: the answers have the shape of `lorawan-stack` `8647e9f5aa`, the refusal that of `eu1` in December 2026. */
class TtsKeyLookupTest {
    private val network = "eu1.cloud.thethings.network"
    private val asked = mutableListOf<Pair<String, Map<String, String>>>()

    private fun check(
        expected: KeyAnswer,
        answer: HttpAnswer,
        host: String = network,
    ): TestResult =
        runTest {
            val http = ScriptedHttp()
            http.onGet = { url, headers -> answer.also { asked += url to headers } }
            assertEquals(expected, TtsKeyLookup(http).ask(host, Secret("NNSXS.KEY")))
        }

    private fun of(
        owner: String,
        vararg rights: String,
    ) = uploadAnswer(
        200,
        """{"api_key":{"api_key":{"id":"ID","rights":[${rights.joinToString {
            "\"$it\""
        }}]},"entity_ids":{$owner}},""" +
            """"universal_rights":{}}""",
    )

    private val mine = """"application_ids":{"application_id":"my-app"}"""

    private fun application(
        canRead: Boolean,
        tenant: String? = "ttn",
    ) = KeyAnswer.Application(
        listOfNotNull(ProfileField.APPLICATION_ID to "my-app", tenant?.let { ProfileField.TENANT_ID to it }).toMap(),
        canRead,
    )

    private fun refusal(name: String) =
        uploadAnswer(
            401,
            """{"code":16,"message":"error:pkg/identityserver:$name","details":[{"@type":"type.googleapis.com/""" +
                """ttn.lorawan.v3.ErrorDetails","namespace":"pkg/identityserver","name":"$name","code":16}]}""",
        )

    @Test
    fun asksTheServerItselfWithTheKeyInTheHeader(): TestResult {
        val result = check(application(canRead = true), of(mine, "RIGHT_APPLICATION_TRAFFIC_READ"))
        assertEquals(
            listOf("https://$network/api/v3/auth_info" to mapOf("Authorization" to "Bearer NNSXS.KEY")),
            asked,
        )
        return result
    }

    @Test
    fun theWholeApplicationIncludesReading() = check(application(true), of(mine, "RIGHT_APPLICATION_ALL"))

    @Test
    fun linkingIncludesReading() = check(application(true), of(mine, "RIGHT_APPLICATION_LINK"))

    @Test
    fun allRightsIncludeReading() = check(application(true), of(mine, "RIGHT_ALL"))

    @Test
    fun otherRightsDoNot() =
        check(application(canRead = false), of(mine, "RIGHT_APPLICATION_INFO", "RIGHT_APPLICATION_TRAFFIC_UP_WRITE"))

    @Test
    fun theTenantOfTheCloudStandsInItsAddress() =
        check(application(true, "my-tenant"), of(mine, "RIGHT_ALL"), "My-Tenant.eu1.cloud.thethings.industries")

    @Test
    fun anotherServerDoesNotTellItsTenant() = check(application(true, null), of(mine, "RIGHT_ALL"), "lora.example.org")

    @Test
    fun anAddressOfTheCloudWithoutTenantTellsNone() =
        check(application(true, null), of(mine, "RIGHT_ALL"), "eu1.cloud.thethings.industries")

    @Test
    fun aKeyOfAUserIsNoKeyOfAnApplication() =
        check(KeyAnswer.OtherOwner, of(""""user_ids":{"user_id":"me"}""", "RIGHT_ALL"))

    @Test
    fun aTokenIsNoKeyOfAnApplication() =
        check(KeyAnswer.OtherOwner, uploadAnswer(200, """{"oauth_access_token":{"user_ids":{"user_id":"me"}}}"""))

    @Test
    fun aKeyMayBeOfAnotherServer() = check(KeyAnswer.Unknown, refusal("api_key_not_found"))

    @Test
    fun aKeyMayHaveExpired() = check(KeyAnswer.Expired, refusal("api_key_expired"))

    @Test
    fun aRefusalWithoutReasonIsAnUnknownKey() = check(KeyAnswer.Unknown, uploadAnswer(401, "no"))

    @Test
    fun aPageThatAsksToLogInIsNoAnswer() = check(KeyAnswer.NoAnswer, uploadAnswer(200, "<html>", "text/html"))

    @Test
    fun anotherServiceIsNoAnswer() = check(KeyAnswer.NoAnswer, uploadAnswer(200, """{"ok":true}"""))

    @Test
    fun aFaultOfTheServerIsNoAnswer() = check(KeyAnswer.NoAnswer, uploadAnswer(503, """{"api_key":{}}"""))

    @Test
    fun aRedirectIsNotFollowed() = check(KeyAnswer.NoAnswer, uploadAnswer(302))

    @Test
    fun noConnectionIsNoAnswer() = check(KeyAnswer.NoAnswer, HttpAnswer.NoAnswer("Timeout"))

    @OptIn(ExperimentalCoroutinesApi::class) // currentTime
    @Test
    fun waitsTenSeconds(): TestResult =
        runTest {
            val http = ScriptedHttp().apply { onGet = { _, _ -> awaitCancellation() } }
            assertEquals(KeyAnswer.NoAnswer, TtsKeyLookup(http).ask(network, Secret("k")))
            assertEquals(10_000, currentTime)
        }
}
