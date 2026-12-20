## What and why

<!-- What changed, and why. Reference requirement IDs (REQ-…), functions (FDS-…) or decisions (ADR-…) where they apply. -->

## Checklist

- [ ] Every document that traces to a changed requirement is updated too (FDS, GUI, TDS, test plan, implementation plan, contract), or the PR says which ones still need it.
- [ ] No identifier is renumbered; withdrawn ones are marked *withdrawn*. New identifiers were checked against the current `main`.
- [ ] Each changed document has a new row in its revision table, and `changelog.md` has an entry.
- [ ] `python3 scripts/check-docs.py` passes.
- [ ] No source code is copied from the `ttnmapper-android-v3` submodule (REQ-C-009, see contributing.md).
- [ ] Nothing copies, resets or shares an installation id between installations (REQ-C-012).
- [ ] No secrets, API keys, MQTT passwords or personal data.
- [ ] I agree that this contribution is licensed under GPL-3.0-only with the additional permission in license.md.
