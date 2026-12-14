package mchorse.bbs_fsp.mixin.world;

import com.mojang.blaze3d.systems.RenderSystem;
import mchorse.bbs_fsp.curve.FspCurves;
import net.minecraft.client.render.BackgroundRenderer;
import net.minecraft.client.render.Camera;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.MathHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The fog of the fog, blizzard and sandstorm channels: it comes closer the thicker the weather is
 * and takes the weather's colour, dimmed at night like the rest of the sky. Under water or in lava
 * the fog stays vanilla's.
 */
@Mixin(BackgroundRenderer.class)
public abstract class WeatherFogMixin
{
    @Shadow
    private static float red;

    @Shadow
    private static float green;

    @Shadow
    private static float blue;

    @Inject(method = "render", at = @At("TAIL"))
    private static void bbsFsp$fogColor(Camera camera, float tickDelta, ClientWorld world, int viewDistance, float skyDarkness, CallbackInfo info)
    {
        float density = FspCurves.fogDensity();

        if (density <= 0F || bbsFsp$underFluid(camera))
        {
            return;
        }

        float[] color = FspCurves.fogColor();
        float daylight = MathHelper.clamp(MathHelper.cos(world.getSkyAngle(tickDelta) * (float) (Math.PI * 2D)) * 2F + 0.5F, 0.08F, 1F);

        red = MathHelper.lerp(density, red, color[0] * daylight);
        green = MathHelper.lerp(density, green, color[1] * daylight);
        blue = MathHelper.lerp(density, blue, color[2] * daylight);
        RenderSystem.clearColor(red, green, blue, 0F);
    }

    @Inject(method = "applyFog", at = @At("TAIL"))
    private static void bbsFsp$fogDistance(Camera camera, BackgroundRenderer.FogType fogType, float viewDistance, boolean thickFog, float tickDelta, CallbackInfo info)
    {
        float density = FspCurves.fogDensity();

        if (density <= 0F || bbsFsp$underFluid(camera))
        {
            return;
        }

        float end = RenderSystem.getShaderFogEnd();
        float start = RenderSystem.getShaderFogStart();
        float thickEnd = Math.min(end, FspCurves.THICKEST_FOG + (1F - density) * viewDistance);

        RenderSystem.setShaderFogStart(MathHelper.lerp(density, start, 0F));
        RenderSystem.setShaderFogEnd(MathHelper.lerp(density, end, thickEnd));
    }

    /** In water, lava or powder snow; the enum moved between packages over these versions, its names didn't. */
    @Unique
    private static boolean bbsFsp$underFluid(Camera camera)
    {
        return !"NONE".equals(camera.getSubmersionType().name());
    }
}
