package io.joshuasalcedo.swaswa.generator;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.joshuasalcedo.swaswa.generator.model.RenderedJavaSource;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

/** Generic JSON build adapter for the in-memory TypeScript-to-Java generation API. */
public final class TypeScriptJavaSourceGenerationMain {
    private static final ObjectMapper JSON = new ObjectMapper();

    private TypeScriptJavaSourceGenerationMain() {}

    /** Reads a mapping request and writes rendered source metadata/content to stdout; it never writes source files. */
    public static void main(String[] args) throws Exception {
        if (args.length != 1) throw new IllegalArgumentException("usage: TypeScriptJavaSourceGenerationMain <request.json>");
        Request request = JSON.readValue(Path.of(args[0]).toFile(), Request.class);
        var mappings = mappings(request);
        List<RenderedJavaSource> generated = new TypeScriptJavaSourceGenerator(Path.of(request.sidecarDirectory()))
                .generate(Path.of(request.tsconfig()), request.sourceFiles().stream().map(Path::of).toList(), mappings.build());
        System.out.print(JSON.writeValueAsString(generated));
    }

    private static TypeScriptJavaMappingDsl.Builder mappings(Request request) {
        var mappings = TypeScriptJavaMappingDsl.builder(request.basePackage())
                .classPrefix(orEmpty(request.classPrefix()));
        if (request.declarationKind() != null) mappings.declarationKind(request.declarationKind());
        addAll(request.imports(), mappings::importType);
        addEntries(request.typeMappings(), mappings::mapType);
        addEntries(request.propTypeMappings(), mappings::mapProp);
        addAll(request.includedProps(), name -> { mappings.includeProps(name); return null; });
        for (ComponentRule rule : request.components()) {
            var component = mappings.component(rule.sourceFile(), rule.exportName());
            if (rule.packageName() != null) component.packageName(rule.packageName());
            if (rule.typeName() != null) component.typeName(rule.typeName());
            if (rule.extendsType() != null) component.extendsType(rule.extendsType());
            if (rule.declarationKind() != null) component.declarationKind(rule.declarationKind());
            addAll(rule.imports(), component::importType);
            addEntries(rule.typeMappings(), component::mapType);
            addEntries(rule.propTypeMappings(), component::mapProp);
            addAll(rule.includedProps(), name -> { component.includeProps(name); return null; });
            addAll(rule.dependencies(), component::dependsOn);
            component.done();
        }
        return mappings;
    }

    private static String orEmpty(String value) { return value == null ? "" : value; }
    private static void addAll(List<String> values, java.util.function.Function<String, ?> add) {
        if (values != null) values.forEach(add::apply);
    }
    private static void addEntries(Map<String, String> values, java.util.function.BiConsumer<String, String> add) {
        if (values != null) values.forEach(add);
    }

    public record Request(String sidecarDirectory, String tsconfig, List<String> sourceFiles, String basePackage,
            String classPrefix, String declarationKind, List<String> imports, Map<String, String> typeMappings,
            Map<String, String> propTypeMappings, List<String> includedProps, List<ComponentRule> components) {
        public Request {
            sourceFiles = sourceFiles == null ? List.of() : List.copyOf(sourceFiles);
            imports = imports == null ? List.of() : List.copyOf(imports);
            typeMappings = typeMappings == null ? Map.of() : Map.copyOf(typeMappings);
            propTypeMappings = propTypeMappings == null ? Map.of() : Map.copyOf(propTypeMappings);
            includedProps = includedProps == null ? List.of() : List.copyOf(includedProps);
            components = components == null ? List.of() : List.copyOf(components);
        }
    }

    public record ComponentRule(String sourceFile, String exportName, String packageName, String typeName,
            String extendsType, String declarationKind, List<String> imports, Map<String, String> typeMappings,
            Map<String, String> propTypeMappings, List<String> includedProps, List<String> dependencies) {
        public ComponentRule {
            imports = imports == null ? List.of() : List.copyOf(imports);
            typeMappings = typeMappings == null ? Map.of() : Map.copyOf(typeMappings);
            propTypeMappings = propTypeMappings == null ? Map.of() : Map.copyOf(propTypeMappings);
            includedProps = includedProps == null ? List.of() : List.copyOf(includedProps);
            dependencies = dependencies == null ? List.of() : List.copyOf(dependencies);
        }
    }

}
