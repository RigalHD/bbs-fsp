package mchorse.bbs_fsp.ui.graffiti;

import mchorse.bbs_fsp.graffiti.GraffitiCycle;
import mchorse.bbs_fsp.graffiti.GraffitiEffects;
import mchorse.bbs_fsp.graffiti.GraffitiForm;
import mchorse.bbs_fsp.render.CanvasPlayback;
import mchorse.bbs_fsp.render.GraffitiLights;
import mchorse.bbs_mod.film.replays.Replay;
import mchorse.bbs_mod.forms.forms.Form;
import mchorse.bbs_mod.l10n.keys.IKey;
import mchorse.bbs_mod.settings.values.numeric.ValueInt;
import mchorse.bbs_mod.ui.film.UIFilmPanel;
import mchorse.bbs_mod.ui.framework.elements.buttons.UIButton;
import mchorse.bbs_mod.ui.framework.elements.overlay.UILabelListOverlayPanel;
import mchorse.bbs_mod.ui.framework.elements.overlay.UIOverlay;
import mchorse.bbs_mod.ui.utils.Label;
import mchorse.bbs_mod.settings.values.numeric.ValueBoolean;
import mchorse.bbs_mod.settings.values.numeric.ValueFloat;
import mchorse.bbs_mod.ui.framework.elements.UIElement;
import mchorse.bbs_mod.ui.framework.elements.buttons.UICirculate;
import mchorse.bbs_mod.ui.framework.elements.buttons.UIToggle;
import mchorse.bbs_mod.ui.framework.elements.input.UITrackpad;
import mchorse.bbs_mod.ui.utils.UI;
import mchorse.bbs_mod.ui.utils.UIConstants;
import mchorse.bbs_mod.utils.colors.Colors;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

/**
 * The graffiti's own settings as fields, the same in the form editor and in the pixel art
 * editor. They read the graffiti a session points at and write through
 * {@link GraffitiSession#setSetting}, so a change reaches every copy of the form at once.
 */
final class GraffitiControls
{
    /** Where the ranges of the fields come from. */
    private static final GraffitiForm RANGES = new GraffitiForm();

    private GraffitiControls()
    {}

    /**
     * The graffiti's own effects, laid over every layer: a keyframed blur still softens the whole
     * picture. Layers painted with effects of their own add theirs to these.
     */
    static UIElement[] effects(Supplier<GraffitiSession> session)
    {
        UICirculate type = lightType((value) -> session.get().setSetting((form) -> form.lightType, value),
            () -> session.get().getSetting((form) -> form.lightType, GraffitiEffects.LIGHT_NORMAL));

        type.tooltip(GraffitiKeys.FORM_LIGHT_TYPE_TOOLTIP);

        return new UIElement[] {
            UI.label(GraffitiKeys.EFFECTS).marginTop(UIConstants.SECTION_GAP).tooltip(GraffitiKeys.EFFECTS_TOOLTIP),
            UI.labelRow(GraffitiKeys.BLUR, number(session, (form) -> form.blur)),
            UI.labelRow(GraffitiKeys.GLOW, number(session, (form) -> form.glow)),
            UI.labelRow(GraffitiKeys.GLOW_RADIUS, number(session, (form) -> form.glowRadius)),
            type
        };
    }

    /**
     * The effects of the paint itself in the pixel art editor: they apply to what is painted
     * from now on, every stroke goes to a layer that carries them, and what was painted before
     * keeps its own.
     */
    static UIElement[] paintEffects(Supplier<GraffitiEffects> effects, Consumer<GraffitiEffects> set)
    {
        UITrackpad blur = new UITrackpad((value) -> set.accept(effects.get().withBlur(value.floatValue())))
            .limit(0, GraffitiEffects.MAX_BLUR);
        UITrackpad glow = new UITrackpad((value) -> set.accept(effects.get().withGlow(value.floatValue())))
            .limit(0, GraffitiEffects.MAX_GLOW);
        UITrackpad radius = new UITrackpad((value) -> set.accept(effects.get().withGlowRadius(value.floatValue())))
            .limit(0, GraffitiEffects.MAX_GLOW_RADIUS);
        UICirculate type = lightType((value) -> set.accept(effects.get().withLight(value)), () -> effects.get().light());

        blur.valueBinding(() -> blur.setValue(effects.get().blur()));
        glow.valueBinding(() -> glow.setValue(effects.get().glow()));
        radius.valueBinding(() -> radius.setValue(effects.get().glowRadius()));
        type.tooltip(GraffitiKeys.LIGHT_TYPE_TOOLTIP);

        return new UIElement[] {
            UI.label(GraffitiKeys.PAINT_EFFECTS).marginTop(UIConstants.SECTION_GAP).tooltip(GraffitiKeys.PAINT_EFFECTS_TOOLTIP),
            UI.labelRow(GraffitiKeys.BLUR, blur),
            UI.labelRow(GraffitiKeys.GLOW, glow),
            UI.labelRow(GraffitiKeys.GLOW_RADIUS, radius),
            type
        };
    }

