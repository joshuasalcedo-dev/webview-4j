module io.joshuasalcedo.swaswa.generator {
    requires freemarker;
    requires com.github.javaparser.core;
    requires com.fasterxml.jackson.databind;
    requires java.compiler;
    exports io.joshuasalcedo.swaswa.generator;
    exports io.joshuasalcedo.swaswa.generator.model;
}
