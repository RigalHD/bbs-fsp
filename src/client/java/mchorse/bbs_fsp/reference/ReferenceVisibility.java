package mchorse.bbs_fsp.reference;

import mchorse.bbs_fsp.render.CanvasPlayback;
import mchorse.bbs_mod.BBSModClient;
import mchorse.bbs_mod.client.BBSRendering;
import mchorse.bbs_mod.forms.entities.IEntity;
import mchorse.bbs_mod.forms.renderers.FormRenderingContext;
import mchorse.bbs_mod.ui.film.UIFilmPanel;
import mchorse.bbs_mod.utils.VideoRecorder;

import java.util.Map;

/**
 * Where references are seen: in previews of the form and in the scene of the film editor while
 * its replays are edited. The camera editor, renders, video exports, films played in the world
 * and the shadow pass of shader packs never see them.
 */
public final class ReferenceVisibility
{
    private ReferenceVisibility()
    {}

    public static boolean isVisible(FormRenderingContext context)
    {
        if (context.ui)
        {
            return true;
        }

        if (BBSRendering.isIrisShadowPass() || isRecording())
        {
            return false;
        }

        UIFilmPanel panel = CanvasPlayback.getFilmPanel();

        if (panel == null || panel.getData() == null || !panel.isReplayEditorSelected() || panel.recorder.isExporting()
            || panel.getController() == null)
        {
            return false;
        }

        Map<String, IEntity> entities = panel.getController().getEntities();

        return context.entity != null && entities != null && entities.containsValue(context.entity);
    }

    private static boolean isRecording()
    {
        VideoRecorder recorder = BBSModClient.getVideoRecorder();

        return recorder != null && recorder.isRecording();
    }
}
