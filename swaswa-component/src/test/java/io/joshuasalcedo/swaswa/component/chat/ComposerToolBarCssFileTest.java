package io.joshuasalcedo.swaswa.component.chat;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class ComposerToolBarCssFileTest {
    @Test void packagesExistingStylesAndAllowsTypedCustomization() {
        var base = ComposerToolBarCssFile.base();
        assertTrue(base.source().contains(".nt-ctool"));
        var customized = new ComposerToolBarCssFile.Style(32, 30, 4).cssFile();
        assertTrue(customized.source().contains("width: 32px"));
        assertTrue(customized.source().contains(".nt-ctool"));
    }
}
