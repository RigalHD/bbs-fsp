package mchorse.bbs_fsp.mixin.world;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import mchorse.bbs_fsp.curve.FspCurves;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.world.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * What falls from the sky while a weather channel of the curve clip is on: snow for snow and the
 * blizzard (in every biome, the desert included), rain for the storm.
 */
@Mixin(WorldRenderer.class)
public abstract class WeatherRendererMixin
{
    @ModifyExpressionValue(method = {"renderWeather", "tickRainSplashing"}, at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/biome/Biome;getPrecipitation(Lnet/minecraft/util/math/BlockPos;)Lnet/minecraft/world/biome/Biome$Precipitation;"), require = 1)
    private Biome.Precipitation bbsFsp$precipitation(Biome.Precipitation precipitation)
    {
        if (FspCurves.rain() <= 0F)
        {
            return precipitation;
        }

        return FspCurves.snows() ? Biome.Precipitation.SNOW : Biome.Precipitation.RAIN;
    }
}
