// For a component library's bundle (swaswa-shadcn's, an app's): React comes from the page's runtime
// (window.__swaswaReact), not from the bundle, so every library shares the one React.
//
//   import { reactGlobals } from '<swaswa-react>/src/build/globals.ts';
//   await build({ entryPoints: ['library.tsx'], plugins: [reactGlobals], bundle: true, ... });
type PluginBuild = {
  onResolve(options: { filter: RegExp }, callback: (args: { path: string }) => { path: string; namespace: string }): void;
  onLoad(options: { filter: RegExp; namespace: string }, callback: (args: { path: string }) => { contents: string; loader: 'js' }): void;
};
type BundlerPlugin = { name: string; setup(build: PluginBuild): void };

const shared: Record<string, string> = {
  'react': 'React',
  'react-dom': 'ReactDOM',
  'react-dom/client': 'ReactDOMClient',
  'react/jsx-runtime': 'JsxRuntime',
  'react/jsx-dev-runtime': 'JsxRuntime',
};

export const reactGlobals: BundlerPlugin = {
  name: 'swaswa-react-globals',
  setup(build) {
    const filter = new RegExp('^(' + Object.keys(shared).map((k) => k.replace(/[/-]/g, '\\$&')).join('|') + ')$');
    build.onResolve({ filter }, (args) => ({ path: args.path, namespace: 'swaswa-react' }));
    build.onLoad({ filter: /.*/, namespace: 'swaswa-react' }, (args) => ({
      contents: `module.exports = window.__swaswaReact.${shared[args.path]};`,
      loader: 'js',
    }));
  },
};
