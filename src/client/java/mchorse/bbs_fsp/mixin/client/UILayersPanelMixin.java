package mchorse.bbs_fsp.mixin.client;

import mchorse.bbs_fsp.paint.GlowKeys;
import mchorse.bbs_fsp.paint.GlowPaint;
import mchorse.bbs_mod.ui.dashboard.textures.UITextureEditor;
import mchorse.bbs_mod.ui.dashboard.textures.data.Document;
import mchorse.bbs_mod.ui.dashboard.textures.data.TextureLayer;
import mchorse.bbs_mod.ui.dashboard.textures.layers.UILayersPanel;
import mchorse.bbs_mod.ui.framework.UIContext;
import mchorse.bbs_mod.ui.utils.context.ContextMenuManager;
import mchorse.bbs_mod.ui.utils.icons.Icons;
import mchorse.bbs_mod.utils.resources.Pixels;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import java.util.function.Consumer;

/** "Add layer" in the texture editor offers a glowing layer too (see {@link GlowPaint}). */
@Mixin(value = UILayersPanel.class, remap = false)
public abstract class UILayersPanelMixin
{
    @Shadow
    public UITextureEditor currentEditor;

    @Shadow
    private Document document()
    {
        return null;
    }

    @Shadow
    public abstract void updateLayers();

    @ModifyArg(method = "openAddLayerMenu", at = @At(value = "INVOKE", target = "Lmchorse/bbs_mod/ui/framework/UIContext;replaceContextMenu(Ljava/util/function/Consumer;)V"))
    private Consumer<ContextMenuManager> bbsFsp$glowLayer(Consumer<ContextMenuManager> consumer)
    {
        return (menu) ->
        {
            consumer.accept(menu);
            menu.action(Icons.LIGHT, GlowKeys.ADD_LAYER, this::bbsFsp$addGlowLayer);
        };
    }

    @Unique
    private void bbsFsp$addGlowLayer()
    {
        Document document = this.document();

        if (document == null || this.currentEditor == null)
        {
            return;
        }

        this.currentEditor.recordLayerChange(null, () ->
        {
            Pixels pixels = Pixels.fromSize(document.width, document.height);
            TextureLayer layer = new TextureLayer(GlowPaint.MARKER + GlowKeys.LAYER_NAME.format(String.valueOf(document.layers.size() + 1)).get(), pixels);

            document.layers.add(layer);
            this.currentEditor.setActiveLayer(document.layers.size() - 1);
            this.updateLayers();
            this.currentEditor.dirty();
        });
    }
}
