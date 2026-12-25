package io.joshuasalcedo.swaswa.css.foundation;

import io.joshuasalcedo.swaswa.ffi.View;
import io.joshuasalcedo.swaswa.ffi.Closed;
import io.joshuasalcedo.swaswa.ffi.PageLoad;
import io.joshuasalcedo.swaswa.ffi.Subscription;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.WeakHashMap;
import java.util.concurrent.CompletableFuture;

/** Applies or replaces a named stylesheet through the existing WebView eval API. */
public final class CssRuntime {
    private CssRuntime() {}

    private static final Object REGISTRY_LOCK = new Object();
    private static final Map<View, Map<String, String>> PAGE_STYLES = new WeakHashMap<>();
    private static final Map<View, Subscription> PAGE_LOADS = new WeakHashMap<>();
    private static final Map<View, Subscription> PAGE_CLOSES = new WeakHashMap<>();

    @FunctionalInterface public interface Executor { CompletableFuture<Object> execute(String script); }

    public static CompletableFuture<Void> install(View view, CssFile css) {
        Objects.requireNonNull(view); Objects.requireNonNull(css);
        String script = script(css);
        track(view, "swaswa-css-" + Integer.toUnsignedString(css.name().hashCode(), 36), script);
        return view.eval(script).thenApply(ignored -> null);
    }

    /** Test seam for the bridge adapter; a repeated name updates the existing style element. */
    public static CompletableFuture<Void> install(Executor executor, CssFile css) {
        Objects.requireNonNull(executor); Objects.requireNonNull(css);
        return executor.execute(script(css)).thenApply(ignored -> null);
    }

    private static String script(CssFile css) {
        String id = "swaswa-css-" + Integer.toUnsignedString(css.name().hashCode(), 36);
        return "(() => { const id=" + quote(id) + "; let s=document.getElementById(id);"
                + " if(!s){s=document.createElement('style');s.id=id;(document.head||document.documentElement).appendChild(s);}"
                + " s.textContent=" + quote(css.source()) + "; return id; })()";
    }

    private static void track(View view, String id, String script) {
        synchronized (REGISTRY_LOCK) {
            PAGE_STYLES.computeIfAbsent(view, ignored -> new LinkedHashMap<>()).put(id, script);
            PAGE_LOADS.computeIfAbsent(view, ignored -> view.subscribe(PageLoad.class, load -> {
                if (load.state() == PageLoad.State.FINISHED) replay(view);
            }));
            PAGE_CLOSES.computeIfAbsent(view, ignored -> view.app().subscribe(Closed.class, event -> {
                if (!event.view().equals(view.id())) return;
                synchronized (REGISTRY_LOCK) {
                    PAGE_STYLES.remove(view);
                    Subscription loads = PAGE_LOADS.remove(view);
                    if (loads != null) loads.close();
                    Subscription closes = PAGE_CLOSES.remove(view);
                    if (closes != null) closes.close();
                }
            }));
        }
    }

    private static void replay(View view) {
        Map<String, String> scripts;
        synchronized (REGISTRY_LOCK) {
            Map<String, String> current = PAGE_STYLES.get(view);
            if (current == null) return;
            scripts = new LinkedHashMap<>(current);
        }
        scripts.values().forEach(script -> view.eval(script).exceptionally(failure -> null));
    }

    private static String quote(String text) {
        StringBuilder out = new StringBuilder("\"");
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            switch (c) {
                case '"' -> out.append("\\\"");
                case '\\' -> out.append("\\\\");
                case '\n' -> out.append("\\n");
                case '\r' -> out.append("\\r");
                case '\t' -> out.append("\\t");
                default -> { if (c < 0x20) out.append(String.format("\\u%04x", (int)c)); else out.append(c); }
            }
        }
        return out.append('"').toString();
    }
}
