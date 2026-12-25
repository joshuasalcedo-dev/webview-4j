#!/usr/bin/env node
// One-time Shadcn build artifact export: React TSX -> raw HTML/CSS resources.
// This does not emit or package a React runtime bundle.
import { createRequire } from 'node:module';
import { existsSync, mkdirSync, readFileSync, writeFileSync } from 'node:fs';
import { resolve } from 'node:path';
import { pathToFileURL } from 'node:url';

const uiModule = resolve(import.meta.dirname, '../..');
const uiProject = resolve(uiModule, 'src/build/ui');
const require = createRequire(resolve(uiProject, 'package.json'));
const { createServer } = await import(pathToFileURL(require.resolve('vite')).href);
const { renderToStaticMarkup } = await import(pathToFileURL(require.resolve('react-dom/server')).href);
const React = await import(pathToFileURL(require.resolve('react')).href);

const server = await createServer({
  configFile: resolve(uiProject, 'vite.config.ts'),
  root: uiProject,
  server: { middlewareMode: true },
  appType: 'custom',
  logLevel: 'error',
});

try {
  const module = await server.ssrLoadModule('/src/components/ui/button.tsx');
  const markup = renderToStaticMarkup(React.createElement(module.Button, { children: 'Button' }));
  if (!/^<button\b/.test(markup) || !/\bclass="[^"]+"/.test(markup)) {
    throw new Error(`Shadcn Button did not render the expected raw button markup: ${markup}`);
  }

  const cssFile = resolve(uiModule, 'target/button-build/button.css');
  if (!existsSync(cssFile)) throw new Error(`Run the Vite/Tailwind Button build before exporting raw assets: ${cssFile}`);
  const css = readFileSync(cssFile, 'utf8');
  for (const selector of ['.inline-flex', '.rounded-lg', '.bg-primary', '.h-8']) {
    if (!css.includes(selector)) throw new Error(`Built Tailwind CSS is missing ${selector}`);
  }

  const resourceRoot = resolve(uiModule, 'src/main/resources/io/joshuasalcedo/swaswa/ui/button');
  mkdirSync(resourceRoot, { recursive: true });
  writeFileSync(resolve(resourceRoot, 'button.html'), `${markup}\n`, 'utf8');
  writeFileSync(resolve(resourceRoot, 'button.css'), css, 'utf8');
  writeFileSync(resolve(resourceRoot, 'button-assets.json'), `${JSON.stringify({
    source: 'swaswa-ui/src/build/ui/src/components/ui/button.tsx',
    rendering: 'React server rendering at build/export time; no React runtime is included in this resource set',
    html: 'button.html',
    css: 'button.css',
    javascript: null,
  }, null, 2)}\n`, 'utf8');
  console.log(`Wrote raw Shadcn Button HTML and Tailwind CSS resources to ${resourceRoot}`);
} finally {
  await server.close();
}
