package io.joshuasalcedo.swaswa.component.base;

import io.joshuasalcedo.swaswa.html.PageScript;

/** The Swa component wrappers' React registration bundle and styles. */
public final class SwaComponents {
    private SwaComponents() {}

    private static volatile PageScript bundle;

    /** Adds the components and their CSS to a page, at most once per mounted document. */
    public static PageScript bundle() {
        PageScript value = bundle;
        if (value == null) bundle = value = PageScript.resource("react:swa-components", SwaComponents.class, "components.js");
        return value;
    }
}
