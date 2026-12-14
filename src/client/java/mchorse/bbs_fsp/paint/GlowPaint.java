package mchorse.bbs_fsp.paint;

import mchorse.bbs_fsp.BbsFspMod;
import mchorse.bbs_mod.BBSModClient;
import mchorse.bbs_mod.graphics.texture.Texture;
import mchorse.bbs_mod.graphics.texture.TextureManager;
import mchorse.bbs_mod.resources.Link;
import mchorse.bbs_mod.ui.dashboard.textures.data.Document;
import mchorse.bbs_mod.ui.dashboard.textures.data.TextureLayer;
import mchorse.bbs_mod.utils.PNGEncoder;
import mchorse.bbs_mod.utils.colors.Color;
import mchorse.bbs_mod.utils.resources.Pixels;
import org.lwjgl.opengl.GL11;

import java.io.File;
import java.util.Collection;
import java.util.function.Function;

/**
 * Glowing paint for model textures.
 *
 * <p>A layer of the texture editor glows when its name starts with {@link #MARKER}. Saving
 * {@code skin.png} writes what those layers show, with whatever covers them taken out, to
 * {@code skin_glow.png} beside it. A model whose texture has such a companion is drawn a second
 * time with it at full brightness, so the glowing paint stays lit in the dark while the rest of
 * the model is lit by the world as before.</p>
 */
public final class GlowPaint
{
    public static final String MARKER = "✦ ";
    public static final String SUFFIX = "_glow.png";
    public static final int FULL_BRIGHT = 0xF000F0;

    /** What materials without glowing paint draw in the glowing pass: nothing. */
    private static final Link NONE = new Link(BbsFspMod.MOD_ID, "glow/none.png");

    private GlowPaint()
    {}

    public static boolean isGlow(TextureLayer layer)
    {
        return layer != null && layer.name != null && layer.name.startsWith(MARKER);
    }

    public static void setGlow(TextureLayer layer, boolean glow)
    {
        if (isGlow(layer) == glow)
        {
            return;
        }

        String name = layer.name == null ? "" : layer.name;

        layer.name = glow ? MARKER + name : name.substring(MARKER.length());
    }

    public static boolean hasGlow(Document document)
    {
        if (document != null)
        {
            for (TextureLayer layer : document.layers)
            {
                if (isGlow(layer))
                {
                    return true;
                }
            }
        }

        return false;
    }

    /** {@code skin.png} -> {@code skin_glow.png}; null for what can't have one. */
    public static Link glowLink(Link link)
    {
        if (link == null || link.path == null || link.source == null || link.source.startsWith("http"))
        {
            return null;
        }

        String path = link.path;

        if (!path.endsWith(".png") || path.endsWith(SUFFIX))
        {
            return null;
        }

        return new Link(link.source, path.substring(0, path.length() - 4) + SUFFIX);
    }

    /** The glowing companion of a texture when there is one on disk, else null. */
    public static Link glowTexture(Link link)
    {
        Link glow = glowLink(link);

        if (glow == null)
        {
            return null;
        }

        TextureManager textures = BBSModClient.getTextures();

        /* A missing file is remembered by the manager, so asking every frame reads nothing */
        return textures.getTexture(glow, GL11.GL_NEAREST, true) != textures.getError() ? glow : null;
    }

    /**
     * A resolver for the glowing pass, or null when none of the model's materials glow. The
     * resolver gives each material its glowing companion, or an empty texture.
     */
    public static Function<String, Link> glowResolver(Collection<String> materials, Function<String, Link> resolver)
    {
        if (resolver == null)
        {
            return null;
        }

        boolean any = glowTexture(resolver.apply("")) != null;

        if (!any && materials != null)
        {
            for (String material : materials)
            {
                if (glowTexture(resolver.apply(material)) != null)
                {
                    any = true;

                    break;
                }
            }
        }

        if (!any)
        {
            return null;
        }

        ensureNone();

        return (material) ->
        {
            Link glow = glowTexture(resolver.apply(material));

            return glow == null ? NONE : glow;
        };
    }

    private static void ensureNone()
    {
        TextureManager textures = BBSModClient.getTextures();

        if (!textures.textures.containsKey(NONE))
        {
            Pixels pixels = Pixels.fromSize(1, 1);

            pixels.setColor(0, new Color(0F, 0F, 0F, 0F));
            pixels.rewindBuffer();
            textures.textures.put(NONE, Texture.textureFromPixels(pixels, GL11.GL_NEAREST));
            pixels.delete();
        }
    }

    /**
     * What the glowing layers show in the finished picture: each one drawn over what glows below
     * it, and every plain layer above taking away as much of the glow as it covers.
     */
    public static Pixels flattenGlow(Document document)
    {
        int w = document.width;
        int h = document.height;
        float[] rgba = new float[w * h * 4];

        for (TextureLayer layer : document.layers)
        {
            if (!layer.visible || layer.pixels == null || layer.opacity <= 0F)
            {
                continue;
            }

            boolean glow = isGlow(layer);
            Pixels pixels = layer.pixels;

            for (int y = 0; y < pixels.height; y++)
            {
                int ty = y + layer.offsetY;

                if (ty < 0 || ty >= h)
                {
                    continue;
                }

                for (int x = 0; x < pixels.width; x++)
                {
                    int tx = x + layer.offsetX;

                    if (tx < 0 || tx >= w)
                    {
                        continue;
                    }

                    Color color = pixels.getColor(x, y);
                    float a = color.a * layer.opacity;

                    if (a <= 0F)
                    {
                        continue;
                    }

                    int i = (ty * w + tx) * 4;
                    float below = rgba[i + 3];

                    if (glow)
                    {
                        float out = a + below * (1F - a);

                        for (int c = 0; c < 3; c++)
                        {
                            float src = c == 0 ? color.r : c == 1 ? color.g : color.b;

                            rgba[i + c] = (src * a + rgba[i + c] * below * (1F - a)) / out;
                        }

                        rgba[i + 3] = out;
                    }
                    else
                    {
                        rgba[i + 3] = below * (1F - a);
                    }
                }
            }
        }

        Pixels output = Pixels.fromSize(w, h);
        Color color = new Color();

        for (int i = 0, n = w * h; i < n; i++)
        {
            float a = rgba[i * 4 + 3];

            color.set(a > 0F ? rgba[i * 4] : 0F, a > 0F ? rgba[i * 4 + 1] : 0F, a > 0F ? rgba[i * 4 + 2] : 0F, a);
            output.setColor(i, color);
        }

        output.rewindBuffer();

        return output;
    }

    /**
     * After {@code link} was saved from {@code document}: write its glowing companion, or remove
     * the one a former save left behind when nothing glows anymore.
     */
    public static void save(Link link, File file, Document document)
    {
        Link glowLink = glowLink(link);

        if (glowLink == null || file == null || document == null)
        {
            return;
        }

        File glowFile = new File(file.getParentFile(), file.getName().substring(0, file.getName().length() - 4) + SUFFIX);

        if (hasGlow(document))
        {
            Pixels pixels = flattenGlow(document);

            try
            {
                PNGEncoder.writeToFile(pixels, glowFile);
            }
            catch (Exception e)
            {
                BbsFspMod.LOGGER.warn("Couldn't write glowing paint to " + glowFile, e);
            }
            finally
            {
                pixels.delete();
            }
        }
        else if (glowFile.isFile() && !glowFile.delete())
        {
            BbsFspMod.LOGGER.warn("Couldn't remove " + glowFile);
        }

        BBSModClient.getTextures().delete(glowLink);
    }
}
