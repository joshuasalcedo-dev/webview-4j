/** Core application lifecycle and orchestration; UI and design systems are optional modules. */
module io.joshuasalcedo.swaswa.core {
    requires transitive io.joshuasalcedo.swaswa.ffi;
    exports io.joshuasalcedo.swaswa.app;
}
