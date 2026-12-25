# Playground

The first raw Shadcn Button build is packaged at `swaswa-ui/src/main/resources/io/joshuasalcedo/swaswa/ui/button/`:

- `button.html` is the static HTML rendered once from the canonical Shadcn React component.
- `button.css` is the corresponding built Tailwind stylesheet.
- `button-assets.json` records the source and asset relationship. This static Button has no browser JavaScript asset.

This is the intended direction: build the frontend once, then consume the raw built HTML/CSS/JS assets. The prop-model and TypeScript-to-Java demo outputs were removed because they translated React declarations directly and did not produce HTML-based Swaswa components.

A reusable raw-HTML-to-Java component generator is still needed. It should parse the built HTML, preserve the asset links, and render Java sources through `swaswa-generator` templates. Its generated component should extend the typed HTML element API and expose typed CSS/Tailwind/JavaScript asset objects where those assets exist. Java-to-frontend reverse rendering remains future work.

To regenerate the raw Button resources once after changing the Shadcn source or Tailwind build, run `node swaswa-ui/src/build/generate-raw-button-assets.mjs` after the Button Vite/Tailwind build has produced `swaswa-ui/target/button-build/button.css`.
