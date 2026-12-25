# Foundation architecture

This document describes the foundation APIs as implemented in this checkout, their build flow, and the remaining integration work. FFI stays at the bottom of the dependency graph and was not changed for this work.

## Dependency direction

| Module | Owns | Depends on |
| --- | --- | --- |
| `swaswa-utilities` | JDK-only workspace analysis and configurable external TypeScript compiler runner | JDK |
| `swaswa-generator` | FreeMarker templates, typed source models, scoped JavaParser reader, optional TypeScript Compiler API sidecar | FreeMarker, JavaParser, Jackson; optional Node.js/TypeScript for TS analysis |
| `swaswa-css` | `CssFile`, typed custom-property tokens, composition, and live style installation | `swaswa-ffi` public `View.eval` |
| `swaswa-javascript` | Script assets, TypeScript build integration, generated Java handles, `View.eval` injection, embedded GraalJS runtime | `swaswa-utilities`, `swaswa-ffi`, GraalJS |
| `swaswa-html` | jsoup HTML5 parsing, static asset discovery, rendering/loading adapter | jsoup, CSS, JavaScript, public FFI `View.loadHtml` |
| `swaswa-tailwind` | Existing typed Tailwind utility API and processor; `TailwindCssFile` adapter | CSS foundation, legacy FFI CSS processor contract |
| `swaswa-react` | React runtime and React-specific Java wrappers; stylesheet installation helper | CSS foundation, FFI |
| `swaswa-dom` | Typed live-page queries, calls, browser APIs, and watched values | JavaScript adapter, core/FFI |
| `swaswa-ui` | Permanent owner of Shadcn base primitive sources, generated Java wrappers, and their web assets | React, CSS, Tailwind |
| `swaswa-component` | Higher-level and registry components, design presets, and feature assets | `swaswa-ui`, React, CSS, core |

Dependencies point from higher-level features toward the FFI bridge. FFI does not depend on these foundation or UI modules. `swaswa-demo` and the workspace package remain outside the Maven reactor/BOM.

The Shadcn source tree has moved to `swaswa-ui/src/build/ui`. The specialized Button generation flow writes Java into `swaswa-ui/target/generated-sources/swa-ui`. The wider primitive migration is not complete: Maven does not yet generate and compile the whole primitive inventory from `swaswa-ui` during a clean build, old base wrappers remain in `swaswa-component`, and component-module wrapper generation still needs its `target/generated-sources` integration. The checked-in migration manifest assigns 55 base primitives to `swaswa-ui` and eight registry extensions to `swaswa-component`; the migration runner still needs to consume that complete manifest before it can enforce per-component owner, clean-build, and review gates. See `swaswa-ui/migration-reports/` for the blocked Button pilot result.

## Java source generation

`swaswa-generator` is a component-agnostic Maven library with no Swaswa UI, component, React, Tailwind, or FFI dependencies. It owns reusable typed models and ordinary resource templates for Java, HTML, CSS, and JavaScript. FreeMarker fits the Java/Maven build, packages templates on the classpath, and renders the structures without requiring Node. Its optional TypeScript Compiler API sidecar lives in `swaswa-generator/src/main/typescript`; the Java `TypeScriptAnalyzer` invokes it and returns typed, language-neutral component/prop/JSX/class analysis records. Node.js 22+ and the sidecar's pinned TypeScript npm package are only required when TypeScript analysis is requested. The analyzer does not emit Java or contain component-specific mappings. `JavaTemplateRenderer` has typed `render(JavaClassModel)`, `render(HtmlDocumentModel)`, `render(CssStylesheetModel)`, and `render(JavaScriptProgramModel)` overloads; each returns `String` and performs no filesystem I/O. Callers may use `GeneratedSourceWriter.writeIfChanged(Path, String)`. The consuming build chooses output paths, source/resource roots, and ownership markers.

