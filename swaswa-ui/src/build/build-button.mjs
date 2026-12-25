import { createRequire } from 'node:module';
import { existsSync, mkdirSync, readFileSync, writeFileSync } from 'node:fs';
import { resolve, dirname } from 'node:path';
import { pathToFileURL } from 'node:url';
import { spawnSync } from 'node:child_process';
import { writeGeneratedSource } from './write-generated-source.mjs';

const repo = resolve(import.meta.dirname, '../../..');
const componentUi = resolve(repo, 'swaswa-ui/src/build/ui');
const require = createRequire(resolve(componentUi, 'package.json'));
const moduleAt = async (name) => import(pathToFileURL(require.resolve(name)).href);
const [{ build }, reactPlugin, tailwindPlugin] = await Promise.all([
  moduleAt('vite'), moduleAt('@vitejs/plugin-react'), moduleAt('@tailwindcss/vite'),
]);
const uiRoot = resolve(import.meta.dirname, '../..');
const modelFile = resolve(uiRoot, 'target/generated-java-plan.json');
const java = spawnSync(process.execPath, [
  resolve(repo, 'swaswa-ui/src/build/generator/ButtonModelBuilder.mjs'),
  require.resolve('typescript'),
  resolve(repo, 'swaswa-ui/src/build/ui/src/components/ui/button.tsx'),
  resolve(repo, 'swaswa-ui/src/build/generator/swa-button-contract.json'),
  modelFile,
], { stdio: 'inherit' });
if (java.error) throw java.error;
if (java.status !== 0) process.exit(java.status ?? 1);

const classpath = readFileSync(resolve(uiRoot, 'target/generator.classpath'), 'utf8').trim();
if (!classpath) throw new Error('Maven did not provide the shared generator classpath');
const javaExecutable = process.env.JAVA_HOME
  ? resolve(process.env.JAVA_HOME, 'bin', process.platform === 'win32' ? 'java.exe' : 'java')
  : 'java';
const generatorClasses = resolve(repo, 'swaswa-generator/target/classes');
if (!existsSync(resolve(generatorClasses, 'io/joshuasalcedo/swaswa/generator/JavaModelRenderMain.class'))) {
  throw new Error('Compile swaswa-generator first (for example, use mvn -pl swaswa-ui -am compile) before generating UI sources');
}
const generatedRoot = resolve(uiRoot, 'target/generated-sources/swa-ui');

const rendered = spawnSync(javaExecutable, ['-cp', classpath, 'io.joshuasalcedo.swaswa.generator.JavaModelRenderMain', modelFile], {
  encoding: 'utf8', maxBuffer: 16 * 1024 * 1024,
});
if (rendered.error) throw rendered.error;
if (rendered.status !== 0) throw new Error(`Java model rendering failed (${rendered.status}): ${rendered.stderr}`);
const renderedSources = JSON.parse(rendered.stdout);
for (const source of renderedSources) {
  writeGeneratedSource(resolve(generatedRoot, source.relativePath), source.source, source.ownershipMarker);
}

const entry = resolve(uiRoot, 'src/build/button-entry.tsx');
const buttonBuildRoot = resolve(uiRoot, 'target/button-build');
await build({
  root: componentUi,
  configFile: false,
  plugins: [reactPlugin.default(), tailwindPlugin.default()],
  resolve: {
    alias: [
      { find: /^react$/, replacement: resolve(componentUi, 'swaswa-shims/react.cjs') },
      { find: /^react-dom$/, replacement: resolve(componentUi, 'swaswa-shims/react-dom.cjs') },
      { find: /^react-dom\/client$/, replacement: resolve(componentUi, 'swaswa-shims/react-dom-client.cjs') },
      { find: /^react\/jsx-(dev-)?runtime$/, replacement: resolve(componentUi, 'swaswa-shims/jsx-runtime.cjs') },
    ],
  },
  define: { 'process.env.NODE_ENV': '"production"' },
  build: {
    outDir: buttonBuildRoot,
    emptyOutDir: true,
    assetsInlineLimit: 100_000_000,
    cssCodeSplit: false,
    lib: { entry, formats: ['iife'], name: 'swaswaButton', fileName: () => 'button.js', cssFileName: 'button' },
  },
});
const cssPath = resolve(buttonBuildRoot, 'button.css');
const jsPath = resolve(buttonBuildRoot, 'button.js');
const css = readFileSync(cssPath, 'utf8');
const required = ['.inline-flex', '.rounded-lg', '.bg-primary', '.h-8'];
const missing = required.filter((selector) => !css.includes(selector));
if (missing.length) throw new Error(`Tailwind output is missing shadcn Button selectors: ${missing.join(', ')}`);
const resource = resolve(uiRoot, 'target/generated-resources/swaswa-ui/io/joshuasalcedo/swaswa/ui/button/swa-button.js');
mkdirSync(dirname(resource), { recursive: true });
writeFileSync(resource, `(()=>{const s=document.createElement('style');s.dataset.swaswa='swa-button';s.textContent=${JSON.stringify(css)};document.head.prepend(s);})();\n${readFileSync(jsPath, 'utf8')}`, 'utf8');
console.log(`SwaButton build: Tailwind selectors verified in ${cssPath}`);
