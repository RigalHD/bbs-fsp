package mchorse.bbs_fsp.ui.graffiti;

import mchorse.bbs_mod.l10n.L10n;
import mchorse.bbs_mod.l10n.keys.IKey;

import java.util.Locale;

public final class GraffitiKeys
{
    public static final IKey TITLE = L10n.lang("bbs_fsp.graffiti.title");
    public static final IKey PIXEL_ART = L10n.lang("bbs_fsp.graffiti.pixel_art");
    public static final IKey OPEN_EDITOR = L10n.lang("bbs_fsp.graffiti.open_editor");
    public static final IKey OPEN_EDITOR_TOOLTIP = L10n.lang("bbs_fsp.graffiti.open_editor-tooltip");
    public static final IKey FRAME_INFO = L10n.lang("bbs_fsp.graffiti.frame_info");
    public static final IKey NO_FRAMES = L10n.lang("bbs_fsp.graffiti.no_frames");
    public static final IKey NOT_IN_VIEW = L10n.lang("bbs_fsp.graffiti.not_in_view");

    public static final IKey VIEW_SCENE = L10n.lang("bbs_fsp.graffiti.view.scene");
    public static final IKey FLIGHT = L10n.lang("bbs_fsp.graffiti.flight");
    public static final IKey FLIGHT_HINT = L10n.lang("bbs_fsp.graffiti.flight_hint");
    public static final IKey UNDO = L10n.lang("bbs_fsp.graffiti.undo");
    public static final IKey REDO = L10n.lang("bbs_fsp.graffiti.redo");
    public static final IKey CLOSE = L10n.lang("bbs_fsp.graffiti.close");

    public static final IKey GLOW_PAINT = L10n.lang("bbs_fsp.graffiti.glow_paint");
    public static final IKey FILLED_SHAPES = L10n.lang("bbs_fsp.graffiti.filled_shapes");

    public static final IKey COLOR = L10n.lang("bbs_fsp.graffiti.color");
    public static final IKey LAYERS = L10n.lang("bbs_fsp.graffiti.layers");
    public static final IKey LAYER_ADD = L10n.lang("bbs_fsp.graffiti.layer.add");
    public static final IKey LAYER_ADD_GLOW = L10n.lang("bbs_fsp.graffiti.layer.add_glow");
    public static final IKey LAYER_DUPLICATE = L10n.lang("bbs_fsp.graffiti.layer.duplicate");
    public static final IKey LAYER_REMOVE = L10n.lang("bbs_fsp.graffiti.layer.remove");
    public static final IKey LAYER_UP = L10n.lang("bbs_fsp.graffiti.layer.up");
    public static final IKey LAYER_DOWN = L10n.lang("bbs_fsp.graffiti.layer.down");
    public static final IKey LAYER_MERGE = L10n.lang("bbs_fsp.graffiti.layer.merge");
    public static final IKey LAYER_OPACITY = L10n.lang("bbs_fsp.graffiti.layer.opacity");
    public static final IKey LAYER_NAME = L10n.lang("bbs_fsp.graffiti.layer.name");
    public static final IKey LAYER_GLOW_NAME = L10n.lang("bbs_fsp.graffiti.layer.glow_name");

    public static final IKey PICTURE = L10n.lang("bbs_fsp.graffiti.picture");
    public static final IKey WIDTH = L10n.lang("bbs_fsp.graffiti.width");
    public static final IKey HEIGHT = L10n.lang("bbs_fsp.graffiti.height");
    public static final IKey RESIZE = L10n.lang("bbs_fsp.graffiti.resize");
    public static final IKey CLEAR = L10n.lang("bbs_fsp.graffiti.clear");
    public static final IKey FLIP_H = L10n.lang("bbs_fsp.graffiti.flip_h");
    public static final IKey FLIP_V = L10n.lang("bbs_fsp.graffiti.flip_v");
    public static final IKey BLUR_LAYER = L10n.lang("bbs_fsp.graffiti.blur_layer");

