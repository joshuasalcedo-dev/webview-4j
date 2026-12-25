package io.joshuasalcedo.swaswa.generator.model;

/** Rendered text and caller-facing file metadata; no file is written by the renderer. */
public record RenderedJavaSource(String qualifiedName, String relativePath, String ownershipMarker, String source) {}