The Button build in `swaswa-ui` now exercises `TypeScriptJavaMappingDsl` end to end for a generated `SwaButtonTypeScriptContract` interface. The TypeScript Compiler API resolves the TSX module export (including `export { Button }`), extracts its typed props, and the consumer mapping selects `variant`, `size`, and `type` and maps them to the Button's Java enum types. The shared translator and FreeMarker renderer return Java source metadata and content; only the UI build writes the generated file under `swaswa-ui/target/generated-sources/swa-ui`. The specialized Button mapper still owns the richer Shadcn-specific class, style, event, and runtime behavior; the generic DSL is not yet used to generate every primitive or replace those rules. The translator supports primitive props, arrays, and string-literal unions; unsupported props and TypeScript compiler errors stop translation instead of being silently dropped. The Java renderer topologically orders source units, then returns each package-relative path and source text; the consumer maps those paths under `target/generated-sources`, checks ownership, and writes only changed content before registering the directory as a source root. The generator itself has no filesystem output side effect; `GeneratedSourceWriter` remains an optional helper for other callers. The generator is a Maven `provided` dependency used during builds, not a runtime component dependency.

`JavaSourcePlan` expresses dependencies by fully-qualified type name. The planner rejects duplicate types and missing prerequisites, uses deterministic fully-qualified-name ordering for independent units, emits prerequisites first, and reports the cycle path when it finds a cycle. The family package determines both the Java package and the relative source path (for example, `io.joshuasalcedo.swaswa.ui.button.Button` is written to `io/joshuasalcedo/swaswa/ui/button/Button.java`). Component-specific mapping remains in the consuming module.

`JavaSourceModelReader` uses JavaParser to read an intentionally limited outline: package, imports, public class/interface name, field declarations, constructor signatures, method signatures, and nested type names. It does not round-trip method bodies, comments, annotations, exact formatting, or arbitrary Java syntax into a generation model. No full reverse Java-to-template conversion is claimed. The general `JavaClassModel` supports structured class declarations and caller-provided constructor/method body snippets, fields, and nested declarations.

The supported non-Java models are deliberately scoped: HTML supports documents, nested elements, escaped text, sorted attributes, and standard void elements; CSS supports selector rules and ordered declarations (not at-rules or selector parsing); JavaScript supports const/let declarations, expressions, return statements, and function declarations. They are forward renderers, not cross-format converters. Java member bodies are represented as individual statement lines for practical generator flexibility; type/member structure, signatures, imports, fields, enum constants, and nested declarations remain typed.

Other current component generators represent most mutable properties through `ReactElement`'s typed Java facade methods backed by a centralized `Map<String,Object>` property store; `HtmlLiteral` values serialize to their DOM literal. A repository scan found 514 `ReactElement` subclasses under `swaswa-component/src/main/java` (the Button is separately migrated in `swaswa-ui`). They are intentionally not mass-edited. A staged migration should first stabilize shared property metadata and template APIs, then migrate one generated component family at a time with contract snapshots, typed fields only where identity/state requires them, parity tests, and compatibility wrappers as needed.

## CSS

`io.joshuasalcedo.swaswa.css.foundation` exposes `CssFile`, `GlobalCssFile`, `CssToken`, `CssTokens`, and `CssRuntime`. A file can come from a filesystem path or classpath resource, custom CSS can remain raw source, and styles can be composed. `CssTokens` validates CSS custom-property names and values and emits a stable ordered `:root, :host` rule. `GlobalCssFile` is the shared Tailwind entry plus optional token CSS. Component design presets provide light and dark values through this CSS token contract; CSS owns validation and serialization.

`CssRuntime.install(View, CssFile)` uses only the public `View.eval` API to create or replace a named `<style>` element and reapplies it after page loads. Its executor seam is covered without starting FFI. `ComposerToolBarCssFile.install(View)` uses the same API. This provides a CSS update path without changing FFI or introducing another script transport.

## JavaScript and TypeScript

