package mchorse.bbs_fsp.mixin.world;

import mchorse.bbs_fsp.curve.FspCurves;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.SkyRendering;
import net.minecraft.client.render.state.SkyRenderState;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.world.MoonPhase;
import net.minecraft.world.dimension.DimensionType;
import org.joml.Vector4f;
import org.joml.Vector4fc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The sky channels of the curve clip in the sky of 1.21.11: the sun, the moon and the stars
 * turned along their path (or swapped, the moon where the sun stands), the moon's phase, the
 * colour of the sky and the tint of the sun and the moon. Only the picture of the sky changes:
 * the time of day, the light of the world and the mobs keep following the world's own clock.
 */
@Mixin(SkyRendering.class)
public abstract class SkyRenderingMixin
{
    @Unique
    private static final String WRITE = "Lnet/minecraft/client/gl/DynamicUniforms;write(Lorg/joml/Matrix4fc;Lorg/joml/Vector4fc;Lorg/joml/Vector3fc;Lorg/joml/Matrix4fc;)Lcom/mojang/blaze3d/buffers/GpuBufferSlice;";

    @Inject(method = "updateRenderState", at = @At("TAIL"))
    private void bbsFsp$sky(ClientWorld world, float tickProgress, Camera camera, SkyRenderState state, CallbackInfo info)
    {
        if (state.skybox != DimensionType.Skybox.OVERWORLD)
        {
            return;
        }

        float offset = FspCurves.skyAngleOffset() * (float) (Math.PI * 2D);

        state.sunAngle += offset;
        state.moonAngle += offset;
        state.starAngle += offset;

        MoonPhase[] phases = MoonPhase.values();
        int phase = FspCurves.moonPhase(state.moonPhase.getIndex());

        if (phase >= 0 && phase < phases.length)
        {
            state.moonPhase = phases[phase];
        }

        Integer sky = FspCurves.color(FspCurves.SKY_COLOR);

        if (sky != null)
        {
            state.skyColor = bbsFsp$blend(state.skyColor, sky);
        }
    }

    @ModifyArg(method = "renderSun", at = @At(value = "INVOKE", target = WRITE), index = 1)
    private Vector4fc bbsFsp$tintSun(Vector4fc color)
    {
        return bbsFsp$tint(color, FspCurves.color(FspCurves.SUN_COLOR), FspCurves.moonInsteadOfSun() ? 0F : color.w());
    }

    @ModifyArg(method = "renderMoon", at = @At(value = "INVOKE", target = WRITE), index = 1)
    private Vector4fc bbsFsp$tintMoon(Vector4fc color)
    {
        return bbsFsp$tint(color, FspCurves.color(FspCurves.MOON_COLOR), color.w());
    }

    @Unique
    private static Vector4fc bbsFsp$tint(Vector4fc color, Integer tint, float alpha)
    {
        if (tint == null)
        {
            return alpha == color.w() ? color : new Vector4f(color.x(), color.y(), color.z(), alpha);
        }

        float[] rgb = FspCurves.blend(color.x(), color.y(), color.z(), tint);

        return new Vector4f(rgb[0], rgb[1], rgb[2], alpha);
    }

    @Unique
    private static int bbsFsp$blend(int argb, int tint)
    {
        float[] rgb = FspCurves.blend(((argb >> 16) & 255) / 255F, ((argb >> 8) & 255) / 255F, (argb & 255) / 255F, tint);

        return (argb & 0xFF000000) | (Math.round(rgb[0] * 255F) << 16) | (Math.round(rgb[1] * 255F) << 8) | Math.round(rgb[2] * 255F);
    }
}
