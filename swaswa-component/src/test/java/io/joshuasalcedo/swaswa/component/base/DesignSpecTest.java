package io.joshuasalcedo.swaswa.component.design;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class DesignSpecTest {
    @Test
    void styleAndColorModeChangeIndependently() {
        DesignSpec initial = new DesignSpec(DesignStyle.NATIVE, ColorMode.DARK);
        assertEquals(new DesignSpec(DesignStyle.MICROSOFT, ColorMode.DARK), initial.withStyle(DesignStyle.MICROSOFT));
        assertEquals(new DesignSpec(DesignStyle.NATIVE, ColorMode.LIGHT), initial.withColorMode(ColorMode.LIGHT));
    }

    @Test
    void nativeStyleResolvesByPlatformAndHasDocumentedFallback() {
        assertEquals(DesignStyle.MICROSOFT, DesignSpec.resolve(DesignStyle.NATIVE, "Windows 11"));
        assertEquals(DesignStyle.MAC_IOS, DesignSpec.resolve(DesignStyle.NATIVE, "Mac OS X"));
        assertEquals(DesignStyle.WEB_SHADCN, DesignSpec.resolve(DesignStyle.NATIVE, "Linux"));
    }

    @Test
    void presetTokensUseTheSharedCssFoundationContract() {
        var tokens = new DesignSpec(DesignStyle.MICROSOFT, ColorMode.LIGHT).cssTokens();
        assertEquals("#0078d4", tokens.values().get("--primary"));
        assertTrue(tokens.css().contains("--background:"));
    }
}

