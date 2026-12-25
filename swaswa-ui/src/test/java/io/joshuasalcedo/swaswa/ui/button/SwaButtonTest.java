package io.joshuasalcedo.swaswa.ui.button;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.joshuasalcedo.swaswa.css.CssProperty;
import io.joshuasalcedo.swaswa.css.foundation.CssFile;
import io.joshuasalcedo.swaswa.css.foundation.CssToken;
import io.joshuasalcedo.swaswa.tailwind.Tw;
import io.joshuasalcedo.swaswa.generator.GeneratedSourceWriter;
import io.joshuasalcedo.swaswa.generator.JavaTemplateRenderer;
import io.joshuasalcedo.swaswa.generator.model.JavaClassModel;
import io.joshuasalcedo.swaswa.generator.model.JavaSourcePlan;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.lang.reflect.Modifier;
import org.junit.jupiter.api.Test;

class SwaButtonTest {

    @Test
    void exposesCanonicalTypedValuesAndDefaultPreset() {
        assertEquals(Arrays.asList("default", "outline", "secondary", "ghost", "destructive", "link"),
                Arrays.stream(SwaButton.Variant.values()).map(SwaButton.Variant::literal).toList());
        assertEquals(Arrays.asList("default", "xs", "sm", "lg", "icon", "icon-xs", "icon-sm", "icon-lg"),
                Arrays.stream(SwaButton.Size.values()).map(SwaButton.Size::literal).toList());
        assertEquals(Arrays.asList("button", "submit", "reset"),
                Arrays.stream(SwaButton.Type.values()).map(SwaButton.Type::literal).toList());

        SwaButton button = new SwaButton();
        assertEquals(SwaButton.Variant.DEFAULT, button.variant());
        assertEquals(SwaButton.Size.DEFAULT, button.size());
        assertEquals(SwaButton.Type.BUTTON, button.type());
        assertFalse(Modifier.isFinal(SwaButton.class.getModifiers()));
        assertEquals(SwaButton.Variant.class, fieldType("variant"));
        assertEquals(SwaButton.Size.class, fieldType("size"));
        assertEquals(SwaButton.Type.class, fieldType("type"));
        assertTrue(SwaButton.class.isAssignableFrom(ExtensibleButton.class));
    }

    @Test
    void typedAccessorsKeepFieldsAndReactPropsSynchronized() {
        var button = new ExtensibleButton();
        button.variant(SwaButton.Variant.OUTLINE).size(SwaButton.Size.ICON_XS).type(SwaButton.Type.SUBMIT);
        assertEquals(SwaButton.Variant.OUTLINE, button.getVariant());
        assertEquals(SwaButton.Size.ICON_XS, button.getSize());
        assertEquals(SwaButton.Type.SUBMIT, button.getType());
        assertEquals(SwaButton.Variant.OUTLINE.literal(), button.readProp("variant"));
        assertEquals(SwaButton.Size.ICON_XS.literal(), button.readProp("size"));
        assertEquals(SwaButton.Type.SUBMIT.literal(), button.readProp("type"));
        assertThrows(NullPointerException.class, () -> button.setVariant(null));
    }

    @Test
    void mapsLabelChildrenAttributesAndAccessibilityThroughTheReactModel() {
        SwaButton button = new SwaButton("Save")
                .type(SwaButton.Type.SUBMIT)
                .variant(SwaButton.Variant.OUTLINE)
                .size(SwaButton.Size.ICON_XS)
                .name("save")
                .form("editor")
                .disabled(true)
                .setFocusableWhenDisabled(true)
                .ariaLabel("Save document")
                .ariaDescribedBy("save-help")
                .role("button")
                .tabIndex(2);

        assertEquals("Button", button.getComponent());
        assertEquals(1, button.getComponentCount());
        assertEquals(SwaButton.Type.SUBMIT, button.type());
        assertEquals(SwaButton.Variant.OUTLINE, button.variant());
        assertEquals(SwaButton.Size.ICON_XS, button.size());
        assertEquals("save", button.name());
        assertEquals("editor", button.getForm());
        assertTrue(button.disabled());
        assertTrue(button.isFocusableWhenDisabled());
        assertEquals("Save document", button.getAriaLabel());
        assertEquals("save-help", button.getAriaDescribedBy());
        assertEquals("button", button.getRole());
        assertEquals(2, button.tabIndex());

        button.label("Updated");
        assertEquals("Updated", button.label());
    }

