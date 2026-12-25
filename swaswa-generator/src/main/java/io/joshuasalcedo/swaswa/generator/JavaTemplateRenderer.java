package io.joshuasalcedo.swaswa.generator;

import freemarker.template.Configuration;
import freemarker.template.TemplateException;
import freemarker.template.TemplateExceptionHandler;
import freemarker.cache.StringTemplateLoader;
import io.joshuasalcedo.swaswa.generator.model.CssStylesheetModel;
import io.joshuasalcedo.swaswa.generator.model.HtmlDocumentModel;
import io.joshuasalcedo.swaswa.generator.model.JavaScriptProgramModel;
import io.joshuasalcedo.swaswa.generator.model.JavaClassModel;
import io.joshuasalcedo.swaswa.generator.model.JavaSourcePlan;
import io.joshuasalcedo.swaswa.generator.model.RenderedJavaSource;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.List;

/** Renders typed generation models to source text. Rendering never writes to a filesystem. */
public final class JavaTemplateRenderer {
    private final Configuration templates;

    public JavaTemplateRenderer() {
        templates = new Configuration(Configuration.VERSION_2_3_34);
        templates.setTemplateLoader(loadTemplates());
        templates.setDefaultEncoding(StandardCharsets.UTF_8.name());
        templates.setTemplateExceptionHandler(TemplateExceptionHandler.RETHROW_HANDLER);
        templates.setLogTemplateExceptions(false);
        templates.setWrapUncheckedExceptions(true);
    }

    private static StringTemplateLoader loadTemplates() {
        StringTemplateLoader loader = new StringTemplateLoader();
        for (String name : List.of("java-class.java.ftl", "html.html.ftl", "css.css.ftl", "javascript.js.ftl")) {
            try (InputStream stream = JavaTemplateRenderer.class.getModule().getResourceAsStream("templates/" + name)) {
                if (stream == null) throw new IllegalStateException("Missing generator template: " + name);
                try (InputStreamReader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
                    StringWriter source = new StringWriter();
                    reader.transferTo(source);
                    loader.putTemplate(name, source.toString());
                }
            } catch (IOException exception) {
                throw new IllegalStateException("Could not load generator template: " + name, exception);
            }
        }
        return loader;
    }

    public String render(JavaClassModel model) { return renderTemplate("java-class.java.ftl", Objects.requireNonNull(model, "model")); }
    public List<RenderedJavaSource> renderPlan(JavaSourcePlan plan) {
        return new JavaSourcePlanner().order(Objects.requireNonNull(plan, "plan")).stream().map(unit -> {
            JavaClassModel model = unit.source();
            String relativePath = model.packageName().replace('.', '/') + "/" + model.type().name() + ".java";
            return new RenderedJavaSource(unit.qualifiedName(), relativePath, model.headerComment(), render(model));
        }).toList();
    }
    public String render(HtmlDocumentModel model) { return renderTemplate("html.html.ftl", Objects.requireNonNull(model, "model")); }
    public String render(CssStylesheetModel model) { return renderTemplate("css.css.ftl", Objects.requireNonNull(model, "model")); }
    public String render(JavaScriptProgramModel model) { return renderTemplate("javascript.js.ftl", Objects.requireNonNull(model, "model")); }

    private String renderTemplate(String name, Object model) {
        try (StringWriter output = new StringWriter()) {
            templates.getTemplate(name).process(model, output);
            return output.toString();
        } catch (IOException | TemplateException exception) {
            throw new IllegalArgumentException("Could not render Java template " + name, exception);
        }
    }
}
