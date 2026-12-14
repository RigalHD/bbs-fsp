package mchorse.bbs_fsp.mixin.client;

import mchorse.bbs_fsp.paint.GlowKeys;
import mchorse.bbs_fsp.paint.GlowPaint;
import mchorse.bbs_mod.l10n.keys.IKey;
import mchorse.bbs_mod.ui.dashboard.textures.data.TextureLayer;
import mchorse.bbs_mod.ui.dashboard.textures.layers.UILayerElement;
import mchorse.bbs_mod.ui.dashboard.textures.layers.UILayersPanel;
import mchorse.bbs_mod.ui.framework.elements.utils.UILabel;
import mchorse.bbs_mod.ui.utils.context.ContextMenuManager;
import mchorse.bbs_mod.ui.utils.icons.Icons;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A layer of the texture editor turns glowing or plain from its context menu (see {@link GlowPaint}). */
@Mixin(value = UILayerElement.class, remap = false)
public class UILayerElementMixin
{
    @Shadow
    private UILayersPanel panel;

    @Shadow
    public TextureLayer layer;

    @Shadow
    private UILabel name;

    @Inject(method = "createContextMenu", at = @At("TAIL"))
    private void bbsFsp$glowPaint(ContextMenuManager menu, CallbackInfo info)
    {
        if (this.panel.currentEditor == null)
        {
            return;
        }

        boolean glow = GlowPaint.isGlow(this.layer);

        menu.action(Icons.LIGHT, glow ? GlowKeys.MAKE_PLAIN : GlowKeys.MAKE_GLOWING, () -> this.panel.currentEditor.recordLayerChange(null, () ->
        {
            GlowPaint.setGlow(this.layer, !glow);
            this.name.label = IKey.raw(this.layer.name);
            this.panel.updateLayers();
            this.panel.currentEditor.dirty();
        }));
    }
}
