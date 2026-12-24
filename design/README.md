# Things Mapper — design documents

This folder holds the phase 1 deliverables of the Things Mapper project: the
evaluation of the original TTN Mapper Android app and the requirements and
designs of its multi-platform remake.

## Documents

| # | Document | Purpose | Status |
|---|---|---|---|
| 01 | [Evaluation of TTN Mapper Android v3](01-evaluation.md) | What the original does, how it is built, what is good, what is not; keep / change / drop per feature | Draft |
| 02 | [Requirements and targets](02-requirements.md) | Stakeholders, scope, platform targets, numbered requirements (functional, non-functional, constraints), success targets | Draft |
| 03 | [Functional design specification (FDS)](03-fds.md) | Functions of the system, their behaviour, rules, data contracts, state machines, error handling — independent of technology | Draft |
| 04 | [GUI design](04-gui-design.md) + [`gui/`](gui/) | Design principles, information architecture, screen inventory and wireframes per form factor, navigation, theming, accessibility | Draft |
| 05 | [Technical design specification (TDS)](05-tds.md) | Architecture, modules, interfaces, data model, protocol adapters, map renderer, platform shells, security, build and release | Draft |
| 06 | [Test plan](06-test-plan.md) | Strategy, environments, test data, test case catalogue traced to requirements, field test protocol, exit criteria | Draft |
| 07 | [Implementation plan](07-implementation-plan.md) | Phases, milestones, work packages, dependencies, risks, release strategy | Draft |
| 08 | [Costs and funding](08-costs-and-funding.md) | Investments, recurring costs, income per sale, break-even, published funding data | Draft |
| 09 | [Interface contract: ttnmapper.org `/android/v4`](09-ttnmapper-v4-contract.md) | The upload endpoint as the server implements it: members and types, validation rules, responses, network ids, client obligations | Draft |
| 10 | Interface contract: Things Mapper proxy (not yet written) | Pins a released version of the contract that the proxy repository ([`pe1mew/Things-Mapper-proxy`](https://github.com/pe1mew/Things-Mapper-proxy)) owns — endpoint, header, answers, cursor and retention (ADR-0013 D9); written in WP-4.6 | Planned |
| 11 | [Interface contract: node interface](11-node-interface.md) | The one interface between the mapper and a connected node, whatever its LoRaWAN stack, radio and connection: lines, messages, times, duties of both sides, example (ADR-0016); with a [schema](node-interface.schema.json) and the [example lines](node-interface.examples.txt) as files. Also for authors of a node | Draft |
| 12 | [Interface contract: power status](12-power-status.md) | How a UPS, whatever its board, tells the kiosk that it runs on battery or shuts down (ADR-0014 D7) | Draft |
| 13 | [Interface contract: GNSS receiver](13-gnss-receiver.md) | Which NMEA sentences the mapper reads from a receiver on a serial port and how they become a position, who may read the port, and which height the mapper means (ADR-0014 D6, D7) | Draft |
| — | [Design reviews](reviews/) | One file per review: findings, the maintainer's decisions and where each was worked in; the first is [2026-12-22](reviews/2026-12-22-design-review.md) | — |
| ADR | [Architecture decision records](adr/) | One file per lasting decision: context, options, decision, consequences | — |

Each document's current revision is in the revision table in its header.

Reading order for a newcomer: 01 → 02 → 03 → 04 → 05 → 06 → 07 → 08; 09 is a
reference for the upload interface, read with FDS §3.4, 11 the one for
whoever builds a connected node, 12 the one for whoever connects a UPS, and
13 the one for whoever connects a GNSS receiver.
The ADRs are referenced from the TDS where a decision matters.

## Conventions

### Identifiers and traceability

| Prefix | Meaning | Defined in | Referenced from |
|---|---|---|---|
| `EVAL-nn` | Evaluation finding | 01 | 02 (rationale of requirements) |
| `REQ-F-nnn` | Functional requirement | 02 | 03, 05, 06 |
| `REQ-NF-nnn` | Non-functional requirement (performance, reliability, security, usability, maintainability) | 02 | 03, 05, 06 |
| `REQ-P-nnn` | Platform requirement | 02 | 04, 05, 06 |
| `REQ-C-nnn` | Constraint (legal, licence, external interface) | 02 | 05 |
| `TGT-nn` | Measurable success target | 02 | 06, 07 |
| `FDS-n.m` | Function in the functional design | 03 | 04, 05, 06 |
| `SCR-nn` | Screen in the GUI design | 04 | 05, 06 |
| `TDS-n.m` | Component / design element | 05 | 06, 07 |
| `TC-nnn` | Test case | 06 | — |
| `WP-n.m` | Work package | 07 | — |
| `ADR-nnnn` | Decision record | adr/ | 05 |

IDs are never reused. A withdrawn requirement keeps its row with status
*withdrawn* and a pointer to its replacement.

### Requirement wording

- *shall* — mandatory; *should* — expected unless there is a documented
  reason; *may* — optional.
- Priority uses MoSCoW: **M**ust, **S**hould, **C**ould, **W**on't (this
  release).
- Each requirement has a rationale (often an `EVAL-nn` finding) and an
  acceptance hint used by the test plan.

### Document header

Every document starts with a status line and a revision table:

```
Status: Draft | Review | Approved
| Rev | Date | Author | Change |
```

### Diagrams

Mermaid for flows, sequences and state machines (renders on GitHub); SVG in
`gui/` for wireframes. No binary diagram formats.

## Glossary (short)

| Term | Meaning |
|---|---|
| Mapping device / node | A LoRaWAN end device whose uplinks are used for mapping: it travels with the surveyor, or it has GPS and sends its own position from anywhere. The screens say *node* |
| Network server (NS) | The LoRaWAN network server the mapping device is registered on: The Things Stack v3 (TTS) or ChirpStack v4 |
| Reception | The metadata of one uplink as received by one gateway (RSSI, SNR, gateway id/location, timing) |
| Measurement | One uplink with all its receptions — possibly none — and, when there is one, its position: the app's or, for a node with GPS, the node's. The unit that is stored and uploaded; without a position it is stored only |
| Session | All measurements between one start and stop of mapping |
| Profile | The stored connection settings for one application on one network server, with one or more nodes (broker, credentials, topic, filters) |
| Packet Broker (PB) | The peering hub between LoRaWAN networks; receptions forwarded through it carry the forwarding network's id |
| Ingress API | ttnmapper.org's HTTP endpoint that accepts measurements (`/android/v4`) |
| LoRdrive mode | TTN Mapper's name for drawing gateway markers and reception lines on the map while driving |
| Level | TTN Mapper's signal quality figure used for colouring: RSSI plus SNR when SNR is negative |
| Edition | Free (with advertisements) or Paid (no advertisements, with Android Auto) build of the mobile app; see ADR-0007 |
| Funding data | Signed JSON with the project's yearly costs and income, shown on the in-app cost page; see doc 08 §6 |
