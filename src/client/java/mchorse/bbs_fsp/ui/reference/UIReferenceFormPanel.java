package mchorse.bbs_fsp.ui.reference;

import mchorse.bbs_fsp.reference.ReferenceForm;
import mchorse.bbs_fsp.reference.ReferenceMedia;
import mchorse.bbs_fsp.ui.ReplayPicker;
import mchorse.bbs_mod.l10n.keys.IKey;
import mchorse.bbs_mod.resources.Link;
import mchorse.bbs_mod.ui.forms.editors.forms.UIForm;
import mchorse.bbs_mod.ui.forms.editors.panels.UIFormPanel;
import mchorse.bbs_mod.ui.framework.elements.buttons.UIButton;
import mchorse.bbs_mod.ui.framework.elements.buttons.UICirculate;
import mchorse.bbs_mod.ui.framework.elements.buttons.UIToggle;
import mchorse.bbs_mod.ui.framework.elements.input.UITrackpad;
import mchorse.bbs_mod.ui.framework.elements.overlay.UILabelListOverlayPanel;
import mchorse.bbs_mod.ui.framework.elements.overlay.UIOverlay;
import mchorse.bbs_mod.ui.utils.Label;
import mchorse.bbs_mod.ui.utils.UI;
import mchorse.bbs_mod.ui.utils.UIConstants;
import mchorse.bbs_mod.utils.colors.Color;
import mchorse.bbs_mod.utils.colors.Colors;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** The file a reference shows, where it stands against its model and how it plays. */
public class UIReferenceFormPanel extends UIFormPanel<ReferenceForm>
{
    private final UIButton file;
    private final UICirculate placement;
    private final UIButton target;
    private final UITrackpad steps;
    private final UITrackpad opacity;
    private final UIToggle billboard;
    private final UIToggle loop;
    private final UITrackpad videoOffset;

    public UIReferenceFormPanel(UIForm editor)
    {
        super(editor);

        this.file = new UIButton(ReferenceKeys.NO_FILE, (b) -> pickFile(b, (link) -> this.form.media.set(link)));
        this.file.tooltip(ReferenceKeys.PICK_FILE);

        UIButton folder = new UIButton(ReferenceKeys.OPEN_FOLDER, (b) -> ReferenceMedia.openFolder());

        this.placement = new UICirculate((b) -> this.form.placement.set(b.getValue()));
        this.placement.addLabel(ReferenceKeys.PLACEMENT_NONE);
        this.placement.addLabel(ReferenceKeys.PLACEMENT_FRONT);
        this.placement.addLabel(ReferenceKeys.PLACEMENT_BEHIND);
        this.placement.tooltip(ReferenceKeys.PLACEMENT_TOOLTIP);
        this.target = ReplayPicker.button(ReferenceKeys.TARGET, () -> this.form == null ? "" : this.form.target.get(),
            (id) -> this.form.target.set(id));
        this.steps = new UITrackpad((value) -> this.form.steps.set(value.intValue()));
        this.steps.integer().limit(-ReferenceForm.MAX_STEPS, ReferenceForm.MAX_STEPS);
        this.steps.tooltip(ReferenceKeys.STEPS_TOOLTIP);
        this.opacity = new UITrackpad((value) ->
        {
            Color color = this.form.color.get().copy();

            color.a = value.floatValue();
            this.form.color.set(color);
        }).limit(0, 1);
        this.billboard = new UIToggle(ReferenceKeys.BILLBOARD, (b) -> this.form.billboard.set(b.getValue()));
        this.loop = new UIToggle(ReferenceKeys.LOOP, (b) -> this.form.loop.set(b.getValue()));
        this.videoOffset = new UITrackpad((value) -> this.form.videoOffset.set(value.floatValue()));

        this.options.add(
            UI.label(ReferenceKeys.MEDIA),
            this.file,
            folder,
            UI.label(ReferenceKeys.VISIBILITY).color(Colors.LIGHTEST_GRAY),
            UI.label(ReferenceKeys.PLACEMENT).marginTop(UIConstants.SECTION_GAP),
            this.placement,
            this.target,
            UI.labelRow(ReferenceKeys.STEPS, this.steps),
            UI.labelRow(ReferenceKeys.OPACITY, this.opacity).marginTop(UIConstants.SECTION_GAP),
            this.billboard,
            this.loop,
            UI.labelRow(ReferenceKeys.VIDEO_OFFSET, this.videoOffset)
        );
    }

    /** The files of the reference folder; picking one hands it over, the first row opens the folder. */
    public static void pickFile(UIButton button, Consumer<Link> set)
    {
        List<Label<String>> labels = new ArrayList<>();

        labels.add(new Label<>(ReferenceKeys.OPEN_FOLDER, ""));

        for (Link link : ReferenceMedia.list())
        {
            labels.add(new Label<>(IKey.constant(ReferenceMedia.label(link)), link.toString()));
        }

        UIOverlay.addOverlay(button.getContext(), new UILabelListOverlayPanel(ReferenceKeys.PICK_FILE, labels, (value) ->
        {
            if (value.isEmpty())
            {
                ReferenceMedia.openFolder();
            }
            else
            {
                set.accept(Link.create(value));
                button.label = IKey.constant(ReferenceForm.fileName(Link.create(value)));
            }
        }), 280, 0.7F);
    }

    @Override
    public void startEdit(ReferenceForm form)
    {
        super.startEdit(form);

        Link media = form.media.get();

        this.file.label = media == null ? ReferenceKeys.NO_FILE : IKey.constant(ReferenceForm.fileName(media));
        this.placement.setValue(form.placement.get());
        this.target.label = IKey.constant(ReplayPicker.name(form.target.get()));
        this.steps.setValue(form.steps.get());
        this.opacity.setValue(form.color.get().a);
        this.billboard.setValue(form.billboard.get());
        this.loop.setValue(form.loop.get());
        this.videoOffset.setValue(form.videoOffset.get());
    }
}
