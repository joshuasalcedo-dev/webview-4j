# Shadcn component migration pilot

The local Shadcn source registry is `swaswa-component/src/build/ui/src/components/ui`. The `.tsx` files are the authoritative installed source set; `swaswa-component/src/build/add-all.ts` delegates registry selection and registry dependency installation to the shadcn CLI. Imports between those source files describe implementation dependencies. The checked-in manifest intentionally enables only a two-item pilot (Button, then Card composition); the rest of the registry is not enabled until the pilot proves its per-component gates.

Run from the repository root:

```powershell
node swaswa-ui/src/build/migration/run.mjs --pilot
```

The runner generates only the selected pilot unit by setting `SWASWA_MIGRATION_COMPONENT`, validates all declared dependencies against passed state, runs generator tests and installs the build-time generator, compiles generated sources, runs focused component tests, checks Tailwind/style assertions during Maven generate-sources, and runs the existing Java dependency check. It then requests a JSON-schema-constrained Codex review in `read-only` sandbox mode. A command timeout, nonzero result, unavailable reviewer, invalid review JSON, `FAIL`, or blocking finding writes a failure report, exits nonzero, and stops the queue.

Reports and resumable state live under `swaswa-ui/migration-reports`. Codex must assess every generated file individually. Each report stores the per-file verdict and feedback, full structured review, findings, command output, and failure details; the runner prints the per-file feedback to the console. A failed file-level verdict stops the queue. `--resume` reuses a completed component only when its source/mapping fingerprint and generated artifact hashes still match. Failed components are retried. Completed reports are retained. `--self-test` exercises stop/report/resume behavior using fake commands and a fake reviewer without invoking Maven, changing generated components, or calling Codex.

To inspect the complete installed registry and its local TSX import edges without migrating anything, run `node swaswa-ui/src/build/migration/run.mjs --inspect-inventory`. This output is deterministic and is the input for expanding the checked-in manifest; the pilot list is not presented as the full registry.

The pilot manifest is deliberately not the full migration manifest. Inspect and map each remaining registry family and its local import edges before enabling it; do not infer that all installed Shadcn components have a Swaswa Java mapping. Button is the migrated Shadcn component. The `Card` item is explicitly a composition fixture (not a claim that the Shadcn Card API has been migrated); it exercises typed child composition through the existing node/container API after Button passes its gate.
