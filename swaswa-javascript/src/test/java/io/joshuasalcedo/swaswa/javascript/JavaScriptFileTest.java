package io.joshuasalcedo.swaswa.javascript;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class JavaScriptFileTest {
    @TempDir Path temp;
    @Test void readsSupportedSource() throws Exception {
        Path js = Files.writeString(temp.resolve("main.mjs"), "export const answer = 42;");
        assertEquals("export const answer = 42;", JavaScriptFile.from(js).source());
    }
    @Test void rejectsUnsupportedExtension() {
        assertThrows(UnsupportedJavaScriptFileException.class, () -> JavaScriptFile.from(temp.resolve("main.jsx")));
    }
    @Test void reportsMissingSource() {
        assertThrows(JavaScriptFileException.class, () -> JavaScriptFile.from(temp.resolve("missing.js")));
    }
    @Test void distinguishesTypeScriptFromBrowserExecutableScripts() throws Exception {
        Path ts = Files.writeString(temp.resolve("main.ts"), "const n: number = 1;");
        assertFalse(JavaScriptFile.from(ts).browserExecutable());
        assertThrows(IllegalArgumentException.class, () -> JavaScriptGenerator.generate(ts, temp.resolve("gen"), temp.resolve("resources"), "example.generated"));
    }
    @Test void generatorWritesStableHandleAndPackagedResource() throws Exception {
        Path js = Files.writeString(temp.resolve("chat-tool.js"), "window.chatTool = true;");
        Path source = JavaScriptGenerator.generate(js, temp.resolve("gen"), temp.resolve("resources"), "example.generated");
        byte[] before = Files.readAllBytes(source);
        JavaScriptGenerator.generate(js, temp.resolve("gen"), temp.resolve("resources"), "example.generated");
        assertArrayEquals(before, Files.readAllBytes(source));
        assertTrue(Files.exists(temp.resolve("resources/example/generated/scripts/chat-tool.js")));
        assertTrue(Files.readString(source).contains("JavaScriptFile.resource"));
    }
    @Test void runtimeAdapterUsesExistingEvalExecutorAndRejectsTypeScript() throws Exception {
        Path js = Files.writeString(temp.resolve("run.js"), "window.ok = true;");
        var result = JavaScriptRuntime.execute(source -> java.util.concurrent.CompletableFuture.completedFuture(source), JavaScriptFile.from(js));
        assertEquals("window.ok = true;", result.join());
        Path ts = Files.writeString(temp.resolve("run.ts"), "const ok: boolean = true;");
        assertThrows(IllegalArgumentException.class, () -> JavaScriptRuntime.execute(source -> java.util.concurrent.CompletableFuture.completedFuture(source), JavaScriptFile.from(ts)));
    }
    @Test void mavenGeneratedHandleLoadsItsPackagedResource() {
        assertEquals("window.swaswaUtility = true;\n", UtilityScript.asset().source());
    }

    @Test void mavenTranspilesTypescriptBeforeGeneratingItsHandle() {
        assertTrue(UtilityTsScript.asset().source().contains("window.swaswaTypedUtility = true;"));
        assertTrue(UtilityTsScript.asset().browserExecutable());
    }
}
