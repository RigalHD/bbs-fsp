package mchorse.bbs_fsp.graffiti;

import mchorse.bbs_mod.data.types.MapType;

/**
 * The effects a layer of a graffiti was painted with: blur, the strength and reach of the glow's
 * halo and the kind of light glowing paint gives. Changing the effects in the editor applies them
 * to what is painted from then on: the strokes go to a layer that carries the new effects, and
 * what was painted before keeps its own. A layer without effects of its own (every layer painted
 * before 0.4.0) follows the graffiti's settings, as it always did.
 *
 * <p>The graffiti's blur and glow settings stay on top of every layer's own, so a keyframed blur
 * still softens the whole picture: the layer's blur is added to it and its glow strength is
 * multiplied by it.</p>
 */
public record GraffitiEffects(float blur, float glow, float glowRadius, int light)
{
    public static final int LIGHT_NORMAL = 0;
    /** Wide and soft, and with IRLights a light that lights up the air around it. */
    public static final int LIGHT_FOGGY = 1;
    /** Takes light away: darkens what is around it. */
    public static final int LIGHT_NEGATIVE = 2;
    /** Hard bands with an ink outline, like a comic's glow. */
    public static final int LIGHT_CARTOON = 3;
    /** A blurred bloom that smears the paint into its light. */
    public static final int LIGHT_BLURRING = 4;
    public static final int LIGHT_TYPES = 5;

    public static final float MAX_BLUR = 32F;
    public static final float MAX_GLOW = 8F;
    public static final float MAX_GLOW_RADIUS = 32F;

    public static final GraffitiEffects DEFAULT = new GraffitiEffects(0F, 1F, 2F, LIGHT_NORMAL);

    public GraffitiEffects
    {
        blur = clamp(blur, 0F, MAX_BLUR);
        glow = clamp(glow, 0F, MAX_GLOW);
        glowRadius = clamp(glowRadius, 0F, MAX_GLOW_RADIUS);
        light = light < 0 || light >= LIGHT_TYPES ? LIGHT_NORMAL : light;
    }

    public GraffitiEffects withBlur(float blur)
    {
        return new GraffitiEffects(blur, this.glow, this.glowRadius, this.light);
    }

    public GraffitiEffects withGlow(float glow)
    {
        return new GraffitiEffects(this.blur, glow, this.glowRadius, this.light);
    }

    public GraffitiEffects withGlowRadius(float glowRadius)
    {
        return new GraffitiEffects(this.blur, this.glow, glowRadius, this.light);
    }

    public GraffitiEffects withLight(int light)
    {
        return new GraffitiEffects(this.blur, this.glow, this.glowRadius, light);
    }

    public MapType toData()
    {
        MapType data = new MapType(false);

        data.putFloat("blur", this.blur);
        data.putFloat("glow", this.glow);
        data.putFloat("glow_radius", this.glowRadius);
        data.putInt("light", this.light);

        return data;
    }

    public static GraffitiEffects fromData(MapType data)
    {
        return new GraffitiEffects(data.getFloat("blur", 0F), data.getFloat("glow", 1F),
            data.getFloat("glow_radius", 2F), data.getInt("light", LIGHT_NORMAL));
    }

    private static float clamp(float value, float min, float max)
    {
        return Float.isNaN(value) ? min : Math.max(min, Math.min(max, value));
    }
}
