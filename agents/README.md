# Swaswa agent task catalog

This directory keeps reusable task prompts and a small local runner. The runner dispatches a task to Claude Code, Codex, or Codex's offline provider mode. It adds no Python packages and does not install or configure model providers.

## Tasks that fit model assistance

| Task | Agent role | Typical use |
| --- | --- | --- |
| `repository-review` | Code reviewer | Inspect a focused change for defects and report findings with file/line references. |
| `dependency-audit` | Dependency analyst | Review Maven and npm dependency direction, version drift, and likely cycles. |
| `build-triage` | Build engineer | Reproduce a supplied build failure, identify its cause, and make a focused repair. |
| `generator-review` | Generator maintainer | Review generator models, templates, deterministic output, and ownership behavior. |
| `accessibility-review` | UI accessibility reviewer | Inspect components and CSS for contrast, keyboard, semantic, and design-token issues. |
| `runtime-boundary-review` | Runtime architect | Review JavaScript, WebView/FFI, DOM, and GraalJS responsibilities and module boundaries. |

Model tasks work best when they have a bounded target and a concrete output. Builds, dependency graphs, generated-source checks, contrast audits, and documentation drift checks are good candidates for repeatable model-assisted work. Keep ordinary deterministic checks in Maven/npm/CI; use agents to interpret failures and review changes.

## Usage

The current computer has Claude Code and Codex installed. It does not currently expose a Python runtime, Ollama, or the LM Studio CLI on `PATH`; install/configure those before running the Python script or using a local model provider.

```powershell
py agents/run.py --list
py agents/run.py --check
py agents/run.py --task repository-review --model codex --request "Review the current staged changes"
py agents/run.py --task runtime-boundary-review --model claude --request "Review swaswa-javascript and its FFI relationship"
py agents/run.py --task dependency-audit --model offline --offline-provider ollama --model-name qwen2.5-coder:latest
```

Tasks are read-only by default. `build-triage` requires `--allow-writes` because Maven and frontend builds write generated output. For any task, `--allow-writes` explicitly permits workspace edits. Codex uses `workspace-write` with approval requests enabled; Claude uses its plan permission mode unless writes were explicitly enabled. The script never enables dangerous approval or sandbox bypass options.

Add or edit task prompts in `agents/tasks/` and register them in `agents/tasks.json`. Keep prompts specific to this repository and avoid putting secrets or credentials in request text.
