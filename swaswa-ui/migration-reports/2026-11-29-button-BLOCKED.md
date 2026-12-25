# Button migration: BLOCKED

- Component: `button` (pilot)
- Owner module: `swaswa-ui`
- Status: `BLOCKED` before component gates; no generated-source migration was accepted.
- Changed build inputs: Shadcn sources are under `swaswa-ui/src/build/ui`; the Button builder and its focused test now use that path.
- Codex review: not run. Validation did not pass, so review is not permitted by the fail-fast sequence.
- Next action: restore a working UI npm install from a synchronized lockfile, wire full primitive generation into the clean Maven lifecycle, then rerun the Button clean-build and focused-test gates before review.

## Commands and results

| Command | Result |
| --- | --- |
| `node --check swaswa-ui/src/build/migration/run.mjs` | PASS |
| `node swaswa-ui/src/build/migration/run.mjs --self-test` | PASS: runner unit self-test covers fail-fast reporting, order, and resume skip; it does not execute a component migration. |
| `npm ci --offline --prefer-offline` in `swaswa-ui/src/build/ui` | FAIL: npm reports the copied lockfile is out of sync with optional platform packages. |
| `npm install --offline --prefer-offline --ignore-scripts` in `swaswa-ui/src/build/ui` | FAIL: no cached `zwitch` registry response; npm could not complete installation. |
| `npm install --ignore-scripts` in `swaswa-ui/src/build/ui` | INTERRUPTED after no output/progress for over 90 seconds; no successful install. |
| `npm install --ignore-scripts --no-audit --no-fund --registry=https://repository.swaswa.cloud/repository/npm-group/` | INTERRUPTED after no output/progress; no successful install. |
| `mvn -pl swaswa-generator verify` with JDK 21 | FAIL: Maven compiler plugin dependency requires class-file major 69 (Java 25). |
| `mvn -pl swaswa-generator clean verify` with GraalVM 25 and existing Maven cache | PASS: 8 tests, 0 failures/errors/skips. |
| `node swaswa-ui/src/build/migration/run.mjs --pilot --resume` with GraalVM 25 | FAIL-FAST on Button's clean Maven gate: `Cannot find module 'vite'` in the new UI-owned source directory. The generator install gate passed; no Codex review ran. See the timestamped JSON and Markdown report beside this file for the full command output. |

The clean UI build stopped during `generate-sources`, before Java compilation, packaging, component-focused tests, or read-only Codex review. The runner's own `--self-test` passed (fail-fast report creation, dependency ordering, and resume behavior); that is runner testing only, not a component migration pass.
