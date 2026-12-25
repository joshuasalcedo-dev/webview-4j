package io.joshuasalcedo.swaswa.javascript;

import java.util.Objects;
import org.graalvm.polyglot.Context;
import org.graalvm.polyglot.HostAccess;
import org.graalvm.polyglot.Source;
import org.graalvm.polyglot.Value;
import org.graalvm.polyglot.io.IOAccess;

/**
 * Embedded JVM JavaScript runtime backed by GraalJS. This evaluates JavaScript inside Java; it does not inject code
 * into a WebView. Host access and filesystem/network access are disabled by default.
 */
public final class GraalJavaScriptRuntime implements AutoCloseable {
    private final Context context;
    private boolean closed;

    private GraalJavaScriptRuntime(Context context) {
        this.context = context;
    }

    /** Creates an isolated JavaScript context with no Java host access or external I/O. */
    public static GraalJavaScriptRuntime create() {
        Context context = Context.newBuilder("js")
                .allowHostAccess(HostAccess.NONE)
                .allowHostClassLookup(className -> false)
                .allowIO(IOAccess.NONE)
                .allowNativeAccess(false)
                .build();
        return new GraalJavaScriptRuntime(context);
    }

    /** Evaluates a browser-executable JavaScript asset and returns its GraalJS value. */
    public Value evaluate(JavaScriptFile script) {
        Objects.requireNonNull(script, "script");
        if (!script.browserExecutable()) {
            throw new IllegalArgumentException("TypeScript must be transpiled before GraalJS execution: " + script.fileName());
        }
        return evaluate(script.fileName(), script.source());
    }

    /** Evaluates JavaScript source under the supplied diagnostic source name. */
    public Value evaluate(String sourceName, String source) {
        ensureOpen();
        Objects.requireNonNull(sourceName, "sourceName");
        Objects.requireNonNull(source, "source");
        return context.eval(Source.newBuilder("js", source, sourceName).buildLiteral());
    }

    private void ensureOpen() {
        if (closed) throw new IllegalStateException("GraalJS runtime is closed");
    }

    @Override
    public void close() {
        if (closed) return;
        closed = true;
        context.close();
    }
}
