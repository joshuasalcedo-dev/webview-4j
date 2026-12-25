package io.joshuasalcedo.swaswa.compiler;

import java.util.List;

// Base contract
public interface Translator<S, T> {
    TranslationResult<T> translate(S source);
}

// Bidirectional source-to-source contract
public interface Transcompiler<A, B> extends Translator<A, B> {
    TranslationResult<B> compileForward(A source);   // e.g., Web -> Java
    TranslationResult<A> compileBackward(B target);  // e.g., Java -> Web

    @Override
    default TranslationResult<B> translate(A source) {
        return compileForward(source);
    }
}
