package mchorse.bbs_fsp.reference;

import mchorse.bbs_mod.forms.forms.BillboardForm;
import mchorse.bbs_mod.resources.Link;
import mchorse.bbs_mod.settings.values.core.ValueLink;
import mchorse.bbs_mod.settings.values.core.ValueString;
import mchorse.bbs_mod.settings.values.numeric.ValueBoolean;
import mchorse.bbs_mod.settings.values.numeric.ValueFloat;
import mchorse.bbs_mod.settings.values.numeric.ValueInt;
import mchorse.bbs_mod.ui.utils.icons.Icon;
import mchorse.bbs_mod.ui.utils.icons.Icons;
import mchorse.bbs_mod.utils.colors.Color;

import java.util.Locale;
import java.util.Set;
import java.util.function.Function;

/**
 * A reference picture for animating: a photo, a GIF or a video from the assets' {@code reference}
 * folder standing in the scene like any replay. It is seen only while the scene's replays are
 * edited: renders, video exports and the camera editor never show it. It can be kept in front of
 * or behind one model of the film, so it covers only that model and not the rest of the scene.
 */
public class ReferenceForm extends BillboardForm
{
    public static final Icon ICON = Icons.GALLERY;
    public static final String FOLDER = "reference";

    public static final int WHERE_IT_STANDS = 0;
    public static final int FRONT = 1;
    public static final int BEHIND = 2;
    public static final int MAX_STEPS = 50;

    private static final Set<String> IMAGES = Set.of("png", "jpg", "jpeg", "gif");
    private static final Set<String> VIDEOS = Set.of("mp4", "webm", "mov", "mkv", "avi", "m4v");

    /** Readable names, provided by the client (the common side has no languages). */
    public static Function<String, String> labels = (key) -> null;

    /** The picture or video, a link into {@code assets/reference}. */
    public final ValueLink media = new ValueLink("media", null);
    /** {@link #WHERE_IT_STANDS}, {@link #FRONT} or {@link #BEHIND} the model of {@link #target}. */
    public final ValueInt placement = new ValueInt("placement", FRONT, WHERE_IT_STANDS, BEHIND);
    /** The replay (its id in the film) the reference is kept in front of or behind. */
    public final ValueString target = new ValueString("target", "");
    /** Steps of 0.2 blocks farther from the model (or toward the camera without one). */
    public final ValueInt steps = new ValueInt("steps", 0, -MAX_STEPS, MAX_STEPS);
    public final ValueBoolean loop = new ValueBoolean("loop", true);
    /** Seconds into the video at the replay's first tick. */
    public final ValueFloat videoOffset = new ValueFloat("video_offset", 0F);

    public ReferenceForm()
    {
        super();

        /* The picture comes from the reference folder, the quad's own texture would only fight it. */
        this.texture.invisible();
        this.placement.invisible();
        this.target.invisible();
        this.loop.invisible();

        /* A reference faces the camera, shows its true colours whatever the light of the scene,
         * and lets the scene show through a little. */
        this.billboard.set(true);
        this.shading.set(false);
        this.color.set(new Color(1F, 1F, 1F, 0.8F));

        this.add(this.media);
        this.add(this.placement);
        this.add(this.target);
        this.add(this.steps);
        this.add(this.loop);
        this.add(this.videoOffset);
    }

    public static boolean isVideo(Link link)
    {
        return link != null && VIDEOS.contains(extension(link));
    }

    public static boolean isMedia(Link link)
    {
        String extension = link == null ? "" : extension(link);

        return IMAGES.contains(extension) || VIDEOS.contains(extension);
    }

    private static String extension(Link link)
    {
        int dot = link.path.lastIndexOf('.');

        return dot < 0 ? "" : link.path.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    /** The file name of a reference link, without the folders. */
    public static String fileName(Link link)
    {
        int slash = link.path.lastIndexOf('/');

        return slash < 0 ? link.path : link.path.substring(slash + 1);
    }

    @Override
    public String getDefaultDisplayName()
    {
        String label = labels.apply("form");
        Link link = this.media.get();
        String name = label == null ? "reference" : label;

        return link == null ? name : name + ": " + fileName(link);
    }

    @Override
    public Icon getIcon()
    {
        return ICON;
    }
}