    /** How glowing paint lights the scene through IRLights. */
    static UIElement[] light(Supplier<GraffitiSession> session)
    {
        boolean lights = GraffitiLights.isAvailable();
        UITrackpad detail = integer(session, (form) -> form.lightDetail);
        UICirculate targets = new UICirculate((b) -> session.get().setSetting((form) -> form.lightTargets, b.getValue()));

        detail.tooltip(GraffitiKeys.LIGHT_DETAIL_TOOLTIP);
        targets.addLabel(GraffitiKeys.LIGHT_TARGETS_ALL);
        targets.addLabel(GraffitiKeys.LIGHT_TARGETS_BLOCKS);
        targets.addLabel(GraffitiKeys.LIGHT_TARGETS_MODELS);
        targets.valueBinding(() -> targets.setValue(session.get().getSetting((form) -> form.lightTargets, GraffitiForm.LIGHT_EVERYTHING)));

        return new UIElement[] {
            UI.label(GraffitiKeys.LIGHT).marginTop(UIConstants.SECTION_GAP),
            UI.labelRow(GraffitiKeys.LIGHT_INTENSITY, number(session, (form) -> form.lightIntensity)),
            UI.labelRow(GraffitiKeys.LIGHT_RADIUS, number(session, (form) -> form.lightRadius)),
            UI.labelRow(GraffitiKeys.LIGHT_DETAIL, detail),
            UI.labelRow(GraffitiKeys.LIGHT_SOFTNESS, number(session, (form) -> form.lightSoftness).tooltip(GraffitiKeys.LIGHT_SOFTNESS_TOOLTIP)),
            targets,
            UI.label(lights ? GraffitiKeys.LIGHT_ACTIVE : GraffitiKeys.LIGHT_MISSING).color(lights ? 0xFF80FF80 : Colors.LIGHTEST_GRAY)
        };
    }

    /** In front of or behind one model of the film, and how many steps from it. */
    static UIElement[] binding(Supplier<GraffitiSession> session)
    {
        UICirculate mode = new UICirculate((b) -> session.get().setSetting((form) -> form.depthMode, b.getValue()));
        UIButton target = new UIButton(GraffitiKeys.BINDING_PICK, (b) -> pickReplay(b, session));
        UITrackpad steps = integer(session, (form) -> form.depthSteps);

        mode.addLabel(GraffitiKeys.BINDING_NONE);
        mode.addLabel(GraffitiKeys.BINDING_FRONT);
        mode.addLabel(GraffitiKeys.BINDING_BEHIND);
        mode.valueBinding(() -> mode.setValue(session.get().getSetting((form) -> form.depthMode, GraffitiForm.DEPTH_NONE)));
        mode.tooltip(GraffitiKeys.BINDING_TOOLTIP);
        target.label = IKey.constant(replayName(session.get().getSetting((form) -> form.depthTarget, "")));
        target.tooltip(GraffitiKeys.BINDING_PICK);
        steps.tooltip(GraffitiKeys.BINDING_STEPS_TOOLTIP);

        return new UIElement[] {
            UI.label(GraffitiKeys.BINDING).marginTop(UIConstants.SECTION_GAP),
            mode,
            target,
            UI.labelRow(GraffitiKeys.BINDING_STEPS, steps)
        };
    }

    private static void pickReplay(UIButton button, Supplier<GraffitiSession> session)
    {
        UIFilmPanel panel = CanvasPlayback.getFilmPanel();
        List<Label<String>> labels = new ArrayList<>();

        labels.add(new Label<>(GraffitiKeys.BINDING_NO_MODEL, ""));

        if (panel != null && panel.getData() != null)
        {
            for (Replay replay : panel.getData().replays.getList())
            {
                labels.add(new Label<>(IKey.constant(replayName(replay)), replay.getId()));
            }
        }

        UIOverlay.addOverlay(button.getContext(), new UILabelListOverlayPanel(GraffitiKeys.BINDING_PICK, labels, (id) ->
        {
            session.get().setSetting((form) -> form.depthTarget, id);
            button.label = IKey.constant(replayName(id));
        }), 240, 0.6F);
    }

