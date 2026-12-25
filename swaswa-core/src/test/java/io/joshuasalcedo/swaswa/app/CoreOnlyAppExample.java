package io.joshuasalcedo.swaswa.app;

import io.joshuasalcedo.swaswa.html.Html;

/** Compile-only example showing that SwaApplication and the lifecycle API need only swaswa-core. */
final class CoreOnlyAppExample extends SwaApplication {
    @Override
    protected void build() {
        getMain().add(Html.h1("Core-only app"));
    }
}
