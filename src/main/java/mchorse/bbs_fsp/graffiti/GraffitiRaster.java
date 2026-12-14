package mchorse.bbs_fsp.graffiti;

import mchorse.bbs_fsp.canvas.CanvasLayerData;
import mchorse.bbs_fsp.canvas.CanvasRasterTools;
import mchorse.bbs_fsp.canvas.CanvasRenderBand;

import java.util.ArrayList;
import java.util.List;

/**
 * Pixel work of the graffiti that the canvas tools don't do already: compositing a frame into
 * the plain and the glowing image, blurring them, the halo around glowing paint, the transforms
 * of the editor and the light glowing paint casts.
 */
public final class GraffitiRaster
{
    /** Cells per side of the grid glowing paint is gathered in, one light per lit cell (before 0.4.0). */
    public static final int LIGHT_GRID = 2;

    /** The finest light grid: a light per few pixels of glowing paint. */
    public static final int MAX_LIGHT_GRID = 16;

    /** The most lights a graffiti gives at once. */
    public static final int MAX_LIGHTS = 256;

    private GraffitiRaster()
    {}

    /**
     * A light of glowing paint: where it is (0..1 of the picture, v down), its colour, its share of
     * the graffiti's light and its kind ({@link GraffitiEffects#LIGHT_NORMAL} and the rest).
     */
    public record Light(float u, float v, float red, float green, float blue, float weight, int type)
    {
        public Light(float u, float v, float red, float green, float blue, float weight)
        {
            this(u, v, red, green, blue, weight, GraffitiEffects.LIGHT_NORMAL);
        }
    }

    /** What a layer is drawn with: its own effects, on top of the graffiti's settings. */
    public static GraffitiEffects effective(CanvasLayerData layer, float formBlur, float formGlow, float formGlowRadius, int formLight)
    {
        GraffitiEffects own = layer.effects;

        if (own == null)
        {
            return new GraffitiEffects(formBlur, formGlow, formGlowRadius, formLight);
        }

        return new GraffitiEffects(own.blur() + formBlur, own.glow() * formGlow, own.glowRadius(), own.light());
    }

    /** The result of {@link #render}: the finished image and the lights of its glowing paint. */
    public record Rendered(int[] pixels, List<Light> lights)
    {}

    /**
     * The plain or the glowing image with every layer's own effects: layers that sit next to each
     * other with the same effects are composited together and then blurred (and haloed) as one,
     * so a picture painted before per-layer effects existed comes out exactly as it used to.
     * Returns null pixels when nothing shows.
     */
    public static Rendered render(GraffitiPicture picture, boolean glow, float formBlur, float formGlow, float formGlowRadius,
        int formLight, int lightGrid)
    {
        int width = picture.width;
        int height = picture.height;
        int[] result = null;
        List<Light> lights = new ArrayList<>();
        int[] group = null;
        GraffitiEffects groupEffects = null;

        for (CanvasLayerData layer : picture.layers)
        {
            if (!layer.visible || layer.glow != glow || layer.opacity <= 0F || layer.pixels.length != picture.pixelCount())
            {
                continue;
            }

            GraffitiEffects effects = effective(layer, formBlur, formGlow, formGlowRadius, formLight);

            if (!glow)
            {
                /* Plain paint has no halo or light: only its blur sets it apart. */
                effects = new GraffitiEffects(effects.blur(), 0F, 0F, GraffitiEffects.LIGHT_NORMAL);
            }

            if (group != null && !effects.equals(groupEffects))
            {
                result = finishGroup(result, group, groupEffects, glow, width, height, lightGrid, lights);
                group = null;
            }

            for (int i = 0; i < layer.pixels.length; i++)
            {
                int pixel = layer.pixels[i];

                if ((pixel >>> 24) == 0)
                {
                    continue;
                }

                if (group == null)
                {
                    group = new int[picture.pixelCount()];
                }

                group[i] = over(group[i], pixel, layer.opacity);
            }

            if (group != null)
            {
                groupEffects = effects;
            }
        }

        if (group != null)
        {
            result = finishGroup(result, group, groupEffects, glow, width, height, lightGrid, lights);
        }

        if (lights.size() > MAX_LIGHTS)
        {
            /* IRLights takes a couple of thousand lights a frame for the whole world: keep the strongest. */
            lights.sort((a, b) -> Float.compare(b.weight(), a.weight()));
            lights.subList(MAX_LIGHTS, lights.size()).clear();
        }

        if (!lights.isEmpty())
        {
            float total = 0F;

            for (Light light : lights)
            {
                total += light.weight();
            }

            for (int i = 0; i < lights.size(); i++)
            {
                Light light = lights.get(i);

                lights.set(i, new Light(light.u(), light.v(), light.red(), light.green(), light.blue(), light.weight() / total, light.type()));
            }
        }

        return new Rendered(result, lights);
    }