    /** What a replay of the open film is called, by its id. */
    static String replayName(String id)
    {
        UIFilmPanel panel = CanvasPlayback.getFilmPanel();

        if (id == null || id.isEmpty())
        {
            return GraffitiKeys.BINDING_NO_MODEL.get();
        }

        if (panel != null && panel.getData() != null)
        {
            for (Replay replay : panel.getData().replays.getList())
            {
                if (id.equals(replay.getId()))
                {
                    return replayName(replay);
                }
            }
        }

        return "#" + id;
    }

    private static String replayName(Replay replay)
    {
        String label = replay.label.get();

        if (label != null && !label.isEmpty())
        {
            return label;
        }

        Form form = replay.form.get();

        return form == null ? "#" + replay.getId() : form.getDisplayName() + " #" + replay.getId();
    }

    static UICirculate lightType(IntConsumer set, IntSupplier get)
    {
        UICirculate type = new UICirculate((b) -> set.accept(b.getValue()));

        for (IKey key : GraffitiKeys.LIGHT_TYPES)
        {
            type.addLabel(key);
        }

        type.valueBinding(() -> type.setValue(get.getAsInt()));

        return type;
    }

    /** How long the animation lasts and what happens after it, see {@link GraffitiCycle}. */
    static UIElement[] animation(Supplier<GraffitiSession> session)
    {
        UITrackpad length = new UITrackpad((value) -> session.get().setSetting((form) -> form.cycleLength, value.intValue()));
        UICirculate mode = new UICirculate((b) -> session.get().setSetting((form) -> form.cycleMode, b.getValue()));

        length.integer().limit(0, RANGES.cycleLength.getMax());
        length.valueBinding(() -> length.setValue(session.get().getSetting((form) -> form.cycleLength, 0)));
        length.tooltip(GraffitiKeys.CYCLE_LENGTH_TOOLTIP);

        mode.addLabel(GraffitiKeys.CYCLE_LOOP);
        mode.addLabel(GraffitiKeys.CYCLE_HOLD);
        mode.addLabel(GraffitiKeys.CYCLE_ONCE);
        mode.valueBinding(() -> mode.setValue(session.get().getSetting((form) -> form.cycleMode, GraffitiCycle.HOLD)));
        mode.tooltip(GraffitiKeys.CYCLE_MODE_TOOLTIP);

        return new UIElement[] {
            UI.label(GraffitiKeys.ANIMATION).marginTop(UIConstants.SECTION_GAP),
            UI.labelRow(GraffitiKeys.CYCLE_LENGTH, length),
            mode
        };
    }

    static UIElement[] view(Supplier<GraffitiSession> session)
    {
        return new UIElement[] {
            UI.label(GraffitiKeys.VIEW).marginTop(UIConstants.SECTION_GAP),
            UI.labelRow(GraffitiKeys.GRID, number(session, (form) -> form.gridOpacity)),
            UI.labelRow(GraffitiKeys.ONION_SKIN, number(session, (form) -> form.onionSkin)),
            toggle(session, GraffitiKeys.BILLBOARD, (form) -> form.billboard),
            toggle(session, GraffitiKeys.UNLIT, (form) -> form.unlit).tooltip(GraffitiKeys.UNLIT_TOOLTIP),
            toggle(session, GraffitiKeys.SHADING, (form) -> form.shading)
        };
    }

    static UITrackpad number(Supplier<GraffitiSession> session, Function<GraffitiForm, ValueFloat> property)
    {
        ValueFloat range = property.apply(RANGES);
        UITrackpad trackpad = new UITrackpad((value) -> session.get().setSetting(property, value.floatValue()));

        trackpad.limit(range.getMin(), range.getMax());
        trackpad.valueBinding(() -> trackpad.setValue(session.get().getSetting(property, range.get())));

        return trackpad;
    }

    static UITrackpad integer(Supplier<GraffitiSession> session, Function<GraffitiForm, ValueInt> property)
    {
        ValueInt range = property.apply(RANGES);
        UITrackpad trackpad = new UITrackpad((value) -> session.get().setSetting(property, value.intValue()));

        trackpad.integer().limit(range.getMin(), range.getMax());
        trackpad.valueBinding(() -> trackpad.setValue(session.get().getSetting(property, range.get())));

        return trackpad;
    }

    static UIToggle toggle(Supplier<GraffitiSession> session, IKey label, Function<GraffitiForm, ValueBoolean> property)
    {
        UIToggle toggle = new UIToggle(label, false, (b) -> session.get().setSetting(property, b.getValue()));

        toggle.valueBinding(() -> toggle.setValue(session.get().getSetting(property, property.apply(RANGES).get())));

        return toggle;
    }
}
