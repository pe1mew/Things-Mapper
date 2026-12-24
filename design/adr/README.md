# Architecture decision records

One file per lasting decision. Format: context → drivers → options →
decision → consequences. Status values: *Proposed*, *Accepted*,
*Superseded by ADR-nnnn*.

| ADR | Title | Status |
|---|---|---|
| [ADR-0001](ADR-0001-license.md) | Licence: GPL-3.0-only | Accepted, amended by ADR-0007; upstream permission recorded 2026-12-19 |
| [ADR-0002](ADR-0002-technology-stack.md) | Technology stack: Kotlin Multiplatform + Compose Multiplatform | Accepted |
| [ADR-0003](ADR-0003-map-rendering.md) | Map rendering: own raster renderer with `DrawTarget`, MapComposeMP fallback | Accepted (spike-gated) |
| [ADR-0004](ADR-0004-car-platform.md) | Car platform: Android Auto via Car App Library, POI category, IoT fallback | Accepted, amended by ADR-0007 (Paid edition only) |
| [ADR-0005](ADR-0005-storage-and-outbox.md) | Storage: SQLDelight with transactional outbox | Accepted |
| [ADR-0006](ADR-0006-mqtt-client.md) | MQTT client: port with HiveMQ MQTT Client implementation | Accepted |
| [ADR-0007](ADR-0007-editions-and-monetisation.md) | Editions: Free with ads, Paid without ads and with Android Auto | Accepted (sponsor catalogue; licence route L-A with additional permission); timing amended by ADR-0012 |
| [ADR-0008](ADR-0008-cost-awareness-and-support.md) | Cost awareness and voluntary support; Paid price €6; no commercial services | Accepted; timing amended by ADR-0012 |
| [ADR-0009](ADR-0009-shared-libraries.md) | Shared code as libraries in a build of their own (`lib/`), reused by the shells in `app/` | Accepted, D7 amended by ADR-0010, D1 and D3 by ADR-0014; the replay tool outside `app/` (2026-12-22) |
| [ADR-0010](ADR-0010-ios-development-setup.md) | iOS development setup: `app/ios-kit` + XcodeGen project in `app/ios/`, direct integration, two edition targets, skeleton in CI from WP-2.1 | Accepted |
| [ADR-0011](ADR-0011-linking-without-typed-key.md) | Linking a device without typing an API key: paste only the key and let the app look up the rest (`auth_info`), *Sign in with The Things Network* creating a read-only key (deferred), profile transfer with the key by choice; sign-in as The Things Stack's CLI rejected | Accepted (closes OP-13; sign-in D2 deferred, outside the critical path) |
| [ADR-0012](ADR-0012-standalone-survey-tool.md) | A standalone survey tool: uploads optional and the only connection to ttnmapper.org (D5), nothing waits for an upload service; release 1.0 is the Free build on Android without money features; uplink-message format for the custom endpoint; upload gate before WP-2.8 | Accepted; amended 2026-12-22 (D5) |
| [ADR-0013](ADR-0013-things-mapper-proxy.md) | Things Mapper proxy: a self-hosted server in its own repository takes uplinks from ChirpStack's HTTP integration and The Things Stack's webhooks and serves them over HTTPS, MQTT optional, to the apps that name the stream with its stream code; closed by default, no answer without an allowed code; uplinks only, no public instance | Accepted (closes OP-15) |
| [ADR-0014](ADR-0014-interfaces-as-modules.md) | Every interface a module of its own — network sources, nodes, upload targets, position sources, the power supply — selected by the build; instances per binding, so several nodes, each with its own network server and targets, can run later | Accepted, D4 amended by ADR-0016, D6 (position sources) added 2026-12-22, D7 (power supply, further devices) 2026-12-23 |
| [ADR-0015](ADR-0015-controlled-node.md) | A node controlled from the app, after release 1.0: a separate node with its own controller does the LoRaWAN work, over USB first and Bluetooth LE second; the app decides when it sends and joins both views, so uplinks not heard and downlinks are recorded; the airtime budget follows the network; a trial without app code comes first | Accepted, D2 and D10 amended by ADR-0016; D8 changed, D11 (set-up through the mapper), D12 (duty cycle switch) and D13 (ADR by the way of measuring) added 2026-12-23, D14 (channel choice and channel test) 2026-12-24 (OP-17 open for the trial and the firmware) |
| [ADR-0016](ADR-0016-node-interface.md) | One node interface; the mapper is independent of the node (foundation principle): an unconnected node that travels along is the base case, and the LoRaWAN stack and the radio of a connected node stay in a program or a node of their own, so that they can be exchanged without a change in the mapper | Accepted; the contract is [document 11](../11-node-interface.md) |

To add one: copy the structure of ADR-0006, take the next number, link it
from the TDS where the decision applies, and add a row here.
