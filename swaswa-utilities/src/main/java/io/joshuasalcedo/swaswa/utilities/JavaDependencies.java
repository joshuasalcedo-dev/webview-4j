package io.joshuasalcedo.swaswa.utilities;

import com.sun.source.tree.CompilationUnitTree;
import com.sun.source.tree.ImportTree;
import com.sun.source.tree.ModuleTree;
import com.sun.source.tree.Tree;
import com.sun.source.util.JavacTask;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.tools.DiagnosticCollector;
import javax.tools.JavaFileObject;
import javax.tools.ToolProvider;

/** Reads Java syntax trees with javac and derives module edges from imports and JPMS requires clauses. */
final class JavaDependencies {
    private JavaDependencies() {}

    static DependencyReport analyze(Path root) throws IOException {
        var compiler = ToolProvider.getSystemJavaCompiler();
        if (compiler == null) throw new IOException("a JDK is required for Java source analysis");
        List<Path> moduleRoots = moduleRoots(root);
        List<Path> sources = new ArrayList<>();
        Map<Path, String> sourceModules = new HashMap<>();
        for (Path module : moduleRoots) {
            try (var paths = Files.walk(module.resolve("src/main/java"))) {
                for (Path source : paths.filter(p -> p.toString().endsWith(".java")).toList()) {
                    sources.add(source);
                    sourceModules.put(source.toAbsolutePath().normalize(), module.getFileName().toString());
                }
            }
        }
        if (sources.isEmpty()) return new DependencyReport(List.of(), List.of(), List.of(), List.of("No Java sources found"));

        DiagnosticCollector<JavaFileObject> diagnostics = new DiagnosticCollector<>();
        var manager = compiler.getStandardFileManager(diagnostics, null, null);
        Iterable<? extends JavaFileObject> files = manager.getJavaFileObjectsFromPaths(sources);
        JavacTask task = (JavacTask) compiler.getTask(null, manager, diagnostics, List.of("-proc:none"), null, files);
        List<CompilationUnitTree> units = new ArrayList<>();
        task.parse().forEach(units::add);
        manager.close();

        Map<String, Set<String>> packageModules = packages(units, sourceModules);
        List<String> splitPackages = packageModules.entrySet().stream().filter(e -> e.getValue().size() > 1)
                .map(e -> e.getKey() + " is declared in " + String.join(", ", e.getValue().stream().sorted().toList())).toList();
        Map<String, Set<String>> edges = new LinkedHashMap<>();
        Map<String, Set<String>> edgeImports = new LinkedHashMap<>();
        Set<String> javaModules = new LinkedHashSet<>();
        for (CompilationUnitTree unit : units) {
            String from = sourceModules.get(Path.of(unit.getSourceFile().toUri()).toAbsolutePath().normalize());
            if (from == null) continue;
            javaModules.add(from);
            String localPackage = unit.getPackageName() == null ? "" : unit.getPackageName().toString();
            for (ImportTree imported : unit.getImports()) {
                String name = imported.getQualifiedIdentifier().toString();
                if (name.endsWith(".*")) name = name.substring(0, name.length() - 2);
                String targetPackage = ownerPackage(name, packageModules);
                if (targetPackage == null) continue;
                for (String to : packageModules.get(targetPackage)) addEdge(from, to, imported.getQualifiedIdentifier().toString(), edges, edgeImports);
            }
            ModuleTree module = unit.getModule();
            if (module != null) for (var directive : module.getDirectives()) {
                if (directive.getKind() == Tree.Kind.REQUIRES) {
                    String target = ((com.sun.source.tree.RequiresTree) directive).getModuleName().toString();
                    for (String to : moduleRoots.stream().filter(p -> moduleName(p).equals(target)).map(p -> p.getFileName().toString()).toList())
                        addEdge(from, to, "requires " + target, edges, edgeImports);
                }
            }
        }
        List<DependencyReport.ModuleDependency> dependencies = edges.entrySet().stream().sorted(Map.Entry.comparingByKey())
                .map(e -> new DependencyReport.ModuleDependency(e.getKey().split("->", 2)[0], e.getKey().split("->", 2)[1],
                        edgeImports.get(e.getKey()).stream().sorted().toList())).toList();
        List<String> cycles = cycles(javaModules, edges);
        List<String> parseErrors = diagnostics.getDiagnostics().stream().filter(d -> d.getKind() == javax.tools.Diagnostic.Kind.ERROR)
                .map(d -> d.getSource() + ":" + d.getLineNumber() + ": " + d.getMessage(null)).toList();
        return new DependencyReport(dependencies, cycles, splitPackages, parseErrors);
    }

