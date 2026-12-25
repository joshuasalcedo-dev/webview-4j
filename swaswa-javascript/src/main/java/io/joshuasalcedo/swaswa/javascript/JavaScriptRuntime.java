package io.joshuasalcedo.swaswa.javascript;

import io.joshuasalcedo.swaswa.ffi.View;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

/** Adapter from typed script assets to the existing public FFI WebView eval API. */
public final class JavaScriptRuntime {
    private JavaScriptRuntime() {}

    @FunctionalInterface public interface Executor { CompletableFuture<Object> execute(String source); }

    public static CompletableFuture<Object> inject(View view, JavaScriptFile script) {
        Objects.requireNonNull(view);
        return execute(view::eval, script);
    }

    /** Narrow executor seam allows adapter behavior to be tested without starting a native WebView. */
    public static CompletableFuture<Object> execute(Executor executor, JavaScriptFile script) {
        Objects.requireNonNull(executor); Objects.requireNonNull(script);
        if (!script.browserExecutable()) throw new IllegalArgumentException("TypeScript must be transpiled before injection: " + script.fileName());
        return executor.execute(script.source());
    }
}
