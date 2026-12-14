package mchorse.bbs_fsp.mixin.world;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import mchorse.bbs_fsp.curve.FspCurves;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The sky colour channel of the curve clip; the fog of the horizon follows the sky, as it does in vanilla. */
@Mixin(ClientWorld.class)
public abstract class ClientWorldSkyMixin
{
    @ModifyReturnValue(method = "getSkyColor", at = @At("RETURN"))
    private Vec3d bbsFsp$skyColor(Vec3d color)
    {
        Integer override = FspCurves.color(FspCurves.SKY_COLOR);

        if (override == null)
        {
            return color;
        }

        float[] rgb = FspCurves.blend((float) color.x, (float) color.y, (float) color.z, override);

        return new Vec3d(rgb[0], rgb[1], rgb[2]);
    }
}
