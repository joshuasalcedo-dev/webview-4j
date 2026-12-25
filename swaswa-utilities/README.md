# swaswa-utilities

`io.joshuasalcedo.swaswa.utilities` is a dependency-free Java library for shared Swaswa tooling. It has no Swaswa module dependencies; consumers can depend on it without pulling in the UI, webview, or native bridge.

The library currently provides:

- `SwaswaUtilities.pageStatus(URI)` for HTTP page health and title checks.
- `SwaswaUtilities.analyzeDependencies(Path)` for javac-tree-based source import edges, cycles, split packages, and parse errors across the reactor modules.
- `generator.JavaSourceWriter` for stable, write-only-if-changed Java source output.
- Shared standalone Java generators under `src/build/generator`.

The `io.joshuasalcedo.swaswa.utilities.workspace` package is repository-only glue. It reads and runs the root `justfile` recipes and calls the library diagnostics; it is not exported as part of the module API and is not a separate Maven module.

From the repository root:

```text
just tool scripts
just tool check dependencies
just tool check page http://localhost:8080/
just tool run <recipe>
```

The page check reports HTTP transport status, response content type, response time, and HTML title. The Java dependency analyzer reports relationships inferred from imports and `module-info.java`; it does not replace Maven's dependency resolution or full semantic type checking.
