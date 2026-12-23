// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

import SwiftUI
import ThingsMapperKit

/// Placeholder until the iOS shell of phase 4 (WP-4.1). The version and the level
/// come from Kotlin, which proves the link to the shared libraries (ADR-0010 D6).
struct SkeletonView: View {
    private let rssi = -120.0
    private let snr = -7.5

    var body: some View {
        VStack(spacing: 12) {
            Text(verbatim: "Things Mapper").font(.title)
            Text(verbatim: "\(BuildInfo.shared.VERSION) (\(BuildInfo.shared.GIT_SHA)), \(BuildInfo.shared.EDITION)")
            Text(verbatim: "RSSI \(rssi) dBm, SNR \(snr) dB: level \(SignalLevel.shared.dbm(rssi: rssi, snr: snr)) dBm")
        }
        .multilineTextAlignment(.center)
        .padding()
    }
}
