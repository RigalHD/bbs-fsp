package mchorse.bbs_fsp.render;

import mchorse.bbs_fsp.BbsFspMod;
import mchorse.bbs_fsp.graffiti.GraffitiEffects;
import mchorse.bbs_fsp.graffiti.GraffitiForm;
import mchorse.bbs_fsp.graffiti.GraffitiRaster;
import mchorse.bbs_mod.client.BBSRendering;
import mchorse.bbs_mod.forms.renderers.FormRenderType;
import mchorse.bbs_mod.forms.renderers.FormRenderingContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.List;

/**
 * Glowing paint as real light, through IRLights (mod id {@code irlite}) when it is installed:
 * every lit cell of the picture registers a point light into IRLights' per-frame registry, the
 * same call its own light forms make, so the colour falls on models and blocks around the
 * graffiti under a patched shader pack. Without IRLights glowing paint is only drawn at full
 * brightness.
 *
 * <p>IRLights is never a dependency: its registry is looked up once by name, and a missing or
 * changed one turns this off instead of breaking the game.</p>
 */
public final class GraffitiLights
{
    private static final String REGISTRY = "org.qualet.irl.light.LightRegistry";
    private static final float FRONT_OFFSET = 0.05F;

    private static MethodHandle registerPoint;
    private static boolean resolved;

    private GraffitiLights()
    {}

    public static boolean isAvailable()
    {
        resolve();

        return registerPoint != null;
    }

    private static void resolve()
    {
        if (resolved)
        {
            return;
        }

        resolved = true;

        if (!FabricLoader.getInstance().isModLoaded("irlite") && !FabricLoader.getInstance().isModLoaded("irl-core"))
        {
            return;
        }

        try
        {
            Class<?> registry = Class.forName(REGISTRY);

            registerPoint = MethodHandles.publicLookup().findStatic(registry, "registerPoint", MethodType.methodType(void.class,
                double.class, double.class, double.class,
                float.class, float.class, float.class,
                float.class, float.class,
                boolean.class, boolean.class,
                float.class, float.class, float.class, float.class,
                boolean.class, long.class));
        }
        catch (ReflectiveOperationException | LinkageError e)
        {
            BbsFspMod.LOGGER.warn("IRLights is installed, but its light registry could not be found; glowing paint won't light the scene", e);
        }
    }

    public static void register(GraffitiForm form, FormRenderingContext context, List<GraffitiRaster.Light> lights,
        float halfWidth, float halfHeight)
    {
        register(form, context, context.stack.peek().getPositionMatrix(), lights, halfWidth, halfHeight);
    }

    /**
     * Registers the lights of glowing paint, placed by the given position matrix (the graffiti
     * where it stands, even when a depth binding draws it nearer or farther). Each light sends
     * out about the share of the paint it stands for, and its kind decides how: foggy light also
     * lights the air, negative light takes light away, cartoon light is hard and flat, blurring
     * light is wide and soft.
     */
    public static void register(GraffitiForm form, FormRenderingContext context, Matrix4f position, List<GraffitiRaster.Light> lights,
        float halfWidth, float halfHeight)
    {
        float intensity = GraffitiForm.clamped(form.lightIntensity);
        float radius = GraffitiForm.clamped(form.lightRadius);

        if (lights.isEmpty() || intensity <= 0F || radius <= 0F || context.isPicking() || context.ui
            || BBSRendering.isIrisShadowPass() || !(context.type == FormRenderType.ENTITY || context.type == FormRenderType.MODEL_BLOCK)
            || !isAvailable())
        {
            return;
        }

        float softness = GraffitiForm.clamped(form.lightSoftness);
        int targets = GraffitiForm.clamped(form.lightTargets);
        boolean entitiesOnly = targets == GraffitiForm.LIGHT_MODELS;
        boolean blocksOnly = targets == GraffitiForm.LIGHT_BLOCKS;
        Matrix4f world = new Matrix4f().set(GraffitiRenderBridge.inverseViewRotation())
            .mul(GraffitiRenderBridge.modelView())
            .mul(position);
        Vec3d camera = GraffitiRenderBridge.cameraPosition();
        Vector3f normal = world.transformDirection(new Vector3f(0F, 0F, 1F)).normalize();
        Vector3f toCamera = world.transformPosition(new Vector3f()).negate();

        /* The quad is double sided: light goes out of the side the camera looks at. */
        if (normal.dot(toCamera) < 0F)
        {
            normal.negate();
        }

        for (int i = 0; i < lights.size(); i++)
        {
            GraffitiRaster.Light light = lights.get(i);
            Vector3f point = world.transformPosition(new Vector3f(
                (light.u() * 2F - 1F) * halfWidth,
                (1F - light.v() * 2F) * halfHeight,
                0F)).add(normal.x * FRONT_OFFSET, normal.y * FRONT_OFFSET, normal.z * FRONT_OFFSET);
            /* A light's strength follows the share of paint it stands for, yet many small lights
             * of a fine light grid together stay about as bright as a few big ones. */
            float strength = intensity * (float) Math.sqrt(light.weight());
            float red = light.red();
            float green = light.green();
            float blue = light.blue();
            float lightRadius = radius;
            float anisotropy = 0F;
            float density = 0F;
            float bulb = softness;

            switch (light.type())
            {
                case GraffitiEffects.LIGHT_FOGGY ->
                {
                    density = 0.6F;
                    anisotropy = 0.3F;
                    lightRadius = radius * 1.25F;
                    bulb = Math.max(softness, 0.5F);
                }
                case GraffitiEffects.LIGHT_NEGATIVE -> strength = -strength;
                case GraffitiEffects.LIGHT_CARTOON ->
                {
                    red = posterize(red);
                    green = posterize(green);
                    blue = posterize(blue);
                    bulb = 0F;
                }
                case GraffitiEffects.LIGHT_BLURRING ->
                {
                    lightRadius = radius * 1.6F;
                    bulb = Math.max(softness, 1.5F);
                    strength *= 0.8F;
                }
                default ->
                {}
            }

            try
            {
                registerPoint.invoke(
                    camera.x + point.x, camera.y + point.y, camera.z + point.z,
                    red, green, blue,
                    strength, lightRadius,
                    entitiesOnly, blocksOnly,
                    anisotropy, density, 0F, bulb,
                    false, ((long) System.identityHashCode(form) << 12) | i);
            }
            catch (Throwable e)
            {
                BbsFspMod.LOGGER.warn("IRLights refused a graffiti light, glowing paint won't light the scene any more", e);
                registerPoint = null;

                return;
            }
        }
    }

    /** A colour channel cut to four flat levels, for comic-like light. */
    private static float posterize(float channel)
    {
        return Math.round(Math.max(0F, Math.min(1F, channel)) * 3F) / 3F;
    }
}
