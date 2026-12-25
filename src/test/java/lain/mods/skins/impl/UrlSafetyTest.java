package lain.mods.skins.impl;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class UrlSafetyTest
{

    @Test
    public void acceptsOnlyPlayerNameShapes()
    {
        assertTrue(UrlSafety.isPlayerName("Steve_1"));
        assertTrue(UrlSafety.isPlayerName("a"));
        assertFalse(UrlSafety.isPlayerName(null));
        assertFalse(UrlSafety.isPlayerName(""));
        assertFalse(UrlSafety.isPlayerName("../secret"));
        assertFalse(UrlSafety.isPlayerName("a/b"));
        assertFalse(UrlSafety.isPlayerName("abcdefghijklmnopq"));
    }

    @Test
    public void encodesPathSegments()
    {
        assertEquals("a%20b%2Fc", UrlSafety.encode("a b/c"));
        assertEquals("", UrlSafety.encode(null));
    }

}