    public static final IKey EFFECTS = L10n.lang("bbs_fsp.graffiti.effects");
    public static final IKey BLUR = L10n.lang("bbs_fsp.graffiti.blur");
    public static final IKey GLOW = L10n.lang("bbs_fsp.graffiti.glow");
    public static final IKey GLOW_RADIUS = L10n.lang("bbs_fsp.graffiti.glow_radius");
    public static final IKey LIGHT_INTENSITY = L10n.lang("bbs_fsp.graffiti.light_intensity");
    public static final IKey LIGHT_RADIUS = L10n.lang("bbs_fsp.graffiti.light_radius");
    public static final IKey LIGHT_MISSING = L10n.lang("bbs_fsp.graffiti.light_missing");
    public static final IKey LIGHT_ACTIVE = L10n.lang("bbs_fsp.graffiti.light_active");
    public static final IKey EFFECTS_TOOLTIP = L10n.lang("bbs_fsp.graffiti.effects.tooltip");
    public static final IKey PAINT_EFFECTS = L10n.lang("bbs_fsp.graffiti.paint_effects");
    public static final IKey PAINT_EFFECTS_TOOLTIP = L10n.lang("bbs_fsp.graffiti.paint_effects.tooltip");
    public static final IKey LAYER_APPLY_EFFECTS = L10n.lang("bbs_fsp.graffiti.layer.apply_effects");
    public static final IKey LAYER_OWN_EFFECTS = L10n.lang("bbs_fsp.graffiti.layer.own_effects");
    public static final IKey LIGHT = L10n.lang("bbs_fsp.graffiti.light");
    public static final IKey LIGHT_DETAIL = L10n.lang("bbs_fsp.graffiti.light_detail");
    public static final IKey LIGHT_DETAIL_TOOLTIP = L10n.lang("bbs_fsp.graffiti.light_detail.tooltip");
    public static final IKey LIGHT_SOFTNESS = L10n.lang("bbs_fsp.graffiti.light_softness");
    public static final IKey LIGHT_SOFTNESS_TOOLTIP = L10n.lang("bbs_fsp.graffiti.light_softness.tooltip");
    public static final IKey LIGHT_TARGETS_ALL = L10n.lang("bbs_fsp.graffiti.light_targets.all");
    public static final IKey LIGHT_TARGETS_BLOCKS = L10n.lang("bbs_fsp.graffiti.light_targets.blocks");
    public static final IKey LIGHT_TARGETS_MODELS = L10n.lang("bbs_fsp.graffiti.light_targets.models");
    public static final IKey LIGHT_TYPE_TOOLTIP = L10n.lang("bbs_fsp.graffiti.light_type.tooltip");
    public static final IKey FORM_LIGHT_TYPE_TOOLTIP = L10n.lang("bbs_fsp.graffiti.light_type.form_tooltip");
    public static final IKey[] LIGHT_TYPES = {
        L10n.lang("bbs_fsp.graffiti.light_type.normal"),
        L10n.lang("bbs_fsp.graffiti.light_type.foggy"),
        L10n.lang("bbs_fsp.graffiti.light_type.negative"),
        L10n.lang("bbs_fsp.graffiti.light_type.cartoon"),
        L10n.lang("bbs_fsp.graffiti.light_type.blurring")
    };

    public static final IKey BINDING = L10n.lang("bbs_fsp.graffiti.binding");
    public static final IKey BINDING_TOOLTIP = L10n.lang("bbs_fsp.graffiti.binding.tooltip");
    public static final IKey BINDING_NONE = L10n.lang("bbs_fsp.graffiti.binding.none");
    public static final IKey BINDING_FRONT = L10n.lang("bbs_fsp.graffiti.binding.front");
    public static final IKey BINDING_BEHIND = L10n.lang("bbs_fsp.graffiti.binding.behind");
    public static final IKey BINDING_PICK = L10n.lang("bbs_fsp.graffiti.binding.pick");
    public static final IKey BINDING_NO_MODEL = L10n.lang("bbs_fsp.graffiti.binding.no_model");
    public static final IKey BINDING_STEPS = L10n.lang("bbs_fsp.graffiti.binding.steps");
    public static final IKey BINDING_STEPS_TOOLTIP = L10n.lang("bbs_fsp.graffiti.binding.steps.tooltip");