`swaswa-utilities` remains independent of all Swaswa modules. Its `TypeScriptCompiler` invokes a configurable TypeScript compiler executable and emits browser-targeted ES2022 JavaScript into a caller-selected directory. Configure it with the system property `swaswa.typescript.compiler` or environment variable `SWASWA_TSC`; otherwise it invokes `tsc` from `PATH`. Node.js and the TypeScript compiler package are external build requirements and are not bundled. Compiler failures and missing tools stop generation with a diagnostic.

During `swaswa-javascript`'s Maven `process-resources` phase, `.ts` files in `src/main/resources/scripts-ts` are compiled to `target/classes/scripts-ts`. During `process-classes`, deterministic Java handles are generated for `.js` assets and the emitted `.js` assets. Handles point to packaged resources; they do not inline source in Java. `withSource` is a stable customization entry point. The generated handle test checks the emitted JavaScript is available from the packaged resource path. TypeScript remains non-executable until that compilation phase has run; direct generator and runtime calls reject uncompiled TypeScript.

`JavaScriptRuntime.inject(View, JavaScriptFile)` delegates to `View.eval`. `GraalJavaScriptRuntime` is the separate embedded JVM execution path in this module; it evaluates JavaScript assets without a WebView and disables host access and I/O by default. It does not transpile TypeScript or replace the generator's TypeScript Compiler API sidecar. `swaswa-dom` uses the WebView injection adapter to install its packaged page runtime; typed DOM expressions and calls continue to use the same underlying public FFI eval mechanism.

## HTML

`swaswa-html` exports `io.joshuasalcedo.swaswa.html.foundation`. It uses jsoup for standards-aware parsing and keeps the original source string for `markup()`, so custom tags and attributes survive because the parser is not used to serialize the document. Filesystem HTML can resolve relative filesystem CSS/JS files; classpath HTML resolves sibling classpath resources. Inline style and script blocks are exposed as typed CSS and JavaScript values. Duplicate local references are collapsed. Remote URLs, fragments, query strings, invalid paths, missing assets, and classpath traversal are errors.

`HtmlRuntime.render` embeds discovered styles and scripts in a static document, and `HtmlRuntime.load` passes it to public `View.loadHtml`. The current representation stores CSS and JavaScript assets in separate lists, so the renderer inserts styles and then scripts before `</head>` (or prefixes the source if there is no head); it does not preserve the original interleaving or execution position of linked and inline assets. Live DOM changes remain the responsibility of `swaswa-dom`.

## Tailwind and design tokens

Tailwind's Java utility catalogue remains generated from Tailwind data. `TailwindCssFile.of(Utility...)` adapts typed utilities and Tailwind's base variables into the shared `CssFile` contract, so callers can compose it with component CSS. The existing `TailwindProcessor` still implements the FFI CSS processor service for its legacy stylesheet-loading path; that compatibility layer has not been removed.

The component feature copies the real composer toolbar stylesheet into its jar. `ComposerToolBarCssFile` exposes that resource, typed sizing overrides, arbitrary custom CSS composition, and live installation. The feature build runs Vite/Tailwind and checks that `.nt-ctool` and `.nt-formatbar` appear in the emitted `ui.css`; this verifies classes from the packaged composer stylesheet reach the artifact. It does not prove Tailwind scans arbitrary classpath Java resources; the composer source is explicitly copied into the web build input.

`GlobalCssFile` and `CssTokens` are the shared token contract. A future preset or component should supply a `CssFile` or `CssTokens` value and compose/install it; it should not create a second token registry. Tailwind values currently adapt to this contract rather than owning it.

## React and DOM layers

`swaswa-react` packages its React 19 runtime in the jar and has a Vite/npm build path (`npm run build` from `swaswa-react/src/build`). It depends on the CSS foundation, and `React.installStyles(View, CssFile)` installs shared styles through `CssRuntime`. React-specific rendering and component APIs stay in this module. The Java build does not need Node to run an already packaged application.

