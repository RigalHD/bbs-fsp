package mchorse.bbs_fsp.mixin.world;

import mchorse.bbs_fsp.curve.FspCurves;
import mchorse.bbs_mod.client.BBSRendering;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Rain and thunder of the storm, snow and blizzard channels. BBS's own "weather" channel is kept:
 * the stronger of the two wins. Off the client's thread (the integrated server) nothing changes.
 */
@Mixin(value = World.class, priority = 1100)
public abstract class WeatherWorldMixin
{
    @Inject(method = "getRainGradient", at = @At("HEAD"), cancellable = true)
    private void bbsFsp$rain(float delta, CallbackInfoReturnable<Float> info)
    {
        float rain = FspCurves.rain();

        if (rain > 0F)
        {
            Double weather = BBSRendering.getWeather();

            info.setReturnValue(Math.max(rain, weather == null ? 0F : weather.floatValue()));
        }
    }

    @Inject(method = "getThunderGradient", at = @At("HEAD"), cancellable = true)
    private void bbsFsp$thunder(float delta, CallbackInfoReturnable<Float> info)
    {
        float thunder = FspCurves.thunder();

        if (thunder > 0F)
        {
            info.setReturnValue(thunder);
        }
    }
}
