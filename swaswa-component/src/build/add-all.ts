// node --experimental-strip-types add-all.ts: add shadcn/ui components and rebuild their bundle/wrappers.
//
// add-all.ts <name>...: only those (`just shadcn-add-all calendar sonner`).
import { join } from 'node:path';
import { spawnSync } from 'node:child_process';

const here = import.meta.dirname;
const ui = join(here, 'ui');
const names = process.argv.slice(2);

const run = (command: string, args: string[], cwd: string) => {
  const npmCommand = process.platform === 'win32' ? `${command}.cmd` : command;
  const r = spawnSync(npmCommand, args, { cwd, stdio: 'inherit', shell: process.platform === 'win32' });
  if (r.error) throw r.error;
  if (r.status !== 0) process.exit(r.status ?? 1);
};

const node = process.execPath;
const runNode = (args: string[], cwd: string) => {
  console.log('> node ' + args.join(' '));
  const r = spawnSync(node, args, { cwd, stdio: 'inherit' });
  if (r.error) throw r.error;
  if (r.status !== 0) process.exit(r.status ?? 1);
};

// shadcn's own CLI: it knows the registry, each component's dependencies, and this project's style (components.json)
run('npx', ['--yes', 'shadcn@latest', 'add', ...(names.length ? names : ['--all']), '--yes', '--overwrite'], ui);
runNode(['--experimental-strip-types', join(here, 'build.ts')], here);
