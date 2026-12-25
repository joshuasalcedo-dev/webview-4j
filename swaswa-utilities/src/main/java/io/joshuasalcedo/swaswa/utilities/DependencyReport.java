package io.joshuasalcedo.swaswa.utilities;

import java.util.List;

/** Source-derived module relationships and basic architecture findings. */
public record DependencyReport(List<ModuleDependency> dependencies, List<String> cycles,
                               List<String> splitPackages, List<String> parseErrors) {
    public DependencyReport {
        dependencies = List.copyOf(dependencies);
        cycles = List.copyOf(cycles);
        splitPackages = List.copyOf(splitPackages);
        parseErrors = List.copyOf(parseErrors);
    }

    public boolean clean() { return cycles.isEmpty() && splitPackages.isEmpty() && parseErrors.isEmpty(); }

    public record ModuleDependency(String from, String to, List<String> imports) {
        public ModuleDependency { imports = List.copyOf(imports); }
    }
}
