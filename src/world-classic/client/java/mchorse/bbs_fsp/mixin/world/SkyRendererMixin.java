package mchorse.bbs_fsp.mixin.world;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.blaze3d.systems.RenderSystem;
import mchorse.bbs_fsp.curve.FspCurves;
import net.minecraft.client.render.WorldRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The sky channels of the curve clip in the sky Minecraft draws (1.20.1 to 1.21.1): the sun and
 * the moon turned along their path (or swapped, the moon where the sun stands), the moon's phase
 * and the tint of the sun and the moon. Only the picture of the sky changes: the time of day, the
 * light of the world and the mobs keep following the world's own clock.
 */
@Mixin(WorldRenderer.class)
public abstract class SkyRendererMixin
{
    @Unique
    private static final String SKY_1204 = "renderSky(Lnet/minecraft/client/util/math/MatrixStack;Lorg/joml/Matrix4f;FLnet/minecraft/client/render/Camera;ZLjava/lang/Runnable;)V";

    @Unique
    private static final String SKY_1211 = "renderSky(Lorg/joml/Matrix4f;Lorg/joml/Matrix4f;FLnet/minecraft/client/render/Camera;ZLjava/lang/Runnable;)V";

    @Unique
    private static final String SET_TEXTURE = "Lcom/mojang/blaze3d/systems/RenderSystem;setShaderTexture(ILnet/minecraft/util/Identifier;)V";

    /* The handlers are static: Minecraft also has a static renderSky(BufferBuilder, float), and on
     * some versions the selector reaches it as well; a static handler is allowed in both, and
     * that one simply has none of the calls the handlers look for. The sky is drawn on the
     * render thread only, so one static alpha is enough. */

    /** The sky's own alpha (the rain hides the sun and the moon), kept for the moon after the sun is tinted. */
    @Unique
    private static float bbsFsp$skyAlpha = 1F;

    @ModifyExpressionValue(method = {SKY_1204, SKY_1211}, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/world/ClientWorld;getSkyAngle(F)F"), require = 1)
    private static float bbsFsp$turnSky(float angle)
    {
        return angle + FspCurves.skyAngleOffset();
    }

    @ModifyExpressionValue(method = {SKY_1204, SKY_1211}, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/world/ClientWorld;getSkyAngleRadians(F)F"), require = 1)
    private static float bbsFsp$turnSkyRadians(float angle)
    {
        return angle + FspCurves.skyAngleOffset() * (float) (Math.PI * 2D);
    }

    @ModifyExpressionValue(method = {SKY_1204, SKY_1211}, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/world/ClientWorld;getMoonPhase()I"), require = 1)
    private static int bbsFsp$moonPhase(int phase)
    {
        return FspCurves.moonPhase(phase);
    }

    @Inject(method = {SKY_1204, SKY_1211}, at = @At(value = "INVOKE", target = SET_TEXTURE, ordinal = 0, shift = At.Shift.AFTER), require = 1)
    private static void bbsFsp$tintSun(CallbackInfo info)
    {
        bbsFsp$skyAlpha = RenderSystem.getShaderColor()[3];
        bbsFsp$tint(FspCurves.color(FspCurves.SUN_COLOR), FspCurves.moonInsteadOfSun() ? 0F : bbsFsp$skyAlpha);
    }

    @Inject(method = {SKY_1204, SKY_1211}, at = @At(value = "INVOKE", target = SET_TEXTURE, ordinal = 1, shift = At.Shift.AFTER), require = 1)
    private static void bbsFsp$tintMoon(CallbackInfo info)
    {
        bbsFsp$tint(FspCurves.color(FspCurves.MOON_COLOR), bbsFsp$skyAlpha);
    }

    @Unique
    private static void bbsFsp$tint(Integer color, float alpha)
    {
        if (color == null)
        {
            RenderSystem.setShaderColor(1F, 1F, 1F, alpha);

            return;
        }

        float[] rgb = FspCurves.blend(1F, 1F, 1F, color);

        RenderSystem.setShaderColor(rgb[0], rgb[1], rgb[2], alpha);
    }
}
