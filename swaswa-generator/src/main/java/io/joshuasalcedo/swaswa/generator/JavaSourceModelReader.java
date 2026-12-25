package io.joshuasalcedo.swaswa.generator;

import com.github.javaparser.StaticJavaParser;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import com.github.javaparser.ast.body.ConstructorDeclaration;
import com.github.javaparser.ast.body.FieldDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.TypeDeclaration;
import io.joshuasalcedo.swaswa.generator.model.JavaSourceOutline;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

/** Reads the structural outline of a Java class; it intentionally does not reconstruct method bodies. */
public final class JavaSourceModelReader {
    public JavaSourceOutline read(Path source) throws IOException {
        CompilationUnit unit = StaticJavaParser.parse(source);
        ClassOrInterfaceDeclaration type = unit.findFirst(ClassOrInterfaceDeclaration.class)
                .orElseThrow(() -> new IllegalArgumentException("Expected a class or interface in " + source));
        List<String> imports = unit.getImports().stream().map(item -> item.getNameAsString() + (item.isAsterisk() ? ".*" : "")).toList();
        List<String> fields = type.getFields().stream().map(FieldDeclaration::toString).map(String::strip).toList();
        List<String> constructors = type.getConstructors().stream().map(ConstructorDeclaration::getDeclarationAsString).toList();
        List<String> methods = type.getMethods().stream().map(MethodDeclaration::getDeclarationAsString).toList();
        List<String> nestedTypes = type.getMembers().stream().filter(TypeDeclaration.class::isInstance)
                .map(TypeDeclaration.class::cast).map(TypeDeclaration::getNameAsString).toList();
        return new JavaSourceOutline(unit.getPackageDeclaration().map(pkg -> pkg.getNameAsString()).orElse(""), imports,
                type.getNameAsString(), type.isPublic(), fields, constructors, methods, nestedTypes);
    }
}
