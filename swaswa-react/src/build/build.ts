// node --experimental-strip-types build.ts: the runtime (React, ReactDOM, the bridge) into the jar.
import { join } from 'node:path';
import { statSync } from 'node:fs';
import { build } from 'vite';

const here = import.meta.dirname;
const out = join(here, '../main/resources/io/joshuasalcedo/swaswa/react');
await build({
  configFile: false,
  root: here,
  define: { 'process.env.NODE_ENV': '"production"' },
  esbuild: { jsx: 'automatic' },
  build: {
    outDir: out,
    emptyOutDir: true,
    minify: true,
    target: 'es2022',
    lib: {
      entry: join(here, 'runtime.tsx'),
      formats: ['iife'],
      name: 'SwaswaReact',
      fileName: () => 'react-runtime.js',
    },
  },
});
const size = statSync(join(out, 'react-runtime.js')).size;
console.log(`react-runtime.js: ${(size / 1024).toFixed(0)} KB in ${out}`);
