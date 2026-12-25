package io.joshuasalcedo.swaswa.generator;

import io.joshuasalcedo.swaswa.generator.model.RenderedJavaSource;
import io.joshuasalcedo.swaswa.generator.model.TypeScriptJavaTranslationOptions;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;

/** End-to-end, filesystem-free TypeScript analysis, Java-model translation, and shared-template rendering entry point. */
public final class TypeScriptJavaSourceGenerator {
    private final TypeScriptAnalyzer analyzer;
    private final TypeScriptJavaModelTranslator translator;
    private final JavaTemplateRenderer renderer;

    public TypeScriptJavaSourceGenerator(Path sidecarDirectory) {
        this(new TypeScriptAnalyzer(sidecarDirectory), new TypeScriptJavaModelTranslator(), new JavaTemplateRenderer());
    }

    public TypeScriptJavaSourceGenerator(TypeScriptAnalyzer analyzer, TypeScriptJavaModelTranslator translator,
            JavaTemplateRenderer renderer) {
        this.analyzer = Objects.requireNonNull(analyzer, "analyzer");
        this.translator = Objects.requireNonNull(translator, "translator");
        this.renderer = Objects.requireNonNull(renderer, "renderer");
    }

    /** Returns rendered, package-relative Java source strings; it does not create or overwrite files. */
    public List<RenderedJavaSource> generate(Path tsconfig, List<Path> sourceFiles,
            Function<io.joshuasalcedo.swaswa.generator.model.TypeScriptComponentModel, TypeScriptJavaTranslationOptions> optionsFor)
            throws IOException, InterruptedException {
        var analysis = analyzer.analyze(tsconfig, sourceFiles);
        var plan = translator.translate(analysis, optionsFor);
        return renderer.renderPlan(plan);
    }

    /** Uses a typed fluent mapping DSL to apply consumer-owned defaults and per-component rules. */
    public List<RenderedJavaSource> generate(Path tsconfig, List<Path> sourceFiles, TypeScriptJavaMappingDsl mappings)
            throws IOException, InterruptedException {
        return generate(tsconfig, sourceFiles, Objects.requireNonNull(mappings, "mappings")::optionsFor);
    }
}
