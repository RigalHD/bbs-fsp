package mchorse.bbs_fsp.ui.reference;

import mchorse.bbs_mod.l10n.L10n;
import mchorse.bbs_mod.l10n.keys.IKey;

public final class ReferenceKeys
{
    public static final IKey TITLE = L10n.lang("bbs_fsp.reference.title");
    public static final IKey ADD = L10n.lang("bbs_fsp.reference.add");
    public static final IKey PICK_FILE = L10n.lang("bbs_fsp.reference.pick_file");
    public static final IKey NO_FILE = L10n.lang("bbs_fsp.reference.no_file");
    public static final IKey OPEN_FOLDER = L10n.lang("bbs_fsp.reference.open_folder");
    public static final IKey MEDIA = L10n.lang("bbs_fsp.reference.media");
    public static final IKey VISIBILITY = L10n.lang("bbs_fsp.reference.visibility");
    public static final IKey PLACEMENT = L10n.lang("bbs_fsp.reference.placement");
    public static final IKey PLACEMENT_NONE = L10n.lang("bbs_fsp.reference.placement.none");
    public static final IKey PLACEMENT_FRONT = L10n.lang("bbs_fsp.reference.placement.front");
    public static final IKey PLACEMENT_BEHIND = L10n.lang("bbs_fsp.reference.placement.behind");
    public static final IKey PLACEMENT_TOOLTIP = L10n.lang("bbs_fsp.reference.placement.tooltip");
    public static final IKey TARGET = L10n.lang("bbs_fsp.reference.target");
    public static final IKey STEPS = L10n.lang("bbs_fsp.reference.steps");
    public static final IKey STEPS_TOOLTIP = L10n.lang("bbs_fsp.reference.steps.tooltip");
    public static final IKey OPACITY = L10n.lang("bbs_fsp.reference.opacity");
    public static final IKey BILLBOARD = L10n.lang("bbs_fsp.reference.billboard");
    public static final IKey LOOP = L10n.lang("bbs_fsp.reference.loop");
    public static final IKey VIDEO_OFFSET = L10n.lang("bbs_fsp.reference.video_offset");

    private ReferenceKeys()
    {}

    /** Readable names for {@link mchorse.bbs_fsp.reference.ReferenceForm#labels} and its tracks. */
    public static String label(String key)
    {
        return switch (key)
        {
            case "form" -> TITLE.get();
            case "steps" -> STEPS.get();
            case "video_offset" -> VIDEO_OFFSET.get();
            default -> null;
        };
    }
}
