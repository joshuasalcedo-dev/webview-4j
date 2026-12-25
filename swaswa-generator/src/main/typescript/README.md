# TypeScript Compiler API sidecar

This sidecar is owned by `swaswa-generator`. It parses a TS/TSX project with the pinned TypeScript Compiler API and returns deterministic JSON for the Java generator to translate into its existing typed models and FreeMarker templates.

It reports exported PascalCase declarations, resolved props and optionality, imports, JSX tags, statically discoverable class strings, and compiler diagnostics. It does not emit Java, write generated files, depend on React at runtime, or contain component-specific translation rules.

## Install and use

Run `npm ci` in this directory once. Then send a JSON request on stdin:

```json
{"tsconfig":"S:/path/to/project/tsconfig.json","sourceFiles":["S:/path/to/project/src/components/button.tsx"]}
```

In PowerShell, run `Get-Content request.json -Raw | npm run analyze` to print the analysis model to stdout. Omit `sourceFiles` to analyze project source files from the TypeScript configuration.

The Java entry point is `io.joshuasalcedo.swaswa.generator.TypeScriptAnalyzer`. Construct it with this directory and call `analyze(tsconfig, sourceFiles)`. Node.js 22+ and the sidecar's installed npm dependencies are required only when TypeScript analysis is requested; the Java, HTML, CSS, and JavaScript renderers do not require Node.

For the complete in-memory path, use `TypeScriptJavaSourceGenerator.generate(tsconfig, sourceFiles, mappings)`. The typed fluent DSL configures shared defaults and exact source/export rules for package, Java type name, superclass/imports, TypeScript type and prop overrides, and generated-type prerequisites. The generic translator creates typed Java fields and accessors, a no-argument constructor, and nested enums for string-literal unions; the shared Java renderer returns package-relative sources. The returned `RenderedJavaSource` values can be inspected or passed to a consumer-owned writer. Prerequisites go to `JavaSourcePlan`, which orders dependencies and reports missing types or cycles. Unsupported props and TypeScript compiler errors fail translation instead of being silently dropped.

Example mapping DSL:

```java
var mappings = TypeScriptJavaMappingDsl.builder("io.example.ui")
        .classPrefix("Swa")
        .extendsType("ReactElement")
        .importType("io.joshuasalcedo.swaswa.react.ReactElement")
        .mapType("ReactNode", "Node")
        .importType("io.joshuasalcedo.swaswa.html.Node")
        .component("src/components/ui/button.tsx", "Button")
            .packageName("io.example.ui.button")
            .typeName("SwaButton")
            .mapProp("onClick", "Runnable")
            .done()
        .build();

var generated = new TypeScriptJavaSourceGenerator(sidecarDirectory)
        .generate(tsconfig, sourceFiles, mappings);
```

The generator does not infer a superclass, package scheme, component behavior, event contract, or runtime integration from JSX. The consuming module supplies those rules. An exact source path is relative to the tsconfig directory, as reported by the analyzer. Add `.dependsOn("qualified.Name")` when a generated type requires another generated type first; the name must exist in the plan or be declared as an external dependency.

Paths in results are relative to the TypeScript configuration directory. Component, prop, JSX tag, class-value, import, and diagnostic collections are sorted so output is stable across repeated runs.
