package mchorse.bbs_fsp.reference;

import mchorse.bbs_fsp.mixin.client.UIReplayListAccessor;
import mchorse.bbs_fsp.render.CanvasPlayback;
import mchorse.bbs_fsp.ui.reference.ReferenceKeys;
import mchorse.bbs_mod.film.replays.Replay;
import mchorse.bbs_mod.l10n.keys.IKey;
import mchorse.bbs_mod.resources.Link;
import mchorse.bbs_mod.ui.film.UIFilmPanel;
import mchorse.bbs_mod.ui.film.replays.ReplayFactory;
import mchorse.bbs_mod.ui.framework.UIContext;
import mchorse.bbs_mod.ui.framework.elements.overlay.UILabelListOverlayPanel;
import mchorse.bbs_mod.ui.framework.elements.overlay.UIOverlay;
import mchorse.bbs_mod.ui.utils.Label;
import org.joml.Vector3d;

import java.util.ArrayList;
import java.util.List;

/** Adding references to the film open in the film editor. */
public final class References
{
    private References()
    {}

    /**
     * Asks for a file of the reference folder and adds a reference showing it where the scene
     * was clicked. The first row of the list opens the folder instead, to drop files into.
     */
    public static void add(UIContext context, Vector3d position, float yaw)
    {
        List<Label<String>> labels = new ArrayList<>();

        labels.add(new Label<>(ReferenceKeys.OPEN_FOLDER, ""));

        for (Link link : ReferenceMedia.list())
        {
            labels.add(new Label<>(IKey.constant(ReferenceMedia.label(link)), link.toString()));
        }

        UIOverlay.addOverlay(context, new UILabelListOverlayPanel(ReferenceKeys.ADD, labels, (value) ->
        {
            if (value.isEmpty())
            {
                ReferenceMedia.openFolder();
            }
            else
            {
                create(position, yaw, Link.create(value));
            }
        }), 280, 0.7F);
    }

    /** A new replay wearing a reference of the given file, selected in the replay list. */
    public static Replay create(Vector3d position, float yaw, Link media)
    {
        UIFilmPanel panel = CanvasPlayback.getFilmPanel();

        if (panel == null || panel.getData() == null)
        {
            return null;
        }

        Replay replay = ReplayFactory.atPosition(panel.getData(), position, 0F, yaw);
        ReferenceForm form = new ReferenceForm();

        form.media.set(media);
        replay.form.set(form);
        ((UIReplayListAccessor) panel.replayEditor.replaysList.replays).bbsFsp$showNewReplay(replay);

        return replay;
    }
}