`swaswa-dom` is a separate typed live-document layer. It offers typed eval results, page function binding, clipboard access, geometry, and observable browser state. Its JavaScript runtime adapter is testable through the executor seam; native WebView integration tests are gated by the test setup. DOM APIs should not mutate React-owned nodes behind React's renderer.

## Component migration

The composer toolbar is the representative component integration: CSS is a classpath-backed `CssFile`, customization is typed or caller-authored CSS, and `install(View)` applies it without editing generated wrappers. The component build's Tailwind artifact check is reproducible with:

```powershell
Push-Location swaswa-component/src/build/ui-feature
node --experimental-strip-types build.ts --web
Pop-Location
```

This is a narrow example, not a completed migration of every component or preset. Future components should depend on the public CSS, HTML, JavaScript, Tailwind, React, or DOM APIs as needed, and keep customization outside generated files.

### First generated components in `swaswa-ui`

`swaswa-ui` is the temporary forward module for replacing `swaswa-component`. The first migrated API is the generated `io.joshuasalcedo.swaswa.ui.button.SwaButton`. It uses `swaswa-react` for Java-to-React props/events/children and the existing FFI `ButtonBase` role through React's transitive FFI dependency. It uses `swaswa-css` only for caller-owned style additions. The UI module has no Maven, JPMS, or Java source dependency on `swaswa-component`.

During this first migration, `swaswa-ui/src/build/ui/src/components/ui/button.tsx` is the rendering source of truth. The UI build uses its own npm lockfile and installed Vite/TypeScript/Tailwind tooling to produce a Button-only React registration bundle. The produced JavaScript resource is generated under `swaswa-ui/target/generated-resources/swaswa-ui` and packaged in the module.

The Shadcn-specific Button extraction and validation step lives at `swaswa-ui/src/build/generator/ButtonModelBuilder.mjs`; the reusable TypeScript analyzer, Java mapping DSL, and Java template renderer live in `swaswa-generator`, while the UI build writer enforces ownership and write-if-changed. The extractor verifies the resolved Button prop type signature, Base UI primitive, variant/size values, defaults, and HTML `type` values, then writes a structured dependency plan. A second mapping request uses the shared Java DSL to emit the TS-derived `SwaButtonTypeScriptContract`. Maven then builds the Button-only Vite/Tailwind bundle and checks representative generated selectors. The normal UI build emits only UI-owned Button sources; the Card composition example is opt-in and must not make `swaswa-ui` depend on `swaswa-component`.

The generated family layout adds `io.joshuasalcedo.swaswa.ui.button.Button` at `io/joshuasalcedo/swaswa/ui/button/Button.java`, the compatibility facade `SwaButton`, and the TS-derived `SwaButtonTypeScriptContract`. The contract contains typed getters for `variant`, `size`, and `type`, and `SwaButton` implements it. Existing callers can continue using `SwaButton`; the family-named API does not replace or rename the established public type. The Card composition example remains an opt-in fixture and is not part of the standard UI artifact. This does not migrate the other component families.

The generated Button contains the required nested `SwaButton.SwaButtonStyle`; there is no standalone `SwaButtonCssFile`. The style view wraps the existing `ReactElement.getStyle()` model, so `button.style()` reads live values and `button.style(style)` updates the same prop/style model without a second mutable copy. CSS values use `CssProperty`, `CssToken`, and `CssTokens`; `SwaButtonStyle` implements `CssFile`, composes caller CSS, and accepts typed Tailwind `Utility` values which update the button's existing class model. Its default preset adds no duplicate CSS: the canonical shadcn/Tailwind rules are included in the generated JavaScript renderer bundle. The Button web build verifies `.inline-flex`, `.rounded-lg`, `.bg-primary`, and `.h-8` in the emitted Tailwind CSS. Future components should follow the same approach: a typed/validated contract, a generated Java handle, canonical React implementation and Tailwind source, plus handwritten customization code kept outside generated files.

