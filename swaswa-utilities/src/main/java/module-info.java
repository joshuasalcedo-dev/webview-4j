module io.joshuasalcedo.swaswa.utilities {
    requires java.net.http;
    requires java.compiler;
    requires jdk.compiler;
    requires java.xml;
    exports io.joshuasalcedo.swaswa.utilities;
    exports io.joshuasalcedo.swaswa.utilities.generator;
    exports io.joshuasalcedo.swaswa.utilities.typescript;
}
