#!/usr/bin/env python3
"""Run a repository task prompt with Claude Code, Codex, or Codex local inference."""

from __future__ import annotations

import argparse
import json
import shutil
import subprocess
import sys
from pathlib import Path


ROOT = Path(__file__).resolve().parents[1]
AGENTS = Path(__file__).resolve().parent
REGISTRY = AGENTS / "tasks.json"


def load_tasks() -> dict[str, dict[str, object]]:
    with REGISTRY.open(encoding="utf-8") as source:
        return json.load(source)


def list_tasks(tasks: dict[str, dict[str, object]]) -> None:
    for name, task in tasks.items():
        access = "workspace-write required" if task["requiresWrites"] else "read-only by default"
        print(f"{name:24} {task['role']} — {task['description']} ({access})")


def check_tools(model: str | None = None, provider: str = "ollama") -> int:
    commands = {"claude": "claude", "codex": "codex"}
    if model in commands:
        commands = {model: commands[model]}
    elif model == "offline":
        commands = {"codex": "codex", provider: provider}

    missing = []
    for label, executable in commands.items():
        location = shutil.which(executable)
        if location:
            print(f"{label}: {location}")
        else:
            print(f"{label}: not found on PATH")
            missing.append(executable)
    return 1 if missing else 0


def read_request(args: argparse.Namespace) -> str:
    if args.request_file:
        return Path(args.request_file).read_text(encoding="utf-8")
    return args.request or ""


def command_for(args: argparse.Namespace, allow_writes: bool) -> list[str]:
    model_name = args.model_name
    if args.model == "claude":
        command = ["claude", "--print", "--input-format", "text"]
        if not allow_writes:
            command.extend(["--permission-mode", "plan"])
        if model_name:
            command.extend(["--model", model_name])
        return command

    command = ["codex", "exec", "--cd", str(ROOT)]
    if args.model == "offline":
        command.extend(["--oss", "--local-provider", args.offline_provider])
    command.extend([
        "--sandbox", "workspace-write" if allow_writes else "read-only",
        "--ask-for-approval", "on-request",
    ])
    if model_name:
        command.extend(["--model", model_name])
    command.append("-")
    return command


def main() -> int:
    tasks = load_tasks()
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--list", action="store_true", help="list available repository task agents")
    parser.add_argument("--check", action="store_true", help="check model CLI availability")
    parser.add_argument("--task", choices=tasks, help="registered task to run")
    parser.add_argument("--model", choices=["claude", "codex", "offline"], help="execution backend")
    parser.add_argument("--model-name", help="optional model identifier for the selected backend")
    parser.add_argument("--offline-provider", choices=["ollama", "lmstudio"], default="ollama")
    parser.add_argument("--request", help="additional task-specific instructions")
    parser.add_argument("--request-file", help="UTF-8 file with additional task-specific instructions")
    parser.add_argument("--allow-writes", action="store_true", help="allow workspace edits for this run")
    args = parser.parse_args()

    if args.list:
        list_tasks(tasks)
        return 0
    if args.check:
        return check_tools(args.model, args.offline_provider)
    if not args.task or not args.model:
        parser.error("--task and --model are required unless --list or --check is used")
    if args.request and args.request_file:
        parser.error("choose either --request or --request-file")

    task = tasks[args.task]
    allow_writes = args.allow_writes
    if task["requiresWrites"] and not args.allow_writes:
        parser.error(f"task '{args.task}' needs build output; pass --allow-writes explicitly")
    prompt_path = (AGENTS / str(task["prompt"])).resolve()
    if AGENTS not in prompt_path.parents:
        parser.error("task prompt path must stay inside the agents directory")
    prompt = prompt_path.read_text(encoding="utf-8").strip()
    request = read_request(args).strip()
    full_prompt = f"Repository: {ROOT}\nTask: {args.task}\n\n{prompt}"
    if request:
        full_prompt += f"\n\nAdditional request:\n{request}"

    command = command_for(args, allow_writes)
    if shutil.which(command[0]) is None:
        parser.error(f"required executable '{command[0]}' is not on PATH")
    print(f"Running {args.task} with {args.model} in {ROOT}", file=sys.stderr)
    result = subprocess.run(command, cwd=ROOT, input=full_prompt, text=True, check=False)
    return result.returncode


if __name__ == "__main__":
    raise SystemExit(main())
