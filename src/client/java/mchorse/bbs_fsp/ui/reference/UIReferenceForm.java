package mchorse.bbs_fsp.ui.reference;

import mchorse.bbs_fsp.reference.ReferenceForm;
import mchorse.bbs_mod.ui.forms.editors.forms.UIForm;

public class UIReferenceForm extends UIForm<ReferenceForm>
{
    public UIReferenceForm()
    {
        super();

        this.defaultPanel = new UIReferenceFormPanel(this);

        this.registerPanel(this.defaultPanel, ReferenceKeys.TITLE, ReferenceForm.ICON);
        this.registerDefaultPanels();
    }
}
