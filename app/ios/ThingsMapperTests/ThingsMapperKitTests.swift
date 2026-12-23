// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

import ThingsMapperKit
import XCTest

/// TC-IO-02, run inside the app of each edition.
final class ThingsMapperKitTests: XCTestCase {
    func testVersionIsThatOfTheApp() throws {
        let app = try XCTUnwrap(Bundle.main.infoDictionary?["CFBundleShortVersionString"] as? String)
        let kotlin = BuildInfo.shared.VERSION
        XCTAssertTrue(kotlin == app || kotlin == "\(app)-SNAPSHOT", "app \(app), Kotlin \(kotlin)")
    }

    func testCoreFunctionGivesTheKnownResult() {
        XCTAssertEqual(SignalLevel.shared.dbm(rssi: -120, snr: -7.5), -127.5)
        XCTAssertEqual(SignalLevel.shared.dbm(rssi: -80, snr: 9), -80)
    }

    /// The expected edition follows from the bundle id, not from the setting that Gradle gets.
    func testEditionBelongsToTheBundle() throws {
        let editions = ["nl.pe1mew.thingsmapper": "free", "nl.pe1mew.thingsmapper.paid": "paid"]
        let bundle = try XCTUnwrap(Bundle.main.bundleIdentifier)
        XCTAssertEqual(BuildInfo.shared.EDITION, editions[bundle], bundle)
    }
}
