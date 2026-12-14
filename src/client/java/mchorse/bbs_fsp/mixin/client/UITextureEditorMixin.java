package mchorse.bbs_fsp.mixin.client;

import mchorse.bbs_fsp.paint.GlowPaint;
import mchorse.bbs_mod.resources.Link;
import mchorse.bbs_mod.ui.dashboard.textures.UIPixelsEditor;
import mchorse.bbs_mod.ui.dashboard.textures.UITextureEditor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.io.File;

/** Saving a texture writes what its glowing layers show beside it (see {@link GlowPaint}). */
@Mixin(value = UITextureEditor.class, remap = false)
public class UITextureEditorMixin
{
    @Inject(method = "writeTexture", at = @At("RETURN"))
    private void bbsFsp$glowPaint(Link link, CallbackInfoReturnable<File> info)
    {
        File file = info.getReturnValue();

        if (file != null)
        {
            GlowPaint.save(link, file, ((UIPixelsEditor) (Object) this).getDocument());
        }
    }
}
