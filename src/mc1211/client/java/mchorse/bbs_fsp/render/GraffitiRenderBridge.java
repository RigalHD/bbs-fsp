package mchorse.bbs_fsp.render;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/**
 * The world render state a graffiti needs that differs between Minecraft versions: the
 * matrices to find its quad on screen and the camera to find it in the world.
 *
 * <p>1.21.1 keeps no inverse view rotation on the render system any more; it is the camera's own.</p>
 */
public final class GraffitiRenderBridge
{
    private GraffitiRenderBridge()
    {}

    public static Matrix4f projection()
    {
        return new Matrix4f(RenderSystem.getProjectionMatrix());
    }

    public static Matrix4f modelView()
    {
        return new Matrix4f(RenderSystem.getModelViewMatrix());
    }

    public static Matrix3f inverseViewRotation()
    {
        return new Matrix3f().rotation(MinecraftClient.getInstance().gameRenderer.getCamera().getRotation());
    }

    public static Vec3d cameraPosition()
    {
        return MinecraftClient.getInstance().gameRenderer.getCamera().getPos();
    }
}
