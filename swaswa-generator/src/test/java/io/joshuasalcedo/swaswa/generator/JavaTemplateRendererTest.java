package io.joshuasalcedo.swaswa.generator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.joshuasalcedo.swaswa.generator.model.CssDeclarationModel;
import io.joshuasalcedo.swaswa.generator.model.CssRuleModel;
import io.joshuasalcedo.swaswa.generator.model.CssStylesheetModel;
import io.joshuasalcedo.swaswa.generator.model.HtmlDocumentModel;
import io.joshuasalcedo.swaswa.generator.model.HtmlNodeModel;
import io.joshuasalcedo.swaswa.generator.model.JavaClassModel;
import io.joshuasalcedo.swaswa.generator.model.JavaConstructorModel;
import io.joshuasalcedo.swaswa.generator.model.JavaFieldModel;
import io.joshuasalcedo.swaswa.generator.model.JavaMethodModel;
import io.joshuasalcedo.swaswa.generator.model.JavaParameterModel;
import io.joshuasalcedo.swaswa.generator.model.JavaScriptProgramModel;
import io.joshuasalcedo.swaswa.generator.model.JavaScriptStatementModel;
import io.joshuasalcedo.swaswa.generator.model.JavaTypeModel;
import io.joshuasalcedo.swaswa.generator.model.JavaSourcePlan;
import io.joshuasalcedo.swaswa.generator.model.JavaSourceUnit;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class JavaTemplateRendererTest {
    @TempDir Path temp;

    @Test
    void typedJavaTemplateRendersDeclarationsRepeatablyAndHasNoFilesystemSideEffects() throws Exception {
        var metadata = new JavaTypeModel("class", "public static final", "Metadata", null, null, List.of(), List.of(),
                List.of(), List.of(), List.of(new JavaMethodModel("public", "int", "version", List.of(), List.of(), List.of("return 1;"))), List.of());
        var model = new JavaClassModel("// generated", "sample.api", List.of("java.util.Objects"),
                new JavaTypeModel("class", "public", "Widget", "Example widget", "BaseWidget", List.of("Runnable"), List.of(),
                        List.of(new JavaFieldModel("private final", "String", "name", "\"ok\"")),
                        List.of(new JavaConstructorModel("public", "Widget", List.of(new JavaParameterModel("String", "name")), List.of("this.name = Objects.requireNonNull(name);"))),
                        List.of(new JavaMethodModel("public", "String", "name", List.of(), List.of(), List.of("return name;"))), List.of(metadata)));
        var renderer = new JavaTemplateRenderer();
        String first = renderer.render(model);
        String second = renderer.render(model);
        assertEquals(first, second);
        assertTrue(first.contains("package sample.api;"));
        assertTrue(first.contains("// generated"));
        assertTrue(first.contains("import java.util.Objects;"));
        assertTrue(first.contains("private final String name = \"ok\";"));
        assertTrue(first.contains("public Widget(String name)"));
        assertTrue(first.contains("public String name()"));
        assertTrue(first.contains("public static final class Metadata"));
        try (var paths = Files.list(temp)) { assertFalse(paths.findAny().isPresent()); }
    }

    @Test
    void rendersHtmlCssAndJavaScriptModelsToDeterministicStrings() throws Exception {
        var renderer = new JavaTemplateRenderer();
        String html = renderer.render(new HtmlDocumentModel("DOCTYPE html", "en", "Demo", List.of(), List.of(
                HtmlNodeModel.element("main", java.util.Map.of("class", "shell"), List.of(HtmlNodeModel.textNode("Hello <Swa>"))))));
        assertEquals(html, renderer.render(new HtmlDocumentModel("DOCTYPE html", "en", "Demo", List.of(), List.of(
                HtmlNodeModel.element("main", java.util.Map.of("class", "shell"), List.of(HtmlNodeModel.textNode("Hello <Swa>")))))));
        assertTrue(html.contains("<main class=\"shell\">"), html);
        assertTrue(html.contains("Hello &lt;Swa&gt;"), html);
        assertTrue(html.contains("</main>"), html);
        var cssModel = new CssStylesheetModel(List.of(new CssRuleModel(".card", List.of(new CssDeclarationModel("color", "rebeccapurple")))));
        assertEquals(renderer.render(cssModel), renderer.render(cssModel));
        assertTrue(renderer.render(cssModel).contains(".card {"));
        var jsModel = new JavaScriptProgramModel(List.of(
                new JavaScriptStatementModel("const", "answer", "42", List.of(), List.of()),
                new JavaScriptStatementModel("function", "readAnswer", null, List.of(), List.of(
                        new JavaScriptStatementModel("return", null, "answer", List.of(), List.of())))));
        assertEquals("const answer = 42;\nfunction readAnswer() {\n  return answer;\n}\n", renderer.render(jsModel));
        try (var paths = Files.list(temp)) { assertFalse(paths.findAny().isPresent()); }
    }

    @Test
    void javaSourceReaderRoundTripsOnlyTheDocumentedStructuralSubset() throws Exception {
        Path file = temp.resolve("Example.java");
        Files.writeString(file, "package sample;\nimport java.util.List;\npublic class Example { private int count; public Example() {} public int count() { return count; } static class Detail {} }");
        var outline = new JavaSourceModelReader().read(file);
        assertEquals("sample", outline.packageName());
        assertEquals(List.of("java.util.List"), outline.imports());
        assertEquals("Example", outline.typeName());
        assertTrue(outline.fields().getFirst().contains("int count"));
        assertTrue(outline.constructors().getFirst().contains("Example()"));
        assertTrue(outline.methods().getFirst().contains("int count()"));
        assertEquals(List.of("Detail"), outline.nestedTypes());
    }

    @Test
    void componentFieldPlanOrdersPrerequisitesAndUsesPackageRelativeSourcePaths() {
        var button = sourceUnit("sample.button", "Button", List.of());
        var cardModel = new JavaClassModel("// card", "sample.card", List.of("sample.button.Button"),
                new JavaTypeModel("class", "public", "Card", null, null, List.of(), List.of(),
                        List.of(new JavaFieldModel("private final", "Button", "button", "new Button()")),
                        List.of(), List.of(), List.of()));
        var card = new JavaSourceUnit(cardModel, List.of("sample.button.Button"));
        var rendered = new JavaTemplateRenderer().renderPlan(new JavaSourcePlan(List.of(card, button)));
        assertEquals(List.of("sample.button.Button", "sample.card.Card"), rendered.stream().map(item -> item.qualifiedName()).toList());
        assertEquals(List.of("sample/button/Button.java", "sample/card/Card.java"), rendered.stream().map(item -> item.relativePath()).toList());
        assertTrue(rendered.get(1).source().contains("private final Button button = new Button();"));
        assertTrue(rendered.get(1).source().contains("import sample.button.Button;"));
    }

    @Test
    void independentSourceUnitsHaveStableQualifiedNameOrder() {
        var plan = new JavaSourcePlan(List.of(sourceUnit("zeta", "Zed", List.of()), sourceUnit("alpha", "Alpha", List.of())));
        assertEquals(List.of("alpha.Alpha", "zeta.Zed"), new JavaSourcePlanner().order(plan).stream()
                .map(JavaSourceUnit::qualifiedName).toList());
    }

    @Test
    void alreadyGeneratedPrerequisitesCanBeDeclaredAsExternalDependencies() {
        var card = sourceUnit("sample.card", "Card", List.of("sample.button.Button"));
        var plan = new JavaSourcePlan(List.of(card), List.of("sample.button.Button"));
        assertEquals(List.of("sample.card.Card"), new JavaSourcePlanner().order(plan).stream()
                .map(JavaSourceUnit::qualifiedName).toList());
    }

    @Test
    void dependencyCyclesAreReportedWithTheCyclePath() {
        var alpha = sourceUnit("family", "Alpha", List.of("family.Beta"));
        var beta = sourceUnit("family", "Beta", List.of("family.Alpha"));
        var error = assertThrows(IllegalArgumentException.class,
                () -> new JavaSourcePlanner().order(new JavaSourcePlan(List.of(alpha, beta))));
        assertTrue(error.getMessage().contains("family.Alpha -> family.Beta -> family.Alpha"), error.getMessage());
    }

    @Test
    void optionalWriterChangesOnlyDifferentText() throws Exception {
        Path target = temp.resolve("nested/Source.java");
        assertTrue(GeneratedSourceWriter.writeIfChanged(target, "class Source {}\n"));
        var originalTime = Files.getLastModifiedTime(target);
        assertFalse(GeneratedSourceWriter.writeIfChanged(target, "class Source {}\n"));
        assertEquals(originalTime, Files.getLastModifiedTime(target));
        assertTrue(GeneratedSourceWriter.writeIfChanged(target, "class Source { int n; }\n"));
    }

    private static JavaSourceUnit sourceUnit(String packageName, String name, List<String> dependencies) {
        var type = new JavaTypeModel("class", "public", name, null, null, List.of(), List.of(), List.of(), List.of(), List.of(), List.of());
        return new JavaSourceUnit(new JavaClassModel("// generated", packageName, List.of(), type), dependencies);
    }
}
