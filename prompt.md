
Continue the Swaswa foundation refactor from the current workspace state. Another session has made substantial changes; inspect the current diff and preserve that work.

Use `swaswa-utilities` as the shared, dependency-free foundation for reusable tooling and generators. Do not create a separate repository or a separate Maven workspace module.

## Target architecture to evaluate

Keep module dependencies acyclic and give each module a clear responsibility:

- `swaswa-ffi`: native/webview bridge and low-level runtime.
- `swaswa-html`: HTML elements, document model, attributes, and rendering.
- `swaswa-css` (or the current CSS module name): typed CSS values, classes, stylesheets, and style collection.
- `swaswa-javascript`: typed script/resource model and page injection.
- `swaswa-tailwind`: generated, typed Tailwind utilities built on shared CSS contracts.
- `swaswa-component`: semantic components such as `SwaButton`, composed from the shared foundations.
- `swaswa-utilities`: dependency-free shared helpers, static-analysis APIs, and generators.
- `io.joshuasalcedo.swaswa.utilities.workspace`: repository-only workspace commands that reuse `swaswa-utilities`. Keep this package out of the exported library API and do not make it a separate Maven module.
- `swaswa-demo`: standalone demo project, excluded from the root Maven reactor/module list. Keep its `just` recipes working with its standalone POM.

Add `swaswa-utilities` as a dependency only in modules that use its APIs. Don’t add meaningless dependencies to every module.

## Use the existing utilities

Before writing new analysis or generator helpers, inspect and reuse:

- `SwaswaUtilities.pageStatus(URI)`
- `SwaswaUtilities.analyzeDependencies(Path)`
- `DependencyReport`
- `generator.JavaSourceWriter`
- Java generators under `swaswa-utilities/src/build/generator`
- `just tool scripts`, `just tool check dependencies`, `just tool check page <url>`, and `just tool run <recipe>`

Keep the root `justfile` as the single source of repository recipe definitions. The workspace package should discover and dispatch those recipes rather than duplicating them.

The source dependency analyzer currently derives module relationships from Java imports and `module-info.java`, and reports cycles, split packages, and parse errors. Assess whether it should compare source-derived dependencies with Maven-declared dependencies or use further JDK compiler-model resolution. State its limits accurately; don’t claim full semantic type checking unless implemented.

## Immediate mode, graphics, and WebAssembly

Inspect the existing Rust workspace before changing its structure:

- `swaswa-ffi/native/crates/immediate` is already a separate crate. It currently combines egui UI/frame behavior with Tao, glutin, and OpenGL rendering.
- `swaswa-ffi/native/crates/webview` owns the native webview integration and connects to `immediate`.
- `swaswa-ffi/native/crates/grammar` already builds shared grammar logic for native use and has `wasm32`-specific bindings/dependencies.

Use these boundaries as the starting point:

1. Keep the native immediate-mode crate separate from `webview`.
2. Identify which egui UI and frame behavior can be shared independently of Tao, glutin, and the native OpenGL context.
3. If adding a browser target, put browser context creation, browser events, and JS/WASM entry points in a thin browser adapter crate. Keep Tao and native-only dependencies out of that target using Cargo target-specific dependencies.
4. Treat `grammar`’s WASM build as a target for shared grammar logic. Don’t turn it into a general-purpose WASM module.
5. Create a general graphics crate only if Swaswa has rendering concepts used by multiple backends. Avoid a crate that only wraps egui.
6. Don’t create Maven modules to mirror Rust crate names. Add a Java immediate-mode module only if it becomes a distinct public Java feature with its own dependency boundary.

Check whether `egui_glow` can serve both native and browser rendering in this design. Its project documentation describes glow rendering on native and web; the browser still needs its own host/context and event integration. Compare this with the current Tao/glutin setup before choosing or changing a renderer.

References:

- egui architecture: https://github.com/emilk/egui/blob/main/ARCHITECTURE.md
- egui_glow README: https://github.com/emilk/egui/blob/main/crates/egui_glow/README.md
- Cargo platform-specific dependencies: https://doc.rust-lang.org/cargo/reference/specifying-dependencies.html#platform-specific-dependencies

## Investigate and fix

1. Compare `swaswa-ffi/.../component/base` with `swaswa-component/.../component/base`. Trace types, callers, and module boundaries before consolidating or moving anything.
2. Review the HTML, CSS, JavaScript, and FFI contracts. Reuse typed value objects for classes, stylesheets, scripts, and page resources. Avoid dependency cycles.
3. Audit `swaswa-component` base components for parallel styling vocabularies and raw strings. Prefer typed Tailwind classes and shared CSS values while preserving component behavior and rendered output.
4. Verify HTML and Tailwind generators run from `swaswa-utilities`. Ensure POMs, generated outputs, IDE visibility, and documentation match the actual generation workflow.
5. Review `SwaApplication` metadata, scripts, stylesheets, and typed CSS collection. Verify the reported “META or script as a string” concern against current code before changing metadata APIs.
6. Confirm the root Maven reactor excludes both `swaswa-demo` and any separate workspace module. Keep demo recipes runnable as standalone builds.
7. Review the Rust crate boundaries for immediate mode and the potential browser/WASM host. Split crates only where there is a real reusable API or platform boundary.

## Acceptance criteria

- FFI, HTML, CSS, JavaScript, Tailwind, component, and utilities responsibilities are clear and acyclic.
- Duplicate `component.base` APIs are reconciled based on responsibility.
- Components reuse typed CSS and Tailwind foundations instead of defining a competing style language.
- Generators and shared helpers live in `swaswa-utilities`; generated sources land where the build and IDE expect them.
- The workspace command layer reuses the library and does not add a workspace module to the reactor.
- Demo remains outside the root reactor while its standalone recipes still work.
- The current native immediate-mode path remains separate from the webview bridge.
- Any future browser/WASM UI path has a browser-specific host and excludes native-only dependencies.
- Focused compilation and checks pass, or environment blockers are reported precisely.

Finish with findings, module and crate boundaries, key migrations, generation workflow, verification, and remaining work. Cite concrete file paths and line references.
## Reuse and future web/API tooling

When you find code that acts as a reusable foundation—shared value objects, parsers, generators, metadata models, analyzers, or format converters—assess whether it belongs in `swaswa-utilities`. If it is general-purpose and has no dependency on higher-level Swaswa modules, move or extract it there and have its consumers depend on the utility API. Keep module-specific runtime behavior in its owning module; don’t move code into utilities just to centralize files.

Shape reusable APIs so they can support future tools without locking them to a desktop runtime. Planned use cases include:

- Converting HTML markup into equivalent typed Java HTML/component code.
- Exploring APIs and inspecting page/component status.
- Loading and applying Tailwind classes or a `.css` file as styles.
- Reusing the same typed HTML, CSS, script, and component models when rendering a web page.

As you design or migrate APIs, preserve enough structure and metadata to support those paths: parsed element trees, typed attributes and values, style/class models, script/resource descriptions, and source locations or diagnostics where useful. Prefer adapters that translate between formats over separate, competing models.

Do not build the future web converter or API explorer unless it is necessary for the current refactor. Identify the reusable foundation, place it in the right dependency layer, and document what future tools could build on it. 