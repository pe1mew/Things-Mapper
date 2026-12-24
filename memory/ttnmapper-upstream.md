# TTN Mapper and ttnmapper.org

Read when work touches uploads, the licence, or anything that relies on the
original app or the ttnmapper.org server. The documents named here are the
source of truth. This file only says where to look and why it matters.

## The permission and its one condition

At The Things Conference (22–23 September 2026), JP Meijers, the author of
TTN Mapper, gave the maintainer permission to rebuild TTN Mapper and reuse
its code. The one condition: every installed copy of Things Mapper sends a
unique id, so that each installation's data can be filtered on ttnmapper.org.
Recorded in `license.md` § Permission from the original author, REQ-C-012
and FDS §3.8.

- **The id is never copied, reset or shared.** It is not in backups,
  device-to-device transfer, profiles, QR codes, provisioning files or the
  Free → Paid import. A cloned Raspberry Pi image is the known hole
  (TDS-R-14).
- **The oral permission is enough (maintainer, 2026-12-22).** Uploading is
  approved orally too, also for ChirpStack data. Nothing waits for a written
  confirmation; do not raise it again (OP-1).
- **REQ-C-009 (clean implementation) still holds.** The GPLv3 §7 additional
  permission covers only code the project holds the copyright to. Whether
  JP's permission extends that additional permission — store and platform
  vendor libraries, and app-store distribution — to reused code is OP-12.
  Copying code from the submodule before that is answered would break the
  store route (ADR-0007 D5).

## The server contract

`POST https://integrations.ttnmapper.org/android/v4/` has no published
specification. Doc 09 reconstructs it from the ingress API and pins both
sources: `ttnmapper-services` commit `27fd73d` (before 2026-12-20:
ingress-api `4e93ff6`) and the original app at commit `be325ba`.

- **Type mismatches fail the whole request.** The server is written in Go,
  so a fraction in an integer member, or invalid base64, rejects the
  request outright ("Can not parse json body").
- **HTTP 200 does not mean success.** The handler answers 200 even when it
  rejects; read `success` in the body. `success:true` only means the
  measurement was queued.
- **Rejected measurements are not sent.** Things Mapper applies the server's
  validation rules on the device and withholds what would be rejected
  (REQ-F-089, FDS-10.5). A `success:false` therefore means the server's rules
  changed: re-check doc 09 against the current server (doc 09 obligation 8).
- **Before each release,** compare the pinned commits with the current ones
  (doc 09 §11) and run TC-UP-15 again
  (`tools/ingress-conformance/conformance.py`, about a minute, needs
  Docker).
- **The server code moved (seen 2026-12-20).** `ttnmapper/ingress-api` is
  archived; the ingress API now lives in `ttnmapper/ttnmapper-services`
  (`internal/ingressapi`, commit `27fd73d`, 2026-11-08) with the same
  `/android` routes; its README records the import from `4e93ff6`. Doc 09
  is re-pinned to it: the `/android/v4` handler and rules are unchanged;
  only the types gained `network_type`/`network_address` and a reception
  `name`. The repository states no licence as a whole (only the MIT notice
  of the imported code), so TC-UP-15 still builds the archived
  `ingress-api`.
- **The endpoint answered `404` on 2026-12-20** — to the original app's
  uploads and to a `GET` on every path, `/metrics` included, which the code
  serves (EVAL-33). Cause unknown; asked under OP-1. Check the endpoint
  before concluding that Things Mapper's own uploads are wrong.
  **On 2026-12-24 it answered again**: `405` to a `GET` on `/android/v4` and
  `/android/v3/`, as the code does, and `404` on unknown paths. No upload was
  tried.
- **The service may close (recorded 2026-12-20).** JP Meijers asked on The
  Things Network forum whether to shut ttnmapper.org down
  (<https://www.thethingsnetwork.org/forum/t/ttn-mapper-time-to-shut-down/72749>,
  opened 2025-12-04; the last post from JP Meijers there 2026-01-16). Community
  alternatives are collected in
  <https://www.thethingsnetwork.org/forum/t/ttn-mapper-alternatives/73697>;
  verified on 2026-12-20, neither accepts phone uploads: `ttnmapper.live`
  takes a per-application webhook (account needed) or connects to the
  user's MQTT with their API key; `ttn-mapper.org` takes TTN Mapper's own
  webhook settings on `webhook.ttn-mapper.org/integrations/tts/v3` (nginx
  answers every other path, `/android/v4` included, with its home page).
  Both need the device to report its position. TTN Mapper's own webhook
  `integrations.ttnmapper.org/tts/v3` failed too. A vanished endpoint now
  pauses the target (REQ-F-172). Re-read both threads before each release
  (R-16, TDS-R-15, OP-1).

## The original app

The `ttnmapper-android-v3` submodule is for reference only. Initialise it
only to check a statement in `design/01-evaluation.md`. One quirk to know
about: the original builds its default experiment name before the
installation id is saved, so a fresh install stores the bare
`experiment_` (EVAL-32).
