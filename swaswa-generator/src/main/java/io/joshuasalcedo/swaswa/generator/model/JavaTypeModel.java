package io.joshuasalcedo.swaswa.generator.model;

import java.util.List;

/** Shared class/enum declaration shape; nested declarations use the same typed member sections. */
public record JavaTypeModel(String kind, String modifiers, String name, String documentation, String extendsType,
                            List<String> implementsTypes, List<JavaEnumConstantModel> enumConstants,
                            List<JavaFieldModel> fields, List<JavaConstructorModel> constructors,
                            List<JavaMethodModel> methods, List<JavaTypeModel> nestedTypes) {
    public JavaTypeModel {
        implementsTypes = List.copyOf(implementsTypes);
        enumConstants = List.copyOf(enumConstants);
        fields = List.copyOf(fields);
        constructors = List.copyOf(constructors);
        methods = List.copyOf(methods);
        nestedTypes = List.copyOf(nestedTypes);
    }
}