    private static int[] finishGroup(int[] result, int[] group, GraffitiEffects effects, boolean glow, int width, int height, int lightGrid, List<Light> lights)
    {
        if (glow)
        {
            for (Light light : rawLights(group, width, height, lightGrid, effects.light()))
            {
                lights.add(light);
            }

            group = halo(group, width, height, effects.glowRadius(), effects.glow(), effects.light());
        }

        group = blur(group, width, height, effects.blur());

        if (result == null)
        {
            return group;
        }

        for (int i = 0; i < group.length; i++)
        {
            if ((group[i] >>> 24) != 0)
            {
                result[i] = over(result[i], group[i], 1F);
            }
        }

        return result;
    }

    public static int over(int destination, int source, float opacity)
    {
        int alpha = Math.round(((source >>> 24) & 255) * Math.max(0F, Math.min(1F, opacity)));

        if (alpha <= 0)
        {
            return destination;
        }

        return CanvasRasterTools.sourceOver(destination, (source & 0x00FFFFFF) | (alpha << 24));
    }

    /**
     * The visible layers composited bottom to top: only the glowing ones, or only the plain
     * ones. Returns null when none of them has a single pixel to show.
     */
    public static int[] composite(GraffitiPicture picture, boolean glow)
    {
        return composite(picture, glow ? Boolean.TRUE : Boolean.FALSE);
    }

    /** Every visible layer, plain and glowing, the way the editor shows the frame; null when nothing shows. */
    public static int[] compositeAll(GraffitiPicture picture)
    {
        return composite(picture, null);
    }

    private static int[] composite(GraffitiPicture picture, Boolean glow)
    {
        int[] result = null;

        for (CanvasLayerData layer : picture.layers)
        {
            if (!layer.visible || glow != null && layer.glow != glow || layer.opacity <= 0F || layer.pixels.length != picture.pixelCount())
            {
                continue;
            }

            for (int i = 0; i < layer.pixels.length; i++)
            {
                int pixel = layer.pixels[i];

                if ((pixel >>> 24) == 0)
                {
                    continue;
                }

                if (result == null)
                {
                    result = new int[picture.pixelCount()];
                }

                result[i] = over(result[i], pixel, layer.opacity);
            }
        }

        return result;
    }

    /** The colour of one cell, every visible layer over each other. */
    public static int colorAt(GraffitiPicture picture, int x, int y)
    {
        if (x < 0 || y < 0 || x >= picture.width || y >= picture.height)
        {
            return 0;
        }

        int index = y * picture.width + x;
        int result = 0;

        for (CanvasLayerData layer : picture.layers)
        {
            if (layer.visible && layer.pixels.length == picture.pixelCount())
            {
                result = over(result, layer.pixels[index], layer.opacity);
            }
        }

        return result;
    }

    /** A blurred copy; radius in pixels, fractions allowed. */
    public static int[] blur(int[] pixels, int width, int height, float radius)
    {
        int[] copy = pixels.clone();

        if (radius <= 0.05F)
        {
            return copy;
        }

        CanvasRasterTools.blur(wrap(copy), width, height, (int) Math.ceil(radius * 1.5F), Math.max(0.3F, radius / 1.5F));

        return copy;
    }

    /** Glowing paint over a soft halo of its own colours. */
    public static int[] halo(int[] glow, int width, int height, float radius, float strength)
    {
        return halo(glow, width, height, radius, strength, GraffitiEffects.LIGHT_NORMAL);
    }

    /**
     * Glowing paint over the halo of its kind of light: soft (normal), wide and misty (foggy), a
     * dark shadow of the complementary colour (negative), hard bands with an ink outline (cartoon)
     * or a wide bloom with the paint smeared into it (blurring).
     */
    public static int[] halo(int[] glow, int width, int height, float radius, float strength, int type)
    {
        if (radius <= 0.05F || strength <= 0F)
        {
            return type == GraffitiEffects.LIGHT_BLURRING ? blur(glow, width, height, Math.max(0.6F, radius)) : glow.clone();
        }

        return switch (type)
        {
            case GraffitiEffects.LIGHT_FOGGY -> softHalo(glow, blur(glow, width, height, radius * 2.2F), strength * 0.6F, glow);
            case GraffitiEffects.LIGHT_NEGATIVE -> negativeHalo(glow, blur(glow, width, height, radius * 1.4F), strength);
            case GraffitiEffects.LIGHT_CARTOON -> cartoonHalo(glow, blur(glow, width, height, radius), strength, width, height);
            case GraffitiEffects.LIGHT_BLURRING -> softHalo(glow, blur(glow, width, height, radius * 1.8F), strength * 1.2F,
                blur(glow, width, height, Math.max(0.6F, radius * 0.45F)));
            default -> softHalo(glow, blur(glow, width, height, radius), strength, glow);
        };
    }

