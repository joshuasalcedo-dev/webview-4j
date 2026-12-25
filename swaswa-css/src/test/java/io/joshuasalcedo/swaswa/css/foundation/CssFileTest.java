package io.joshuasalcedo.swaswa.css.foundation;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class CssFileTest {
    @TempDir Path temp;

    @Test void readsCssFile() throws Exception {
        Path file = Files.writeString(temp.resolve("app.css"), ".x { color: red }\n");
        assertEquals(".x { color: red }\n", CssFile.from(file).source());
    }

    @Test void rejectsUnsupportedExtension() {
        assertThrows(UnsupportedCssFileException.class, () -> CssFile.from(temp.resolve("app.txt")));
    }

    @Test void reportsMissingCssFile() {
        assertThrows(CssFileException.class, () -> CssFile.from(temp.resolve("missing.css")));
    }

    @Test void composesAndIncludesGlobalTailwindEntry() {
        CssFile css = CssFile.compose("app.css", new GlobalCssFile(":root { --brand: red; }"), CssFile.of("button.css", ".button { color: var(--brand); }"));
        assertTrue(css.source().contains("@import 'tailwindcss'"));
        assertTrue(css.source().contains("--brand: red"));
        assertTrue(css.source().contains(".button"));
    }

    @Test void typedTokensFeedTheGlobalStylesheet() {
        CssTokens tokens = CssTokens.empty().with("--color-brand", "#345678").with("--radius-card", "0.75rem");
        String source = new GlobalCssFile(tokens).source();
        assertTrue(source.contains("--color-brand: #345678;"));
        assertTrue(source.contains("--radius-card: 0.75rem;"));
        assertThrows(IllegalArgumentException.class, () -> new CssToken("color", "red"));
    }

    @Test void runtimeInstallUsesExistingEvalAndUpdatesNamedStyle() {
        var scripts = new java.util.ArrayList<String>();
        CssRuntime.install(script -> { scripts.add(script); return java.util.concurrent.CompletableFuture.completedFuture(null); }, CssFile.of("theme.css", "body { color: red; }")).join();
        CssRuntime.install(script -> { scripts.add(script); return java.util.concurrent.CompletableFuture.completedFuture(null); }, CssFile.of("theme.css", "body { color: blue; }")).join();
        assertEquals(2, scripts.size());
        assertTrue(scripts.get(0).contains("swaswa-css-"));
        assertTrue(scripts.get(0).contains("body { color: red; }"));
        assertTrue(scripts.get(1).contains("body { color: blue; }"));
        assertTrue(scripts.get(0).contains("document.createElement('style')"));
    }
}
