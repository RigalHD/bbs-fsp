package mchorse.bbs_fsp.graffiti;

import mchorse.bbs_mod.forms.forms.BillboardForm;
import mchorse.bbs_mod.settings.values.core.ValueString;
import mchorse.bbs_mod.settings.values.numeric.ValueBoolean;
import mchorse.bbs_mod.settings.values.numeric.ValueFloat;
import mchorse.bbs_mod.settings.values.numeric.ValueInt;
import mchorse.bbs_mod.ui.utils.icons.Icon;
import mchorse.bbs_mod.ui.utils.icons.Icons;

import java.util.function.Function;

/**
 * A drawn picture that lives in the scene like any other form: moved, scaled, turned and parented
 * through the usual transform, hidden behind models or hiding them by where it stands. What it
 * shows comes from the pixel art track, a drawn frame per keyframe; the quad itself is BBS's own
 * billboard, so lighting, translucency and shader packs treat it like one.
 */
public class GraffitiForm extends BillboardForm
{
    public static final Icon ICON = Icons.SPRAY;
    public static final String PIXEL_ART = "pixel_art";

    public static final int LIGHT_EVERYTHING = 0;
    public static final int LIGHT_BLOCKS = 1;
    public static final int LIGHT_MODELS = 2;

    public static final int DEPTH_NONE = 0;
    public static final int DEPTH_FRONT = 1;
    public static final int DEPTH_BEHIND = 2;
    public static final int MAX_DEPTH_STEPS = 50;

    /** Readable track and form names, provided by the client (the common side has no languages). */
    public static Function<String, String> labels = (key) -> null;

    public final ValueGraffitiPicture pixelArt = new ValueGraffitiPicture(PIXEL_ART,
        new GraffitiPicture(GraffitiPicture.DEFAULT_SIZE, GraffitiPicture.DEFAULT_SIZE));
    public final ValueFloat blur = new ValueFloat("blur", 0F, 0F, 32F);
    public final ValueFloat glow = new ValueFloat("glow", 1F, 0F, 8F);
    public final ValueFloat glowRadius = new ValueFloat("glow_radius", 2F, 0F, 32F);
    public final ValueFloat lightIntensity = new ValueFloat("light_intensity", 2F, 0F, 64F);
    public final ValueFloat lightRadius = new ValueFloat("light_radius", 8F, 0F, 64F);
    /** The kind of light of layers that follow the graffiti's settings: {@link GraffitiEffects#LIGHT_NORMAL} and the rest. */
    public final ValueInt lightType = new ValueInt("light_type", GraffitiEffects.LIGHT_NORMAL, 0, GraffitiEffects.LIGHT_TYPES - 1);
    /** Lights per side of the picture: 1 is one light for all the paint, 16 a light every few pixels. */
    public final ValueInt lightDetail = new ValueInt("light_detail", 4, 1, GraffitiRaster.MAX_LIGHT_GRID);
    /** How big each light's source is: 0 hard, sharp shadows; larger, softer and wider light. */
    public final ValueFloat lightSoftness = new ValueFloat("light_softness", 0.1F, 0F, 4F);
    /** What the light falls on: {@link #LIGHT_EVERYTHING}, {@link #LIGHT_BLOCKS} or {@link #LIGHT_MODELS}. */
    public final ValueInt lightTargets = new ValueInt("light_targets", LIGHT_EVERYTHING, LIGHT_EVERYTHING, LIGHT_MODELS);
    public final ValueFloat gridOpacity = new ValueFloat("grid_opacity", 0.5F, 0F, 1F);
    public final ValueFloat onionSkin = new ValueFloat("onion_skin", 0.3F, 0F, 1F);
    /** Drawn at full brightness without shading, so lamps and other lights around leave no glare on it. */
    public final ValueBoolean unlit = new ValueBoolean("unlit", false);
    /** How long the animation lasts in ticks, from its first frame; 0 runs until its last frame. See {@link GraffitiCycle}. */
    public final ValueInt cycleLength = new ValueInt("cycle_length", 0, 0, 100000);
    /** What happens after the animation: {@link GraffitiCycle#LOOP}, {@link GraffitiCycle#HOLD} or {@link GraffitiCycle#ONCE}. */
    public final ValueInt cycleMode = new ValueInt("cycle_mode", GraffitiCycle.HOLD, GraffitiCycle.LOOP, GraffitiCycle.ONCE);
    /**
     * Where the picture sorts against a model of the film: {@link #DEPTH_NONE} where it stands,
     * {@link #DEPTH_FRONT} always in front of {@link #depthTarget}, {@link #DEPTH_BEHIND} always behind it.
     */
    public final ValueInt depthMode = new ValueInt("depth_mode", DEPTH_NONE, DEPTH_NONE, DEPTH_BEHIND);
    /** The replay (its index in the film) the picture is bound to. */
    public final ValueString depthTarget = new ValueString("depth_target", "");
    /**
     * Steps of the binding: with a model, how many steps farther in front of or behind it (so
     * pictures bound to one model keep an order); without one, steps toward the camera (or away
     * from it when negative).
     */
    public final ValueInt depthSteps = new ValueInt("depth_steps", 0, -MAX_DEPTH_STEPS, MAX_DEPTH_STEPS);

    public GraffitiForm()
    {
        super();

        /* The picture comes from the pixel art track, the texture and the crop of the quad
         * would only fight it, and a shifted UV would no longer match the painted cells. */
        this.texture.invisible();
        this.crop.invisible();
        this.offsetX.invisible();
        this.offsetY.invisible();
        this.rotation.invisible();

        /* Editor settings, not something to animate. */
        this.gridOpacity.invisible();
        this.onionSkin.invisible();
        this.unlit.invisible();
        this.cycleLength.invisible();
        this.cycleMode.invisible();
        this.lightType.invisible();
        this.lightDetail.invisible();
        this.lightTargets.invisible();
        this.depthMode.invisible();
        this.depthTarget.invisible();

        this.add(this.pixelArt);
        this.add(this.blur);
        this.add(this.glow);
        this.add(this.glowRadius);
        this.add(this.lightIntensity);
        this.add(this.lightRadius);
        this.add(this.gridOpacity);
        this.add(this.onionSkin);
        this.add(this.unlit);
        this.add(this.cycleLength);
        this.add(this.cycleMode);
        this.add(this.lightType);
        this.add(this.lightDetail);
        this.add(this.lightSoftness);
        this.add(this.lightTargets);
        this.add(this.depthMode);
        this.add(this.depthTarget);
        this.add(this.depthSteps);
    }

    /**
     * A setting as it is used: a track can animate it past the range of its field, and a blur,
     * halo or light that wide would stall every frame it is drawn.
     */
    public static float clamped(ValueFloat value)
    {
        return Math.max(value.getMin(), Math.min(value.getMax(), value.get()));
    }

    /** A whole number setting as it is used, kept in the range of its field. */
    public static int clamped(ValueInt value)
    {
        return Math.max(value.getMin(), Math.min(value.getMax(), value.get()));
    }

    @Override
    public String getDefaultDisplayName()
    {
        String label = labels.apply("form");

        return label == null ? "graffiti" : label;
    }

    @Override
    public Icon getIcon()
    {
        return ICON;
    }

    @Override
    public String getTrackName(String property)
    {
        String name = super.getTrackName(property);
        int slash = property.lastIndexOf('/');
        String last = slash == -1 ? property : property.substring(slash + 1);
        String label = labels.apply(last);

        if (label == null || !name.endsWith(last))
        {
            return name;
        }

        return name.substring(0, name.length() - last.length()) + label;
    }
}
