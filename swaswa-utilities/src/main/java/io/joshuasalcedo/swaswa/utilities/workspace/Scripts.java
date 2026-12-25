package io.joshuasalcedo.swaswa.utilities.workspace;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Reads and dispatches the repository's justfile recipes instead of keeping a second script registry. */
final class Scripts {
    private static final Pattern RECIPE = Pattern.compile("^([a-z][a-z0-9_-]*)(?:\\s+[^:]+)?\\s*:");

    private Scripts() {}

    static int list(Path root) {
        Path justfile = root.resolve("justfile");
        if (!Files.isRegularFile(justfile)) return fail("no justfile at " + justfile);
        try {
            String description = "";
            for (String line : Files.readAllLines(justfile)) {
                if (line.startsWith("# ")) {
                    description = line.substring(2).strip();
                    continue;
                }
                Matcher recipe = RECIPE.matcher(line);
                if (recipe.find()) {
                    String name = recipe.group(1);
                    if (!name.equals("set") && !name.equals("default")) System.out.printf("%-22s %s%n", name, description);
                    description = "";
                } else if (!line.isBlank()) {
                    description = "";
                }
            }
            return 0;
        } catch (IOException e) {
            return fail("cannot read justfile: " + e.getMessage());
        }
    }

    static int run(Path root, List<String> args) {
        if (args.isEmpty()) return fail("usage: workspace run <recipe> [args...]");
        List<String> command = new ArrayList<>(List.of(isWindows() ? "just.exe" : "just", "--justfile",
                root.resolve("justfile").toString(), args.getFirst()));
        command.addAll(args.subList(1, args.size()));
        try {
            return new ProcessBuilder(command).directory(root.toFile()).inheritIO().start().waitFor();
        } catch (IOException e) {
            return fail("could not start just: " + e.getMessage());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return 130;
        }
    }

    private static boolean isWindows() {
        return System.getProperty("os.name", "").toLowerCase().startsWith("windows");
    }

    private static int fail(String message) {
        System.err.println("swaswa workspace: " + message);
        return 2;
    }
}
