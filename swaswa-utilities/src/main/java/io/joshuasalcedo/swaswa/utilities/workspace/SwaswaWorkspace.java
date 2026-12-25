package io.joshuasalcedo.swaswa.utilities.workspace;

import io.joshuasalcedo.swaswa.utilities.DependencyReport;
import io.joshuasalcedo.swaswa.utilities.PageStatus;
import io.joshuasalcedo.swaswa.utilities.SwaswaUtilities;
import java.net.URI;
import java.nio.file.Path;
import java.util.List;

/** Private command entry point for this repository's workspace scripts and diagnostics. */
public final class SwaswaWorkspace {
    private SwaswaWorkspace() {}

    public static void main(String[] args) {
        int status = run(Path.of("").toAbsolutePath(), List.of(args));
        if (status != 0) System.exit(status);
    }

    static int run(Path root, List<String> args) {
        if (args.isEmpty() || args.getFirst().equals("help") || args.getFirst().equals("--help")) {
            System.out.println("swaswa workspace: scripts | run <recipe> [args...] | check dependencies | check page <url>");
            return 0;
        }
        return switch (args.getFirst()) {
            case "scripts" -> Scripts.list(root);
            case "run" -> Scripts.run(root, args.subList(1, args.size()));
            case "check" -> check(root, args.subList(1, args.size()));
            default -> fail("unknown command: " + args.getFirst());
        };
    }

    private static int check(Path root, List<String> args) {
        if (args.isEmpty()) return fail("usage: workspace check <dependencies|page URL>");
        if (args.getFirst().equals("page")) return page(args.subList(1, args.size()));
        if (!args.getFirst().equals("dependencies") && !args.getFirst().equals("deps")) return fail("unknown check: " + args.getFirst());
        try {
            DependencyReport report = SwaswaUtilities.analyzeDependencies(root);
            report.dependencies().forEach(d -> System.out.println(d.from() + " -> " + d.to() + " (" + d.imports().size() + " imports)"));
            report.cycles().forEach(c -> System.err.println("cycle: " + c));
            report.splitPackages().forEach(p -> System.err.println("split package: " + p));
            report.parseErrors().forEach(e -> System.err.println("parse: " + e));
            System.out.printf("Java source graph: %d dependencies, %d cycles, %d split packages, %d parse errors%n",
                    report.dependencies().size(), report.cycles().size(), report.splitPackages().size(), report.parseErrors().size());
            return report.clean() ? 0 : 1;
        } catch (Exception e) {
            return fail("dependency analysis failed: " + e.getMessage());
        }
    }

    private static int page(List<String> args) {
        if (args.size() != 1) return fail("usage: workspace check page <url>");
        try {
            PageStatus page = SwaswaUtilities.pageStatus(URI.create(args.getFirst()));
            System.out.printf("HTTP %d | %s | %d ms%n", page.statusCode(), page.contentType(), page.elapsedMillis());
            if (!page.title().isBlank()) System.out.println("Title: " + page.title());
            return page.healthy() ? 0 : 1;
        } catch (Exception e) {
            return fail("page check failed: " + e.getMessage());
        }
    }

    private static int fail(String message) {
        System.err.println("swaswa workspace: " + message);
        return 2;
    }
}
