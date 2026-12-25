#!/usr/bin/env node
// One-time asset build for the Shadcn UI inventory. React is executed only at
// export time to obtain raw HTML; no React runtime is emitted into these assets.
import { createRequire } from 'node:module';
import { mkdirSync, readFileSync, readdirSync, writeFileSync } from 'node:fs';
import { resolve } from 'node:path';
import { spawnSync } from 'node:child_process';
import { pathToFileURL } from 'node:url';

const uiModule = resolve(import.meta.dirname, '../..');
const repo = resolve(uiModule, '../..');
const uiProject = resolve(uiModule, 'src/build/ui');
const sidecarRoot = resolve(repo, 'swaswa-generator/src/main/typescript');
const analyzerScript = resolve(sidecarRoot, 'analyze.ts');
const tsconfig = resolve(uiProject, 'tsconfig.app.json');
const componentRoot = resolve(uiProject, 'src/components/ui');
const require = createRequire(resolve(uiProject, 'package.json'));
const { createServer } = await import(pathToFileURL(require.resolve('vite')).href);
const { renderToStaticMarkup } = await import(pathToFileURL(require.resolve('react-dom/server')).href);
const React = await import(pathToFileURL(require.resolve('react')).href);

const sourceFiles = [];
function collect(directory) {
  for (const entry of readdirSync(directory, { withFileTypes: true })) {
    const path = resolve(directory, entry.name);
    if (entry.isDirectory()) collect(path);
    else if (entry.isFile() && /\.tsx$/i.test(entry.name)) sourceFiles.push(path);
  }
}
collect(componentRoot);
sourceFiles.sort();

const analyzed = spawnSync(process.env.SWASWA_NODE || process.execPath, ['--experimental-strip-types', analyzerScript], {
  cwd: sidecarRoot,
  input: JSON.stringify({ tsconfig, sourceFiles }),
  encoding: 'utf8',
  maxBuffer: 64 * 1024 * 1024,
});
if (analyzed.error) throw analyzed.error;
if (analyzed.status !== 0) throw new Error(`Component inventory failed (${analyzed.status}): ${analyzed.stderr}`);
const inventory = JSON.parse(analyzed.stdout);

const outputRoot = resolve(uiModule, 'src/main/resources/io/joshuasalcedo/swaswa/ui/compiled');
const htmlRoot = resolve(outputRoot, 'components');
mkdirSync(htmlRoot, { recursive: true });
const server = await createServer({
  configFile: resolve(uiProject, 'vite.config.ts'),
  root: uiProject,
  server: { middlewareMode: true },
  appType: 'custom',
  logLevel: 'error',
});

const loadedModules = new Map();
const successes = [];
const failures = [];
try {
  for (let index = 0; index < inventory.components.length; index++) {
    const item = inventory.components[index];
    try {
      const modulePath = `/${item.sourceFile}`;
      let componentModule = loadedModules.get(modulePath);
      if (!componentModule) {
        componentModule = await server.ssrLoadModule(modulePath);
        loadedModules.set(modulePath, componentModule);
      }
      const component = componentModule[item.exportName];
      if (!component || !(typeof component === 'function' || typeof component === 'object')) {
        throw new Error(`export ${item.exportName} is not a renderable React component`);
      }
      const html = renderToStaticMarkup(React.createElement(component, { children: 'Swaswa' }));
      if (!html.trim()) throw new Error('server rendering returned empty markup');
      const sourceRelative = item.sourceFile.replace(/^src\/components\//, '').replace(/\.tsx?$/i, '');
      const filename = item.exportName.replace(/[^A-Za-z0-9_$-]/g, '_') + '.html';
      const assetRelativePath = `${sourceRelative}/${filename}`;
      const output = resolve(htmlRoot, assetRelativePath);
      mkdirSync(resolve(output, '..'), { recursive: true });
      writeFileSync(output, `${html}\n`, 'utf8');
      successes.push({ sourceFile: item.sourceFile, exportName: item.exportName, resource: `components/${assetRelativePath}` });
    } catch (error) {
      failures.push({ sourceFile: item.sourceFile, exportName: item.exportName, message: String(error?.stack ?? error).split('\n')[0] });
    }
    if ((index + 1) % 25 === 0 || index + 1 === inventory.components.length) {
      console.log(`Rendered ${index + 1}/${inventory.components.length} component exports`);
    }
  }
} finally {
  await server.close();
}

const cssPath = resolve(uiModule, 'target/button-build/button.css');
const cssOutput = resolve(outputRoot, 'shadcn-ui.css');
if (!readFileSync(cssPath, 'utf8')) throw new Error(`Built Tailwind CSS is empty: ${cssPath}`);
writeFileSync(cssOutput, readFileSync(cssPath), 'utf8');
const manifest = {
  generatedBy: 'swaswa-ui/src/build/generate-ui-resources.mjs',
  sourceRoot: 'swaswa-ui/src/build/ui/src/components/ui',
  renderer: 'React server rendering at asset-generation time; React is not included in the emitted HTML assets',
  typescriptVersion: inventory.typescriptVersion,
  tsxFilesScanned: sourceFiles.length,
  exportsDiscovered: inventory.components.length,
  htmlAssets: successes,
  failures,
  typescriptDiagnostics: inventory.diagnostics,
  sharedStylesheet: 'shadcn-ui.css',
  javascript: null,
};
writeFileSync(resolve(outputRoot, 'manifest.json'), `${JSON.stringify(manifest, null, 2)}\n`, 'utf8');
console.log(`Wrote ${successes.length} static HTML resources and one Tailwind stylesheet to ${outputRoot}. ${failures.length} exports need review.`);
console.log(`Manifest: ${resolve(outputRoot, 'manifest.json')}`);
