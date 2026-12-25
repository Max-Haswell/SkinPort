package lain.mods.skins.impl;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.ByteBuffer;
import javax.imageio.ImageIO;
import org.junit.Test;

public class SkinDataTest
{

    private static byte[] png(int width, int height, Color fill) throws Exception
    {
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        if (fill != null)
        {
            java.awt.Graphics g = image.getGraphics();
            g.setColor(fill);
            g.fillRect(0, 0, width, height);
            g.dispose();
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(image, "png", out);
        return out.toByteArray();
    }

    @Test
    public void legacyAspectRatioIsDefault() throws Exception
    {
        assertEquals("default", SkinData.judgeSkinType(png(64, 32, Color.WHITE)));
    }

    @Test
    public void opaqueSquareSkinIsDefault() throws Exception
    {
        assertEquals("default", SkinData.judgeSkinType(png(64, 64, Color.WHITE)));
    }

    @Test
    public void transparentSquareSkinIsSlim() throws Exception
    {
        assertEquals("slim", SkinData.judgeSkinType(png(64, 64, null)));
    }

    @Test
    public void garbageIsUnknown()
    {
        assertEquals("unknown", SkinData.judgeSkinType(new byte[] { 1, 2, 3 }));
    }

    @Test
    public void validateAcceptsPngAndRejectsGarbage() throws Exception
    {
        assertTrue(SkinData.validateData(png(64, 64, Color.WHITE)));
        assertFalse(SkinData.validateData(new byte[] { 1, 2, 3 }));
    }

    @Test
    public void wrappedBufferReadsToEndAndZeroLengthReadReturnsZero() throws Exception
    {
        InputStream in = SkinData.wrapByteBufferAsInputStream(SkinData.toBuffer(new byte[] { 1, 2, 3 }));
        byte[] b = new byte[10];
        assertEquals(0, in.read(b, 0, 0));
        assertEquals(3, in.read(b, 0, 10));
        assertEquals(-1, in.read(b, 0, 10));
    }

    @Test
    public void wrappedBufferDoesNotMoveOriginalPosition()
    {
        ByteBuffer original = SkinData.toBuffer(new byte[] { 9, 8 });
        try (InputStream in = SkinData.wrapByteBufferAsInputStream(original))
        {
            in.read();
        }
        catch (Exception e)
        {
            throw new AssertionError(e);
        }
        assertEquals(0, original.position());
    }

}
