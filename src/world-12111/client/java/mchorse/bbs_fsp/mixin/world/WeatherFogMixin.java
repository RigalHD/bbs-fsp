package mchorse.bbs_fsp.mixin.world;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import mchorse.bbs_fsp.curve.FspCurves;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.render.fog.AtmosphericFogModifier;
import net.minecraft.client.render.fog.FogData;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.attribute.EnvironmentAttributes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The fog of the fog, blizzard and sandstorm channels in 1.21.11: it comes closer the thicker the
 * weather is and takes the weather's colour, dimmed at night like the rest of the sky. The sky
 * colour channel tints the horizon too, as the sky does in vanilla. Only the open air's fog
 * changes: under water, in lava or in powder snow vanilla's other fogs take over.
 */
@Mixin(AtmosphericFogModifier.class)
public abstract class WeatherFogMixin
{
    @ModifyReturnValue(method = "getFogColor", at = @At("RETURN"))
    private int bbsFsp$fogColor(int color, ClientWorld world, Camera camera, int viewDistance, float tickProgress)
    {
        Integer sky = FspCurves.color(FspCurves.SKY_COLOR);
        float density = FspCurves.fogDensity();

        if (sky == null && density <= 0F)
        {
            return color;
        }

        float red = ((color >> 16) & 255) / 255F;
        float green = ((color >> 8) & 255) / 255F;
        float blue = (color & 255) / 255F;

        if (sky != null)
        {
            float[] rgb = FspCurves.blend(red, green, blue, sky);

            red = rgb[0];
            green = rgb[1];
            blue = rgb[2];
        }

        if (density > 0F)
        {
            float[] fog = FspCurves.fogColor();
            float sun = camera.getEnvironmentAttributeInterpolator().get(EnvironmentAttributes.SUN_ANGLE_VISUAL, tickProgress) * (float) (Math.PI / 180D);
            float daylight = MathHelper.clamp(MathHelper.cos(sun) * 2F + 0.5F, 0.08F, 1F);

            red = MathHelper.lerp(density, red, fog[0] * daylight);
            green = MathHelper.lerp(density, green, fog[1] * daylight);
            blue = MathHelper.lerp(density, blue, fog[2] * daylight);
        }

        return (color & 0xFF000000) | (bbsFsp$channel(red) << 16) | (bbsFsp$channel(green) << 8) | bbsFsp$channel(blue);
    }

    @Inject(method = "applyStartEndModifier", at = @At("TAIL"))
    private void bbsFsp$fogDistance(FogData data, Camera camera, ClientWorld world, float viewDistance, RenderTickCounter counter, CallbackInfo info)
    {
        float density = FspCurves.fogDensity();

        if (density <= 0F)
        {
            return;
        }

        float thickEnd = Math.min(data.environmentalEnd, FspCurves.THICKEST_FOG + (1F - density) * viewDistance);

        data.environmentalStart = MathHelper.lerp(density, data.environmentalStart, 0F);
        data.environmentalEnd = MathHelper.lerp(density, data.environmentalEnd, thickEnd);
        data.skyEnd = MathHelper.lerp(density, data.skyEnd, Math.min(data.skyEnd, thickEnd));
        data.cloudEnd = MathHelper.lerp(density, data.cloudEnd, Math.min(data.cloudEnd, thickEnd));
    }

    @Unique
    private static int bbsFsp$channel(float value)
    {
        return Math.round(MathHelper.clamp(value, 0F, 1F) * 255F);
    }
}
