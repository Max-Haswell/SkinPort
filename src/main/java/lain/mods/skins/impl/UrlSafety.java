package lain.mods.skins.impl;

import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.util.regex.Pattern;

/**
 * Helpers that keep player-supplied names from changing file paths or URLs.
 */
public final class UrlSafety
{

    private static final Pattern PLAYER_NAME = Pattern.compile("[A-Za-z0-9_]{1,16}");

    /**
     * @return true if the name has the form of a Minecraft username (letters, digits and underscore, up to 16 characters).
     */
    public static boolean isPlayerName(String name)
    {
        return name != null && PLAYER_NAME.matcher(name).matches();
    }

    /**
     * Percent-encodes a value for use as a URL path segment. A null value becomes an empty string.
     */
    public static String encode(String value)
    {
        if (value == null)
            return "";
        try
        {
            return URLEncoder.encode(value, "UTF-8").replace("+", "%20");
        }
        catch (UnsupportedEncodingException e)
        {
            throw new IllegalStateException(e);
        }
    }

    private UrlSafety()
    {
    }

}
