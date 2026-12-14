package mchorse.bbs_fsp.mixin.world;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import mchorse.bbs_fsp.curve.FspCurves;
import net.minecraft.client.render.WeatherRendering;
import net.minecraft.world.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Rain or snow of the curve clip's weather wherever it falls, whatever the biome would give (1.21.11). */
@Mixin(WeatherRendering.class)
public abstract class WeatherRenderingMixin
{
    @ModifyExpressionValue(method = "getPrecipitationAt", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/biome/Biome;getPrecipitation(Lnet/minecraft/util/math/BlockPos;I)Lnet/minecraft/world/biome/Biome$Precipitation;"))
    private Biome.Precipitation bbsFsp$precipitation(Biome.Precipitation precipitation)
    {
        if (FspCurves.rain() <= 0F)
        {
            return precipitation;
        }

        return FspCurves.snows() ? Biome.Precipitation.SNOW : Biome.Precipitation.RAIN;
    }
}
