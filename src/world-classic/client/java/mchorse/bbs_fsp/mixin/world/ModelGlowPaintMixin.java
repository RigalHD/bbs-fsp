package mchorse.bbs_fsp.mixin.world;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import mchorse.bbs_fsp.paint.GlowPaint;
import mchorse.bbs_mod.client.BBSRendering;
import mchorse.bbs_mod.cubic.ModelInstance;
import mchorse.bbs_mod.forms.renderers.ModelFormRenderer;
import mchorse.bbs_mod.obj.shapes.ShapeKeys;
import mchorse.bbs_mod.resources.Link;
import mchorse.bbs_mod.ui.framework.elements.utils.StencilMap;
import mchorse.bbs_mod.utils.colors.Color;
import net.minecraft.client.util.math.MatrixStack;
import java.util.function.Supplier;
import net.minecraft.client.gl.ShaderProgram;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.function.Function;

/**
 * A model whose texture has glowing paint is drawn once more with only that paint, at full
 * brightness, over itself (see {@link GlowPaint}).
 */
@Mixin(value = ModelFormRenderer.class, remap = false)
public class ModelGlowPaintMixin
{
    @WrapOperation(method = "renderModel", at = @At(value = "INVOKE", target = "Lmchorse/bbs_mod/cubic/ModelInstance;render"))
    private void bbsFsp$glowPaint(ModelInstance model, MatrixStack stack, Supplier<ShaderProgram> program, Color color, int light, int overlay, StencilMap stencilMap, ShapeKeys keys, Function<String, Link> resolver, Operation<Void> original)
    {
        original.call(model, stack, program, color, light, overlay, stencilMap, keys, resolver);

        if (stencilMap != null || BBSRendering.isIrisShadowPass())
        {
            return;
        }

        Function<String, Link> glow = GlowPaint.glowResolver(model.materials, resolver);

        if (glow != null)
        {
            original.call(model, stack, program, color, GlowPaint.FULL_BRIGHT, overlay, stencilMap, keys, glow);
        }
    }
}
