package lain.mods.skins.impl;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import java.awt.image.BufferedImage;
import org.junit.Test;

public class LegacyConversionTest
{

    @Test
    public void legacyImageIsConvertedToSquare()
    {
        BufferedImage out = new LegacyConversion().convert(new BufferedImage(64, 32, BufferedImage.TYPE_INT_ARGB));
        assertEquals(64, out.getWidth());
        assertEquals(64, out.getHeight());
    }

    @Test
    public void nullImageGivesNull()
    {
        assertNull(new LegacyConversion().convert(null));
    }

}