    public static final IKey VIEW = L10n.lang("bbs_fsp.graffiti.view");
    public static final IKey GRID = L10n.lang("bbs_fsp.graffiti.grid");
    public static final IKey ONION_SKIN = L10n.lang("bbs_fsp.graffiti.onion_skin");
    public static final IKey BILLBOARD = L10n.lang("bbs_fsp.graffiti.billboard");
    public static final IKey SHADING = L10n.lang("bbs_fsp.graffiti.shading");
    public static final IKey UNLIT = L10n.lang("bbs_fsp.graffiti.unlit");
    public static final IKey UNLIT_TOOLTIP = L10n.lang("bbs_fsp.graffiti.unlit.tooltip");

    public static final IKey ANIMATION = L10n.lang("bbs_fsp.graffiti.animation");
    public static final IKey CYCLE_LENGTH = L10n.lang("bbs_fsp.graffiti.cycle.length");
    public static final IKey CYCLE_LENGTH_TOOLTIP = L10n.lang("bbs_fsp.graffiti.cycle.length.tooltip");
    public static final IKey CYCLE_MODE_TOOLTIP = L10n.lang("bbs_fsp.graffiti.cycle.mode.tooltip");
    public static final IKey CYCLE_LOOP = L10n.lang("bbs_fsp.graffiti.cycle.loop");
    public static final IKey CYCLE_HOLD = L10n.lang("bbs_fsp.graffiti.cycle.hold");
    public static final IKey CYCLE_ONCE = L10n.lang("bbs_fsp.graffiti.cycle.once");

    public static final IKey FRAMES = L10n.lang("bbs_fsp.graffiti.frames");
    public static final IKey FRAME_ADD = L10n.lang("bbs_fsp.graffiti.frame.add");
    public static final IKey FRAME_DUPLICATE = L10n.lang("bbs_fsp.graffiti.frame.duplicate");
    public static final IKey FRAME_REMOVE = L10n.lang("bbs_fsp.graffiti.frame.remove");
    public static final IKey FRAME_PREVIOUS = L10n.lang("bbs_fsp.graffiti.frame.previous");
    public static final IKey FRAME_NEXT = L10n.lang("bbs_fsp.graffiti.frame.next");
    public static final IKey FRAME_LENGTH = L10n.lang("bbs_fsp.graffiti.frame.length");
    public static final IKey FRAME_LENGTH_TOOLTIP = L10n.lang("bbs_fsp.graffiti.frame.length-tooltip");
    public static final IKey TICK_PREVIOUS = L10n.lang("bbs_fsp.graffiti.tick.previous");
    public static final IKey TICK_NEXT = L10n.lang("bbs_fsp.graffiti.tick.next");
    public static final IKey PLAY = L10n.lang("bbs_fsp.graffiti.play");

    private static final IKey[] TOOLS = keys(UIGraffitiEditor.Tool.values(), "bbs_fsp.graffiti.tools.");

    private GraffitiKeys()
    {}

    public static IKey tool(UIGraffitiEditor.Tool tool)
    {
        return TOOLS[tool.ordinal()];
    }

    /** What the form and its tracks are called, for {@link mchorse.bbs_fsp.graffiti.GraffitiForm#labels}. */
    public static String label(String key)
    {
        return switch (key)
        {
            case "form" -> TITLE.get();
            case "pixel_art" -> PIXEL_ART.get();
            case "blur" -> BLUR.get();
            case "glow" -> GLOW.get();
            case "glow_radius" -> GLOW_RADIUS.get();
            case "light_intensity" -> LIGHT_INTENSITY.get();
            case "light_radius" -> LIGHT_RADIUS.get();
            case "light_softness" -> LIGHT_SOFTNESS.get();
            case "depth_steps" -> BINDING_STEPS.get();
            default -> null;
        };
    }

    private static IKey[] keys(Enum<?>[] values, String prefix)
    {
        IKey[] keys = new IKey[values.length];

        for (int i = 0; i < values.length; i++)
        {
            keys[i] = L10n.lang(prefix + values[i].name().toLowerCase(Locale.ROOT));
        }

        return keys;
    }
}
