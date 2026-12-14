package mchorse.bbs_fsp.curve;

import mchorse.bbs_fsp.BbsFspMod;
import mchorse.bbs_mod.BBSModClient;
import mchorse.bbs_mod.camera.clips.misc.CurveClip;
import mchorse.bbs_mod.camera.controller.CameraWorkCameraController;
import mchorse.bbs_mod.film.BaseFilmController;
import mchorse.bbs_mod.film.Films;
import mchorse.bbs_mod.utils.clips.ClipContext;
import net.minecraft.client.MinecraftClient;

import java.lang.reflect.Method;
import java.util.Map;
import java.util.function.Function;

/**
 * The addon's channels of BBS's "curve" clip: the sky (a turn of the sun along its path, the moon
 * in place of the sun, the moon's phase, the colours of the sky, the sun and the moon) and new
 * kinds of weather (storm, snow, blizzard, fog, sandstorm). A curve clip keeps every channel's
 * value in its clip data by channel id, so these values travel with the film exactly like BBS's
 * own "sun rotation" or "weather" and are read back here the way BBS reads its own.
 */
public final class FspCurves
{
    /* Sky */
    public static final String SUN_ROTATION_X = "fsp_sun_rotation_x";
    public static final String MOON = "fsp_moon";
    public static final String MOON_PHASE = "fsp_moon_phase";
    public static final String SKY_COLOR = "fsp_sky_color";
    public static final String SUN_COLOR = "fsp_sun_color";
    public static final String MOON_COLOR = "fsp_moon_color";

    /* Weather */
    public static final String STORM = "fsp_storm";
    public static final String SNOW = "fsp_snow";
    public static final String BLIZZARD = "fsp_blizzard";
    public static final String FOG = "fsp_fog";
    public static final String SANDSTORM = "fsp_sandstorm";

    /** Every channel, in the order they are offered. */
    public static final String[] CHANNELS = {
        SUN_ROTATION_X, MOON, MOON_PHASE, SKY_COLOR, SUN_COLOR, MOON_COLOR,
        STORM, SNOW, BLIZZARD, FOG, SANDSTORM
    };

    /* Fog colours of the weathers that bring fog */
    private static final float[] FOG_GREY = {0.72F, 0.74F, 0.78F};
    private static final float[] BLIZZARD_WHITE = {0.9F, 0.93F, 1F};
    private static final float[] SAND = {0.84F, 0.66F, 0.4F};

    /** Densest fog, in blocks to the far end of the fog. */
    public static final float THICKEST_FOG = 6F;

    private static Method filmContext;
    private static boolean filmContextResolved;

    private FspCurves()
    {}

    public static boolean isColor(String id)
    {
        return SKY_COLOR.equals(id) || SUN_COLOR.equals(id) || MOON_COLOR.equals(id);
    }

    public static boolean isOwn(String id)
    {
        for (String channel : CHANNELS)
        {
            if (channel.equals(id))
            {
                return true;
            }
        }

        return false;
    }

    /* Values */

    public static Double value(String key)
    {
        return get(key, CurveClip::getValues);
    }

    public static Integer color(String key)
    {
        return get(key, CurveClip::getColorValues);
    }

    public static float value(String key, float fallback)
    {
        Double value = value(key);

        return value == null ? fallback : value.floatValue();
    }

    /** A channel that is an amount from 0 to 1 (a weather's strength); 0 when no curve sets it. */
    public static float amount(String key)
    {
        Double value = value(key);

        return value == null ? 0F : (float) Math.max(0D, Math.min(1D, value));
    }

    /** The tick of the film the curve values come from, -1 outside a film. */
    public static int tick()
    {
        ClipContext context = context();

        return context == null ? -1 : context.ticks;
    }

    /* The sky */

    /** Degrees the sun and the moon are turned along their path on top of the time of day. */
    public static float sunRotationX()
    {
        return value(SUN_ROTATION_X, 0F);
    }

    /** The moon stands where the sun is and the sun is hidden. */
    public static boolean moonInsteadOfSun()
    {
        return value(MOON, 0F) >= 0.5F;
    }

    /** The extra turn of the sky angle, in whole turns, as the sky angle counts them. */
    public static float skyAngleOffset()
    {
        float offset = sunRotationX() / 360F;

        return moonInsteadOfSun() ? offset + 0.5F : offset;
    }

    /** The moon phase (0 full moon ... 7) the curve asks for, or the given one. */
    public static int moonPhase(int phase)
    {
        Double value = value(MOON_PHASE);

        if (value == null)
        {
            return phase;
        }

        return Math.floorMod((int) Math.floor(value + 0.5D), 8);
    }

    /* The weather */

    public static float rain()
    {
        return Math.max(amount(STORM), Math.max(amount(SNOW), amount(BLIZZARD)));
    }

