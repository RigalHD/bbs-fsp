package mchorse.bbs_fsp.mixin.client;

import mchorse.bbs_fsp.curve.FspCurves;
import mchorse.bbs_mod.camera.clips.misc.CurveClip;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The colours of the sky, the sun and the moon are colour channels of the curve clip, like BBS's chroma sky colour. */
@Mixin(value = CurveClip.class, remap = false)
public abstract class CurveClipMixin
{
    @Inject(method = "isColorChannelId", at = @At("HEAD"), cancellable = true)
    private static void bbsFsp$colorChannels(String id, CallbackInfoReturnable<Boolean> info)
    {
        if (FspCurves.isColor(id))
        {
            info.setReturnValue(true);
        }
    }
}
