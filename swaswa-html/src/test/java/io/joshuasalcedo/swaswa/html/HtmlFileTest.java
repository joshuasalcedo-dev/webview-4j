package io.joshuasalcedo.swaswa.html.foundation;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class HtmlFileTest {
    @TempDir Path temp;
    @Test void discoversTypedRelativeAssetsAndPreservesCustomMarkup() throws Exception {
        Files.writeString(temp.resolve("site.css"), "body { color: red }");
        Files.writeString(temp.resolve("app.js"), "window.ready = true;");
        Path html = Files.writeString(temp.resolve("index.html"), "<x-widget data-id='a'></x-widget><link rel='stylesheet' href='./site.css'><script src='app.js'></script>");
        HtmlFile parsed = HtmlFile.from(html);
        assertEquals("<x-widget data-id='a'></x-widget><link rel='stylesheet' href='./site.css'><script src='app.js'></script>", parsed.markup());
        assertEquals("site.css", parsed.stylesheets().getFirst().name());
        assertEquals("app.js", parsed.scripts().getFirst().fileName());
    }
    @Test void rejectsMissingLinkedAssets() throws Exception {
        Path html = Files.writeString(temp.resolve("index.html"), "<link rel='stylesheet' href='missing.css'>");
        assertThrows(IllegalArgumentException.class, () -> HtmlFile.from(html));
    }
    @Test void rejectsUnsupportedUrlSchemes() throws Exception {
        Path html = Files.writeString(temp.resolve("index.html"), "<script src='https://example.test/app.js'></script>");
        assertThrows(HtmlFileException.class, () -> HtmlFile.from(html));
    }
    @Test void exposesInlineStyleAndScriptAsTypedAssets() throws Exception {
        Path html = Files.writeString(temp.resolve("inline.html"), "<style>.x{color:red}</style><script>window.ready=true</script>");
        HtmlFile parsed = HtmlFile.from(html);
        assertTrue(parsed.stylesheets().getFirst().source().contains(".x{color:red}"));
        assertTrue(parsed.scripts().getFirst().source().contains("window.ready=true"));
    }
    @Test void deduplicatesEquivalentReferencesAndPreservesCustomElements() throws Exception {
        Files.writeString(temp.resolve("a.css"), ".x{}\n");
        Path html = Files.writeString(temp.resolve("dupe.html"), "<x-thing foo='bar'></x-thing><link rel='stylesheet' href='a.css'><link rel='stylesheet' href='./a.css'>");
        HtmlFile parsed = HtmlFile.from(html);
        assertEquals(1, parsed.stylesheets().size());
        assertTrue(parsed.markup().contains("<x-thing foo='bar'>"));
    }
    @Test void resolvesClasspathHtmlAndSiblingAssets() {
        HtmlFile parsed = HtmlFile.resource(HtmlFileTest.class, "/pages/index.html");
        assertTrue(parsed.markup().contains("<x-card data-kind=\"custom\">"));
        assertTrue(parsed.stylesheets().getFirst().source().contains(".classpath-card"));
        assertTrue(parsed.scripts().getFirst().source().contains("classpathReady"));
    }

    @Test void runtimeRenderEmbedsStylesAndScriptsForExistingLoadHtmlBridge() {
        HtmlFile html = HtmlFile.resource(HtmlFileTest.class, "/pages/index.html");
        String rendered = HtmlRuntime.render(html);
        assertTrue(rendered.contains("<style data-swaswa-css="));
        assertTrue(rendered.contains(".classpath-card"));
        assertTrue(rendered.contains("<script data-swaswa-script="));
        assertTrue(rendered.contains("classpathReady"));
    }

    @Test void runtimeLoaderPassesTheSelfContainedDocumentToTheFfiAdapter() {
        HtmlFile html = HtmlFile.resource(HtmlFileTest.class, "/pages/index.html");
        var loaded = new java.util.concurrent.atomic.AtomicReference<String>();
        HtmlRuntime.load(document -> { loaded.set(document); return java.util.concurrent.CompletableFuture.completedFuture(null); }, html).join();
        assertNotNull(loaded.get());
        assertTrue(loaded.get().contains(".classpath-card"));
        assertTrue(loaded.get().contains("classpathReady"));
    }
    @Test void reportsMissingClasspathResourceAndAsset() throws Exception {
        assertThrows(HtmlFileException.class, () -> HtmlFile.resource(HtmlFileTest.class, "/pages/missing.html"));
        Path bad = temp.resolve("missing-asset.html");
        Files.writeString(bad, "<script src='missing.js'></script>");
        assertThrows(IllegalArgumentException.class, () -> HtmlFile.from(bad));
    }
}