    public static float thunder()
    {
        return amount(STORM);
    }

    /** Whether the precipitation falls as snow: snow or blizzard weigh more than a storm. */
    public static boolean snows()
    {
        float snow = Math.max(amount(SNOW), amount(BLIZZARD));

        return snow > 0F && snow >= amount(STORM);
    }

    /** How thick the fog of the weather is, 0 to 1. */
    public static float fogDensity()
    {
        return Math.max(amount(FOG), Math.max(amount(BLIZZARD) * 0.85F, amount(SANDSTORM) * 0.9F));
    }

    /** The colour of the weather's fog, a mix of the fogs that are on weighted by their strength. */
    public static float[] fogColor()
    {
        float fog = amount(FOG);
        float blizzard = amount(BLIZZARD);
        float sand = amount(SANDSTORM);
        float total = fog + blizzard + sand;
        float[] color = new float[3];

        if (total <= 0F)
        {
            return color;
        }

        for (int i = 0; i < 3; i++)
        {
            color[i] = (FOG_GREY[i] * fog + BLIZZARD_WHITE[i] * blizzard + SAND[i] * sand) / total;
        }

        return color;
    }

    /** A lightning flash this tick of the film: the same ticks every time the film plays. */
    public static boolean lightningAt(int tick, float storm)
    {
        if (tick < 0 || storm < 0.2F)
        {
            return false;
        }

        long hash = tick * 0x9E3779B97F4A7C15L;

        hash ^= hash >>> 31;
        hash *= 0xBF58476D1CE4E5B9L;
        hash ^= hash >>> 29;

        /* Up to about one flash every three seconds in the strongest storm */
        return Math.floorMod(hash, 1000L) < (long) (storm * storm * 16F);
    }

    /** Blends an RGB colour toward an ARGB override by the override's alpha. */
    public static float[] blend(float r, float g, float b, int argb)
    {
        float alpha = (argb >>> 24 & 0xFF) / 255F;
        float tr = (argb >> 16 & 0xFF) / 255F;
        float tg = (argb >> 8 & 0xFF) / 255F;
        float tb = (argb & 0xFF) / 255F;

        return new float[] {r + (tr - r) * alpha, g + (tg - g) * alpha, b + (tb - b) * alpha};
    }

    /* Reading the curve clips */

    /** Camera work first; films played without a camera fill in what it doesn't set (BBS 2.7). */
    private static <T> T get(String key, Function<ClipContext, Map<String, T>> values)
    {
        MinecraftClient client = MinecraftClient.getInstance();

        if (client == null || !client.isOnThread())
        {
            return null;
        }

        if (BBSModClient.getCameraController() != null && BBSModClient.getCameraController().getCurrent() instanceof CameraWorkCameraController controller)
        {
            T value = values.apply(controller.getContext()).get(key);

            if (value != null)
            {
                return value;
            }
        }

        Films films = BBSModClient.getFilms();

        if (films == null)
        {
            return null;
        }

        for (BaseFilmController controller : films.getControllers())
        {
            ClipContext context = filmContext(controller);

            if (context != null)
            {
                T value = values.apply(context).get(key);

                if (value != null)
                {
                    return value;
                }
            }
        }

        return null;
    }

    private static ClipContext context()
    {
        MinecraftClient client = MinecraftClient.getInstance();

        if (client == null || !client.isOnThread())
        {
            return null;
        }

        if (BBSModClient.getCameraController() != null && BBSModClient.getCameraController().getCurrent() instanceof CameraWorkCameraController controller)
        {
            return controller.getContext();
        }

        Films films = BBSModClient.getFilms();

        if (films != null)
        {
            for (BaseFilmController controller : films.getControllers())
            {
                ClipContext context = filmContext(controller);

                if (context != null)
                {
                    return context;
                }
            }
        }

        return null;
    }

    /**
     * A film played in the world without its camera keeps its own clip context in BBS 2.7
     * ({@code WorldFilmController#getContext}); BBS 2.6 has none, there only the camera counts.
     */
    private static ClipContext filmContext(BaseFilmController controller)
    {
        if (!filmContextResolved)
        {
            filmContextResolved = true;

            try
            {
                filmContext = Class.forName("mchorse.bbs_mod.film.WorldFilmController").getMethod("getContext");
            }
            catch (ReflectiveOperationException | LinkageError e)
            {
                filmContext = null;
            }
        }

        if (filmContext == null || !filmContext.getDeclaringClass().isInstance(controller))
        {
            return null;
        }

        try
        {
            Object context = filmContext.invoke(controller);

            return context instanceof ClipContext clipContext ? clipContext : null;
        }
        catch (ReflectiveOperationException e)
        {
            BbsFspMod.LOGGER.warn("Couldn't read the curves of a film played without its camera", e);
            filmContext = null;

            return null;
        }
    }
}