The migrated facade retains the old `SwaButton` constructors/children behavior, `type`, `variant`, `size`, disabled/focusable/native-button properties, and focus/blur/click listeners. It no longer implements `io.joshuasalcedo.swaswa.component.ButtonBase`, because that interface is owned by the module this migration is replacing and `swaswa-ui` must not depend on it. Callers typed directly to that legacy interface need to use `SwaButton` or its own API. The facade adds form attributes, common focus/semantic attributes, ARIA text properties, and keyboard listeners. The no-argument constructor now explicitly applies the visual `DEFAULT` variant and size; this differs from the old Java getter state, where `getVariant()` and `getSize()` were null and the TSX supplied visual defaults. `label()`/`label(String)` operate on the existing child tree, with `new SwaButton("Submit")` as the convenience constructor. Click handlers support both `onClick(Runnable)` and event-aware `onClick(ReactListener)`. Registration and typed callback compilation are tested; an actual live WebView click has not yet been exercised for this migration.

## Verification and current limitations (2026-11-29)

- Utilities: 2 focused tests pass for optional empty inputs and clear missing-compiler diagnostics. The utility module has no Swaswa dependencies.
- CSS: 6 focused tests pass, including token output and live stylesheet adapter script generation.
- JavaScript: 8 tests pass. The Maven lifecycle compiled the TypeScript fixture, generated its Java handle, and loaded the packaged emitted script. A TypeScript executable is required for builds with `.ts` resources.
- HTML: 9 focused tests pass for filesystem/classpath assets, self-contained rendering, and the FFI loader adapter seam.
- Tailwind: 15 focused tests pass. The real component web build reported `composer toolbar selectors verified in packaged ui.css`.
- DOM: 4 focused tests pass.
- React: `npm run build` succeeded. Its 8-test Maven suite passed on the final run, including an end-to-end Windows WebView example that installs shared CSS tokens and styles a page containing a React component. Two earlier runs saw intermittent page-state timing assertions (`Inbox:3` and `Ana`) that did not recur on the final run.
- Component: 4 focused tests pass, including composer stylesheet packaging/customization and design presets using the CSS token contract.
- No full root `mvn verify` was run. `mvn -pl swaswa-ui -am compile` passed across the selected reactor. The selected reactor `-am test` attempt stopped in the existing FFI `clean-test-profile` because Windows could not delete a locked `target/webview-profile/tests/EBWebView/lockfile`; module-level generator and UI verifications passed independently.
- `just tool check dependencies` reports 23 Java source dependency edges, 0 cycles, 0 split packages, and 0 parse errors. This is an import/source graph check, not Maven's semantic dependency resolution.
- Runtime checks were performed on Windows only. macOS, Linux, and a live cross-platform WebView style update remain to be checked.
- The CSS foundation provides composable files and validated design tokens, but not a complete typed CSS rule/property builder. Raw custom CSS remains supported by design.
- The HTML module currently provides standards-aware file parsing, asset discovery, rendering, and loading; typed element/attribute construction and an HTML source generator are not implemented yet.
- Static HTML loading embeds assets, but does not preserve original asset ordering/positions. A future typed document model can retain ordering if that becomes required.
- Tailwind class discovery is verified for the explicitly copied composer stylesheet. General classpath/generated-source scanning is not configured.
- React is wired to the CSS token contract, but the default shadcn/Tailwind web appearance is not yet generated from a unified shared preset pipeline. Only the live example and composer demonstrate foundation CSS application.
- The component update is limited to the composer stylesheet and the design-preset token adapter; the component tree has not been migrated onto typed HTML/Tailwind/DOM APIs.
- Shared generator/DSL Button slice (2026-11-29): `mvn -pl swaswa-ui -am -DskipTests clean compile` passed after the UI build generated `SwaButtonTypeScriptContract` from the canonical TSX props through `TypeScriptJavaMappingDsl`. Tailwind/Vite built and verified representative selectors. The normal build compiled three Button Java outputs and did not emit the Card composition fixture. Full Button test suite, all-primitive UI migration, live WebView interaction, and non-Windows behavior were not verified in this slice.

