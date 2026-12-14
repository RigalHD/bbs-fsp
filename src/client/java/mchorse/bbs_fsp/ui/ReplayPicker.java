package mchorse.bbs_fsp.ui;

import mchorse.bbs_fsp.render.CanvasPlayback;
import mchorse.bbs_mod.film.replays.Replay;
import mchorse.bbs_mod.forms.forms.Form;
import mchorse.bbs_mod.l10n.keys.IKey;
import mchorse.bbs_mod.ui.film.UIFilmPanel;
import mchorse.bbs_mod.ui.framework.elements.buttons.UIButton;
import mchorse.bbs_mod.ui.framework.elements.overlay.UILabelListOverlayPanel;
import mchorse.bbs_mod.ui.framework.elements.overlay.UIOverlay;
import mchorse.bbs_mod.ui.utils.Label;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Picks a replay of the film open in the film editor, for bindings to a model. */
public final class ReplayPicker
{
    private ReplayPicker()
    {}

    /** A button that shows the bound replay and picks another one. */
    public static UIButton button(IKey title, java.util.function.Supplier<String> current, Consumer<String> set)
    {
        UIButton button = new UIButton(IKey.constant(name(current.get())), (b) -> pick(b, title, (id) ->
        {
            set.accept(id);
            b.label = IKey.constant(name(id));
        }));

        button.tooltip(title);

        return button;
    }

    public static void pick(UIButton button, IKey title, Consumer<String> set)
    {
        UIFilmPanel panel = CanvasPlayback.getFilmPanel();
        List<Label<String>> labels = new ArrayList<>();

        labels.add(new Label<>(BbsFspKeys.NO_MODEL, ""));

        if (panel != null && panel.getData() != null)
        {
            for (Replay replay : panel.getData().replays.getList())
            {
                labels.add(new Label<>(IKey.constant(name(replay)), replay.getId()));
            }
        }

        UIOverlay.addOverlay(button.getContext(), new UILabelListOverlayPanel(title, labels, set), 240, 0.6F);
    }

    /** What a replay of the open film is called, by its id. */
    public static String name(String id)
    {
        if (id == null || id.isEmpty())
        {
            return BbsFspKeys.NO_MODEL.get();
        }

        UIFilmPanel panel = CanvasPlayback.getFilmPanel();

        if (panel != null && panel.getData() != null)
        {
            for (Replay replay : panel.getData().replays.getList())
            {
                if (id.equals(replay.getId()))
                {
                    return name(replay);
                }
            }
        }

        return "#" + id;
    }

    public static String name(Replay replay)
    {
        String label = replay.label.get();

        if (label != null && !label.isEmpty())
        {
            return label;
        }

        Form form = replay.form.get();

        return form == null ? "#" + replay.getId() : form.getDisplayName() + " #" + replay.getId();
    }
}