    @Test
    void supportsRunnableAndEventAwareClickCallbacksAndPackagesItsRenderer() throws IOException {
        SwaButton button = new SwaButton()
                .onFocus(event -> {})
                .onBlur(event -> {})
                .onClick(() -> {})
                .onClick(event -> {})
                .onKeyDown(event -> {})
                .onKeyUp(event -> {});
        assertEquals("Button", button.getComponent());
        try (var renderer = SwaButton.class.getResourceAsStream("swa-button.js")) {
            assertNotNull(renderer, "generated React and Tailwind renderer must be on the module classpath");
            String script = new String(renderer.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
            assertTrue(script.contains("register"));
            assertTrue(script.contains("button"));
        }
    }

    @Test
    void nestedStyleUsesTypedTokensAndComposesWithoutDuplicatingTailwind() {
        SwaButton button = new SwaButton();
        SwaButton.SwaButtonStyle preset = SwaButton.SwaButtonStyle.defaultPreset()
                .with(CssProperty.COLOR, new CssToken("--button-foreground", "#fefefe"));
        button.style(preset);
        assertEquals("var(--button-foreground)", button.getStyle().get(CssProperty.COLOR));
        assertEquals("#fefefe", button.style().tokens().values().get("--button-foreground"));
        assertEquals("var(--button-foreground)", button.style().values().get(CssProperty.COLOR));

        CssFile composed = button.style().compose(CssFile.of("caller.css", ".custom { color: red; }"));
        assertTrue(composed.source().contains("[data-slot=\"button\"]"));
        assertTrue(composed.source().contains("--button-foreground: #fefefe"));
        assertTrue(composed.source().contains(".custom { color: red; }"));
        button.style().utility(Tw.P.P_2);
        assertTrue(button.getCssClasses().contains("p-2"));
    }

    @Test
    void generatesButtonTypesInTheirComponentFamilyPackage() throws IOException {
        Path root = Path.of("target/generated-sources/swa-ui");
        Path button = root.resolve("io/joshuasalcedo/swaswa/ui/button/Button.java");
        Path legacy = root.resolve("io/joshuasalcedo/swaswa/ui/button/SwaButton.java");
        assertTrue(Files.isRegularFile(button));
        assertTrue(Files.isRegularFile(legacy));
        assertTrue(Files.readString(button).contains("extends SwaButton"));
        assertTrue(Files.readString(legacy).startsWith("// Generated by swaswa-ui Button build integration"));
        assertTrue(Files.readString(legacy).contains("ICON_XS(\"icon-xs\")"));
        assertTrue(Files.readString(legacy).contains("onClick(Runnable action)"));
        assertTrue(Files.readString(legacy).contains("public static final class SwaButtonStyle"));
    }

    @Test
    void generatorOutputIsDeterministicAndIdempotent() throws Exception {
        JavaSourcePlan plan = new ObjectMapper().readValue(Path.of("target/generated-java-plan.json").toFile(), JavaSourcePlan.class);
        JavaClassModel model = plan.units().stream().filter(unit -> unit.qualifiedName().equals("io.joshuasalcedo.swaswa.ui.button.SwaButton"))
                .findFirst().orElseThrow().source();
        Path outputRoot = Path.of("target/generator-determinism").toAbsolutePath().normalize();
        Path generated = outputRoot.resolve("io/joshuasalcedo/swaswa/ui/button/SwaButton.java");
        Files.deleteIfExists(generated);
        String rendered = new JavaTemplateRenderer().render(model);
        assertTrue(GeneratedSourceWriter.writeIfChanged(generated, rendered));
        var modified = Files.getLastModifiedTime(generated);
        Thread.sleep(20L);
        assertFalse(GeneratedSourceWriter.writeIfChanged(generated, new JavaTemplateRenderer().render(model)));
        assertEquals(modified, Files.getLastModifiedTime(generated));
        assertEquals(Files.readString(Path.of("target/generated-sources/swa-ui/io/joshuasalcedo/swaswa/ui/button/SwaButton.java")), Files.readString(generated));
    }

    @Test
    void generatorRejectsAChangedCanonicalVariantContract() throws Exception {
        Path repo = Path.of("..").toAbsolutePath().normalize();
        Path canonical = repo.resolve("swaswa-ui/src/build/ui/src/components/ui/button.tsx");
        Path fixture = Path.of("target/generator-fixture/button.tsx").toAbsolutePath().normalize();
        Files.createDirectories(fixture.getParent());
        String original = Files.readString(canonical);
        String changed = original.replaceFirst("destructive:", "danger:");
        assertNotEquals(original, changed);
        Files.writeString(fixture, changed);
        Process run = new ProcessBuilder("node",
                repo.resolve("swaswa-ui/src/build/generator/ButtonModelBuilder.mjs").toString(),
                repo.resolve("swaswa-ui/src/build/ui/node_modules/typescript/lib/typescript.js").toString(),
                fixture.toString(),
                repo.resolve("swaswa-ui/src/build/generator/swa-button-contract.json").toString(),
                Path.of("target/generator-fixture/model.json").toAbsolutePath().normalize().toString())
                .directory(Path.of(".").toAbsolutePath().normalize().toFile())
                .redirectErrorStream(true)
                .start();
        String output = new String(run.getInputStream().readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
        assertNotEquals(0, run.waitFor(), output);
        assertTrue(output.contains("variant contract changed"), output);
    }

    @Test
    void generatorDoesNotOverwriteHandwrittenJavaAtItsOutputPath() throws Exception {
        Path outputRoot = Path.of("target/generator-protected").toAbsolutePath().normalize();
        Path handwritten = outputRoot.resolve("io/joshuasalcedo/swaswa/ui/button/SwaButton.java");
        Files.createDirectories(handwritten.getParent());
        Files.writeString(handwritten, "// handwritten source\n");
        Path content = outputRoot.resolve("generated-content.java");
        Files.writeString(content, "// Generated by swaswa-ui Button build integration\nclass SwaButton {}\n");
        Path repo = Path.of("..").toAbsolutePath().normalize();
        Process run = new ProcessBuilder("node", repo.resolve("swaswa-ui/src/build/write-generated-source.mjs").toString(),
                handwritten.toString(), "// Generated by swaswa-ui Button build integration", content.toString())
                .directory(Path.of(".").toAbsolutePath().normalize().toFile()).redirectErrorStream(true).start();
        String output = new String(run.getInputStream().readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
        assertNotEquals(0, run.waitFor(), output);
        assertTrue(output.contains("Refusing to overwrite unmanaged generated source"), output);
        assertEquals("// handwritten source\n", Files.readString(handwritten));
    }

    private Class<?> fieldType(String name) {
        try { return SwaButton.class.getDeclaredField(name).getType(); }
        catch (ReflectiveOperationException exception) { throw new AssertionError(exception); }
    }

    private static final class ExtensibleButton extends SwaButton {
        Object readProp(String name) { return getProp(name, Object.class); }
    }
}
