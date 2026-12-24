// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.format.ingress.v4

import nl.pe1mew.thingsmapper.core.CheckResult
import nl.pe1mew.thingsmapper.core.Position
import nl.pe1mew.thingsmapper.core.WithheldReason
import nl.pe1mew.thingsmapper.testing.exampleMeasurement
import nl.pe1mew.thingsmapper.testing.examplePosition
import kotlin.test.Test
import kotlin.test.assertEquals

/** TC-UP-03: every rule of document 09 §6, at and around its limit. */
class IngressCheckTest {
    private val good = examplePosition().copy(accuracyM = 4.0, hdop = 0.9, satellites = 9)

    private fun check(
        position: Position?,
        experiment: String? = null,
    ): CheckResult {
        val measurement = exampleMeasurement(position = position).copy(experiment = experiment)
        return IngressCheck.evaluate(IngressPayloadBuilder.values(measurement))
    }

    private fun rule(position: Position?) = (check(position) as? CheckResult.Withheld)?.rule

    private fun at(
        lat: Double,
        lon: Double,
    ) = rule(good.copy(lat = lat, lon = lon))

    @Test
    fun judgesTheQualityOfThePosition() {
        assertEquals(listOf(null, null, 1, 1, null), listOf(null, 0, 1, 3, 4).map { rule(good.copy(satellites = it)) })
        val accuracies = listOf(null, 0.0, 15.0, 15.000001, 400.0)
        assertEquals(listOf(null, null, null, 2, 2), accuracies.map { rule(good.copy(accuracyM = it)) })
        assertEquals(listOf(null, null, null, 3), listOf(null, 0.0, 5.0, 5.01).map { rule(good.copy(hdop = it)) })
    }

    @Test
    fun judgesThePlace() {
        assertEquals(4, rule(null))
        assertEquals(4, at(0.0, 5.0))
        assertEquals(listOf(5, 5, null, null), listOf(89.0, -89.0, 88.9999, -88.9999).map { at(it, 5.0) })
        assertEquals(6, at(52.0, 0.0))
        assertEquals(listOf(7, 7, null, null), listOf(180.0, -180.0, 179.9999, -179.9999).map { at(52.0, it) })
        assertEquals(listOf(8, 8, null, null), listOf(at(0.9, -0.9), at(-0.9, 0.5), at(1.0, 0.5), at(0.5, -1.0)))
        assertEquals(9, at(24.35, 24.35))
        assertEquals(10, at(24.36, 24.36))
        assertEquals(11, at(-39.096433, -27.514306))
        assertEquals(null, at(-39.096433, -27.514307))
    }

    /** The server gives the message of the first rule that a measurement breaks. */
    @Test
    fun theFirstRuleCounts() {
        val poor = good.copy(satellites = 2, accuracyM = 30.0, hdop = 9.0, lat = 0.0, lon = 0.0)
        assertEquals(CheckResult.Withheld(1, WithheldReason.SATELLITES, "2"), check(poor))
        assertEquals(CheckResult.Withheld(2, WithheldReason.ACCURACY, "30.0"), check(poor.copy(satellites = 9)))
        val nowhere = good.copy(lat = 0.0, lon = 0.0)
        assertEquals(CheckResult.Withheld(4, WithheldReason.POSITION, "0.0, 0.0"), check(nowhere))
        assertEquals(CheckResult.Withheld(3, WithheldReason.HDOP, "9.0"), check(nowhere.copy(hdop = 9.0)))
    }

    /** The server keeps an experiment apart and does not judge it; an empty name is none. */
    @Test
    fun anExperimentIsNotJudged() {
        val poor = good.copy(satellites = 2)
        assertEquals(CheckResult.Pass, check(poor, "test"))
        assertEquals(1, (check(poor, "") as CheckResult.Withheld).rule)
    }
}
