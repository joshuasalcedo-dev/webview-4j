package io.joshuasalcedo.swaswa.generator;

import io.joshuasalcedo.swaswa.generator.model.JavaSourcePlan;
import io.joshuasalcedo.swaswa.generator.model.JavaSourceUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Orders source units prerequisite-first, with stable name ordering for independent units. */
public final class JavaSourcePlanner {
    public List<JavaSourceUnit> order(JavaSourcePlan plan) {
        Map<String, JavaSourceUnit> units = new HashMap<>();
        for (JavaSourceUnit unit : plan.units()) {
            JavaSourceUnit duplicate = units.putIfAbsent(unit.qualifiedName(), unit);
            if (duplicate != null) throw new IllegalArgumentException("Duplicate generated type: " + unit.qualifiedName());
        }
        for (JavaSourceUnit unit : plan.units()) {
            for (String dependency : unit.dependencies()) {
                if (!units.containsKey(dependency) && !plan.externalDependencies().contains(dependency)) {
                    throw new IllegalArgumentException("Missing prerequisite " + dependency + " required by " + unit.qualifiedName());
                }
            }
        }

        List<JavaSourceUnit> ordered = new ArrayList<>();
        Map<String, Integer> state = new HashMap<>();
        List<String> path = new ArrayList<>();
        plan.units().stream().map(JavaSourceUnit::qualifiedName).sorted()
                .forEach(name -> visit(name, units, state, path, ordered));
        return List.copyOf(ordered);
    }

    private void visit(String name, Map<String, JavaSourceUnit> units, Map<String, Integer> state,
                       List<String> path, List<JavaSourceUnit> ordered) {
        int current = state.getOrDefault(name, 0);
        if (current == 2) return;
        if (current == 1) {
            int start = path.indexOf(name);
            List<String> cycle = new ArrayList<>(path.subList(start, path.size()));
            cycle.add(name);
            throw new IllegalArgumentException("Java source dependency cycle: " + String.join(" -> ", cycle));
        }
        state.put(name, 1);
        path.add(name);
        units.get(name).dependencies().stream().filter(units::containsKey).sorted()
                .forEach(dependency -> visit(dependency, units, state, path, ordered));
        path.removeLast();
        state.put(name, 2);
        ordered.add(units.get(name));
    }
}