    private static int[] softHalo(int[] glow, int[] halo, float strength, int[] core)
    {
        for (int i = 0; i < halo.length; i++)
        {
            int pixel = halo[i];
            int alpha = Math.min(255, Math.round(((pixel >>> 24) & 255) * strength));

            halo[i] = over((pixel & 0x00FFFFFF) | (alpha << 24), core[i], 1F);
        }

        return halo;
    }

    /** A shadow around the paint: dark, faintly of the paint's complementary colour. */
    private static int[] negativeHalo(int[] glow, int[] halo, float strength)
    {
        for (int i = 0; i < halo.length; i++)
        {
            int pixel = halo[i];
            int alpha = Math.min(255, Math.round(((pixel >>> 24) & 255) * Math.min(1F, strength * 0.9F)));
            int red = Math.round((255 - ((pixel >> 16) & 255)) * 0.18F);
            int green = Math.round((255 - ((pixel >> 8) & 255)) * 0.18F);
            int blue = Math.round((255 - (pixel & 255)) * 0.18F);

            halo[i] = over((alpha << 24) | (red << 16) | (green << 8) | blue, glow[i], 1F);
        }

        return halo;
    }

    /** The halo cut into three flat bands, with a dark ink line around the outermost one. */
    private static int[] cartoonHalo(int[] glow, int[] halo, float strength, int width, int height)
    {
        int[] bands = new int[halo.length];
        int[] result = new int[halo.length];

        for (int i = 0; i < halo.length; i++)
        {
            float alpha = ((halo[i] >>> 24) & 255) / 255F * strength;

            bands[i] = alpha > 0.6F ? 3 : alpha > 0.3F ? 2 : alpha > 0.07F ? 1 : 0;
        }

        for (int y = 0; y < height; y++)
        {
            for (int x = 0; x < width; x++)
            {
                int i = y * width + x;
                int band = bands[i];

                if (band == 0)
                {
                    continue;
                }

                boolean edge = x == 0 || y == 0 || x == width - 1 || y == height - 1
                    || bands[i - 1] == 0 || bands[i + 1] == 0 || bands[i - width] == 0 || bands[i + width] == 0;
                int pixel = halo[i];

                if (edge)
                {
                    result[i] = 0xF0101018;
                }
                else
                {
                    int alpha = band == 3 ? 235 : band == 2 ? 170 : 105;

                    result[i] = (pixel & 0x00FFFFFF) | (alpha << 24);
                }
            }
        }

        for (int i = 0; i < result.length; i++)
        {
            result[i] = over(result[i], glow[i], 1F);
        }

        return result;
    }

    /** Multiplies the alpha of every pixel, for onion skins. */
    public static int[] fade(int[] pixels, float opacity)
    {
        int[] copy = new int[pixels.length];

        for (int i = 0; i < pixels.length; i++)
        {
            int alpha = Math.round(((pixels[i] >>> 24) & 255) * opacity);

            copy[i] = alpha <= 0 ? 0 : (pixels[i] & 0x00FFFFFF) | (alpha << 24);
        }

        return copy;
    }

    /**
     * Glowing paint gathered into up to {@link #LIGHT_GRID}² lights, each at the brightness
     * weighted centre of its cell (in 0..1 of the picture, v down) and of its average colour.
     */
    public static List<Light> lights(int[] glow, int width, int height)
    {
        return lights(glow, width, height, LIGHT_GRID, GraffitiEffects.LIGHT_NORMAL);
    }

    /**
     * Glowing paint gathered into a grid of up to {@code grid}² lights: the finer the grid, the
     * closer each light is to the pixels that give it, down to a light per few pixels. Each light
     * sits at the brightness weighted centre of its cell and has the cell's average colour; its
     * weight is its share of all the glowing paint.
     */
    public static List<Light> lights(int[] glow, int width, int height, int grid, int type)
    {
        List<Light> lights = rawLights(glow, width, height, grid, type);
        float total = 0F;

        for (Light light : lights)
        {
            total += light.weight();
        }

        for (int i = 0; i < lights.size(); i++)
        {
            Light light = lights.get(i);

            lights.set(i, new Light(light.u(), light.v(), light.red(), light.green(), light.blue(), light.weight() / total, light.type()));
        }

        return lights;
    }

