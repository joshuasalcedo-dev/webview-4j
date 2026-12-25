package io.joshuasalcedo.swaswa.utilities;

import java.io.IOException;
import java.net.URI;
import java.util.Objects;

/** Dependency-free shared helpers for Swaswa modules and build tools. */
public final class SwaswaUtilities {
    private SwaswaUtilities() {}

    /** Checks an HTTP page and returns its status, content type, title, and elapsed time. */
    public static PageStatus pageStatus(URI page) throws IOException, InterruptedException {
        return PageStatus.check(Objects.requireNonNull(page, "page"));
    }

    /** Parses Java sources with the JDK compiler tree API and derives inter-module import edges. */
    public static DependencyReport analyzeDependencies(java.nio.file.Path workspace) throws IOException {
        return JavaDependencies.analyze(Objects.requireNonNull(workspace, "workspace"));
    }
}
