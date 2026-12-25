# Pilot gate reports

No component has been marked complete by the migration runner yet. The Button and Card sources in the current worktree predate this runner and do not count as runner-gated migrations. Running `node swaswa-ui/src/build/migration/run.mjs --pilot` writes a separate Markdown and JSON report for each attempted component here; it records each command, timeout/failure output, Codex verdict, findings, and next action. The first failure stops the queue and leaves the successful prerequisite reports and generated outputs available for `--resume`.
