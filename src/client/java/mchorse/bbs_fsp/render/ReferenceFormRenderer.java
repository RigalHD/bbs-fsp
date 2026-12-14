package mchorse.bbs_fsp.render;

import mchorse.bbs_fsp.reference.ReferenceForm;
import mchorse.bbs_fsp.reference.ReferenceVisibility;
import mchorse.bbs_mod.BBSModClient;
import mchorse.bbs_mod.forms.renderers.BillboardFormRenderer;
import mchorse.bbs_mod.forms.renderers.FormRenderingContext;
import mchorse.bbs_mod.graphics.texture.Texture;
import mchorse.bbs_mod.resources.Link;
import mchorse.bbs_mod.ui.framework.UIContext;
import mchorse.bbs_mod.utils.colors.Colors;
import mchorse.bbs_mod.video.VideoPlayer;
import org.lwjgl.opengl.GL11;

/**
 * Draws a reference as BBS draws a billboard: a picture or a GIF through the texture manager
 * (GIFs animate on their own), a video through BBS's video players, frame by frame on the
 * replay's clock. A depth binding keeps it in front of or behind its model. Outside the scene
 * editor nothing is drawn, see {@link ReferenceVisibility}.
 */
public class ReferenceFormRenderer extends BillboardFormRenderer<ReferenceForm>
{
    private static final int ICON_SIZE = 32;
    private static final int FULL_BRIGHT = 0xF000F0;

    /** The preview of the form list asks for other frames than the scene: it gets a player of its own. */
    private final Object previewKey = new Object();

    private float seconds;
    private boolean still;

    public ReferenceFormRenderer(ReferenceForm form)
    {
        super(form);
    }

    @Override
    public void renderInUI(UIContext context, int x1, int y1, int x2, int y2)
    {
        this.seconds = this.form.videoOffset.get();
        this.still = true;

        if (this.getTexture() == null)
        {
            context.batcher.scaledIcon(ReferenceForm.ICON, Colors.WHITE, (x1 + x2 - ICON_SIZE) / 2, (y1 + y2 - ICON_SIZE) / 2, ICON_SIZE);

            return;
        }

        super.renderInUI(context, x1, y1, x2, y2);
    }

    @Override
    public void render3D(FormRenderingContext context)
    {
        if (!ReferenceVisibility.isVisible(context))
        {
            return;
        }

        int age = context.entity == null ? 0 : context.entity.getAge();

        this.seconds = (age + context.getTransition()) / 20F + this.form.videoOffset.get();
        this.still = false;

        int light = context.light;

        /* The picture's own colours, not the scene's light on them. */
        context.light = FULL_BRIGHT;
        context.stack.push();

        try
        {
            if (!context.ui)
            {
                DepthBinding.apply(context.stack, context.entity, this.form.target.get(), clamped(this.form.placement.get(), 0, 2),
                    clamped(this.form.steps.get(), -ReferenceForm.MAX_STEPS, ReferenceForm.MAX_STEPS), context.getTransition());
            }

            super.render3D(context);
        }
        finally
        {
            context.stack.pop();
            context.light = light;
        }
    }

    @Override
    protected Texture getTexture()
    {
        Link link = this.form.media.get();

        if (link == null)
        {
            return null;
        }

        if (!ReferenceForm.isVideo(link))
        {
            return BBSModClient.getTextures().getTexture(link, this.form.linear.get() ? GL11.GL_LINEAR : GL11.GL_NEAREST);
        }

        VideoPlayer player = BBSModClient.getVideos().getPlayer(this.still ? this.previewKey : this, link);

        if (player == null)
        {
            return null;
        }

        float time = this.seconds;
        float duration = player.getDuration();

        if (this.form.loop.get() && duration > 0F)
        {
            time %= duration;

            if (time < 0F)
            {
                time += duration;
            }
        }

        Texture texture = player.getFrame(time);

        if (texture != null && this.still)
        {
            /* The preview has its frame, its decoder has nothing left to do. */
            player.stop();
        }

        return texture;
    }

    private static int clamped(int value, int min, int max)
    {
        return Math.max(min, Math.min(max, value));
    }
}