    /** {@link #lights(int[], int, int, int, int)} with weights in glowing pixels rather than shares. */
    private static List<Light> rawLights(int[] glow, int width, int height, int grid, int type)
    {
        List<Light> lights = new ArrayList<>();

        if (glow == null)
        {
            return lights;
        }

        grid = Math.max(1, Math.min(MAX_LIGHT_GRID, grid));

        int cells = grid * grid;
        float[] sum = new float[cells];
        float[] u = new float[cells];
        float[] v = new float[cells];
        float[] red = new float[cells];
        float[] green = new float[cells];
        float[] blue = new float[cells];

        for (int y = 0; y < height; y++)
        {
            int cellY = Math.min(grid - 1, y * grid / height);

            for (int x = 0; x < width; x++)
            {
                int pixel = glow[y * width + x];
                float alpha = ((pixel >>> 24) & 255) / 255F;

                if (alpha <= 0F)
                {
                    continue;
                }

                int cell = cellY * grid + Math.min(grid - 1, x * grid / width);

                sum[cell] += alpha;
                u[cell] += (x + 0.5F) / width * alpha;
                v[cell] += (y + 0.5F) / height * alpha;
                red[cell] += ((pixel >> 16) & 255) / 255F * alpha;
                green[cell] += ((pixel >> 8) & 255) / 255F * alpha;
                blue[cell] += (pixel & 255) / 255F * alpha;
            }
        }

        for (int i = 0; i < cells; i++)
        {
            if (sum[i] > 0F)
            {
                lights.add(new Light(u[i] / sum[i], v[i] / sum[i], red[i] / sum[i], green[i] / sum[i],
                    blue[i] / sum[i], sum[i], type));
            }
        }

        return lights;
    }

    public static void flipHorizontal(CanvasLayerData layer, int width, int height)
    {
        for (int y = 0; y < height; y++)
        {
            for (int x = 0; x < width / 2; x++)
            {
                swap(layer.pixels, y * width + x, y * width + width - 1 - x);
            }
        }
    }

    public static void flipVertical(CanvasLayerData layer, int width, int height)
    {
        for (int y = 0; y < height / 2; y++)
        {
            for (int x = 0; x < width; x++)
            {
                swap(layer.pixels, y * width + x, (height - 1 - y) * width + x);
            }
        }
    }

    /** Moves the pixels of a layer, what leaves the picture is gone. */
    public static void shift(CanvasLayerData layer, int[] source, int width, int height, int dx, int dy)
    {
        for (int y = 0; y < height; y++)
        {
            for (int x = 0; x < width; x++)
            {
                int sx = x - dx;
                int sy = y - dy;

                layer.pixels[y * width + x] = sx >= 0 && sy >= 0 && sx < width && sy < height ? source[sy * width + sx] : 0;
            }
        }
    }

    /**
     * One dab of the blur brush: every pixel within the radius takes the average of its
     * neighbourhood in the snapshot, mixed in by the strength.
     */
    public static void blurDab(CanvasLayerData layer, int[] snapshot, int width, int height, int centerX, int centerY,
        int radius, float strength)
    {
        int reach = Math.max(1, radius / 2);

        for (int y = centerY - radius; y <= centerY + radius; y++)
        {
            for (int x = centerX - radius; x <= centerX + radius; x++)
            {
                int dx = x - centerX;
                int dy = y - centerY;

                if (x < 0 || y < 0 || x >= width || y >= height || dx * dx + dy * dy > radius * radius)
                {
                    continue;
                }

                float alpha = 0F;
                float red = 0F;
                float green = 0F;
                float blue = 0F;
                int count = 0;

                for (int sy = Math.max(0, y - reach); sy <= Math.min(height - 1, y + reach); sy++)
                {
                    for (int sx = Math.max(0, x - reach); sx <= Math.min(width - 1, x + reach); sx++)
                    {
                        int color = snapshot[sy * width + sx];
                        float a = ((color >>> 24) & 255) / 255F;

                        alpha += a;
                        red += ((color >> 16) & 255) * a;
                        green += ((color >> 8) & 255) * a;
                        blue += (color & 255) * a;
                        count++;
                    }
                }

                int blurred = alpha <= 0F ? 0 : (Math.round(alpha / count * 255F) << 24)
                    | (Math.min(255, Math.round(red / alpha)) << 16)
                    | (Math.min(255, Math.round(green / alpha)) << 8)
                    | Math.min(255, Math.round(blue / alpha));

                layer.pixels[y * width + x] = CanvasRasterTools.interpolatePremultiplied(snapshot[y * width + x], blurred, strength);
            }
        }
    }

    private static void swap(int[] pixels, int a, int b)
    {
        int temp = pixels[a];

        pixels[a] = pixels[b];
        pixels[b] = temp;
    }

    private static CanvasLayerData wrap(int[] pixels)
    {
        return new CanvasLayerData("blur", "blur", CanvasRenderBand.FOREGROUND, 0, true, 1F, pixels);
    }
}