    private static List<Path> moduleRoots(Path root) throws IOException {
        try {
            var factory = javax.xml.parsers.DocumentBuilderFactory.newInstance();
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            factory.setExpandEntityReferences(false);
            var pom = factory.newDocumentBuilder().parse(root.resolve("pom.xml").toFile());
            var moduleNodes = pom.getElementsByTagName("module");
            List<Path> modules = new ArrayList<>();
            for (int i = 0; i < moduleNodes.getLength(); i++) {
                Path module = root.resolve(moduleNodes.item(i).getTextContent().strip());
                if (Files.isDirectory(module.resolve("src/main/java"))) modules.add(module);
            }
            return List.copyOf(modules);
        } catch (javax.xml.parsers.ParserConfigurationException | org.xml.sax.SAXException e) {
            throw new IOException("cannot read reactor modules from pom.xml", e);
        }
    }

    private static Map<String, Set<String>> packages(List<CompilationUnitTree> units, Map<Path, String> sourceModules) {
        Map<String, Set<String>> result = new HashMap<>();
        for (CompilationUnitTree unit : units) {
            if (unit.getPackageName() == null) continue;
            String module = sourceModules.get(Path.of(unit.getSourceFile().toUri()).toAbsolutePath().normalize());
            if (module != null) result.computeIfAbsent(unit.getPackageName().toString(), ignored -> new HashSet<>()).add(module);
        }
        return result;
    }

    private static String ownerPackage(String name, Map<String, Set<String>> packages) {
        return packages.keySet().stream().filter(p -> name.equals(p) || name.startsWith(p + "."))
                .max(Comparator.comparingInt(String::length)).orElse(null);
    }

    private static String moduleName(Path module) {
        Path descriptor = module.resolve("src/main/java/module-info.java");
        if (!Files.isRegularFile(descriptor)) return "";
        try {
            String text = Files.readString(descriptor);
            var matcher = java.util.regex.Pattern.compile("\\bmodule\\s+([\\w.]+)").matcher(text);
            return matcher.find() ? matcher.group(1) : "";
        } catch (IOException ignored) { return ""; }
    }

    private static void addEdge(String from, String to, String imported, Map<String, Set<String>> edges,
                                Map<String, Set<String>> edgeImports) {
        if (from.equals(to)) return;
        String edge = from + "->" + to;
        edges.computeIfAbsent(edge, ignored -> new LinkedHashSet<>()).add(to);
        edgeImports.computeIfAbsent(edge, ignored -> new LinkedHashSet<>()).add(imported);
    }

    private static List<String> cycles(Set<String> modules, Map<String, Set<String>> edges) {
        Map<String, Set<String>> graph = new HashMap<>();
        modules.forEach(m -> graph.put(m, new HashSet<>()));
        for (String edge : edges.keySet()) {
            String[] pair = edge.split("->", 2);
            graph.computeIfAbsent(pair[0], ignored -> new HashSet<>()).add(pair[1]);
        }
        Set<String> complete = new HashSet<>();
        Set<String> active = new LinkedHashSet<>();
        Set<String> found = new LinkedHashSet<>();
        for (String module : modules) visit(module, graph, complete, active, found);
        return List.copyOf(found);
    }

    private static void visit(String module, Map<String, Set<String>> graph, Set<String> complete,
                              Set<String> active, Set<String> found) {
        if (complete.contains(module)) return;
        if (!active.add(module)) {
            found.add(String.join(" -> ", active) + " -> " + module);
            return;
        }
        for (String next : graph.getOrDefault(module, Set.of())) visit(next, graph, complete, active, found);
        active.remove(module);
        complete.add(module);
    }
}
