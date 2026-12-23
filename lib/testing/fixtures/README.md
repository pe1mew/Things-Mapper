# Test messages

Messages of the network servers for the tests, as FIX-TTS and FIX-CS4 of the
[test plan](../../../design/06-test-plan.md). Each file is one message; the
task `generateFixtures` puts them into the object `Fixtures`, because the iOS
tests cannot read files of the repository.

- `tts/` — The Things Stack v3, made up from `api/ttn/lorawan/v3/*.proto` of
  lorawan-stack v3.37.0.
- `chirpstack/` — ChirpStack v4, made up from `api/proto/` of ChirpStack
  v4.20.2.

A file whose name starts with `recorded-` is a real message in which every
identifier, place, time and payload was replaced; `uplink_token`,
`correlation_ids` and `locations` of The Things Stack are left out. The signal
values, the radio settings and the time between receptions are real. Real
recordings never go into the repository unchanged: it is public, and they show
where somebody was.
