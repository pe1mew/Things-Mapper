---
version: "0.1.1"
level: copilot
processes:
  design: pair
  implementation: copilot
  testing: copilot
  documentation: copilot
  review: pair
  deployment: copilot
---

This format is based on [AI-DECLARATION.md](https://ai-declaration.md/en/0.1.1).

## Notes

- The AI is Claude (Anthropic), used through Claude Code. Commits it worked on
  carry the line `Co-Authored-By: Claude …`, and rows it wrote in a revision
  table are marked *(with Claude)*.
- **Design:** the maintainer sets the goals and principles and takes the
  decisions; Claude proposes, works them out and writes them down. Decisions
  are recorded in `design/adr/`, and those of the design review in
  `design/reviews/`.
- **Implementation:** Claude writes most of the code in `lib/` and `app/`, from
  the design documents; the maintainer directs and accepts it.
- **Testing:** Claude writes the test plan and the automated tests. Tests on
  real hardware are done with the maintainer.
- **Documentation:** Claude writes most of the text, this file included, at the
  maintainer's direction.
- **Review:** Claude reviews and lists findings; the maintainer decides on each.
- **Deployment:** Claude writes the build and CI configuration. The maintainer
  commits, pushes and publishes; Claude does not.
- Not covered: the submodule `ttnmapper-android-v3`, which is the work of
  others, and files taken over unchanged, such as `LICENSE` and the Gradle
  wrapper.
- The results have not been exhaustively validated; see the
  [README](README.md#about-this-project-ai-assisted-development).
