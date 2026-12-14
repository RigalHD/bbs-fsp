package mchorse.bbs_fsp.render;

import mchorse.bbs_mod.BBSModClient;
import mchorse.bbs_mod.film.BaseFilmController;
import mchorse.bbs_mod.film.Films;
import mchorse.bbs_mod.forms.entities.IEntity;
import mchorse.bbs_mod.ui.film.UIFilmPanel;
import mchorse.bbs_mod.utils.AABB;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.Map;

/**
 * Puts a flat picture (a graffiti, a reference) in front of or behind one model of the film, or a
 * few steps nearer or farther, without changing how it looks: the picture slides along the rays
 * of the camera and grows or shrinks by the same amount, so it covers the very same pixels on
 * screen and only its depth changes. Everything that is drawn with a depth test (models, blocks,
 * shader packs) then sorts it against the model the way the binding asks.
 *
 * <p>Steps are the "stairs" of the binding: each one is {@link #STEP} blocks farther in front of
 * (or behind) the model, so pictures bound to one model keep their order among themselves.</p>
 */
public final class DepthBinding
{
    public static final int NONE = 0;
    public static final int FRONT = 1;
    public static final int BEHIND = 2;

    /** Blocks between two steps. */
    public static final float STEP = 0.2F;

    /** Never closer to the camera than this, or the near plane cuts it off. */
    private static final float NEAREST = 0.06F;

    private DepthBinding()
    {}

    /**
     * Moves what the stack draws next to where the binding wants it. Returns whether it changed
     * the stack (the caller pushed it first).
     *
     * @param self   the entity drawing the picture, to find the film it plays in
     * @param target the id of the bound replay, empty for none
     * @param mode   {@link #NONE}, {@link #FRONT} or {@link #BEHIND}
     * @param steps  steps toward the camera (with no model) or away from the model
     */
    public static boolean apply(MatrixStack stack, IEntity self, String target, int mode, int steps, float transition)
    {
        if (mode == NONE && steps == 0)
        {
            return false;
        }

        Matrix4f toCamera = new Matrix4f().set(GraffitiRenderBridge.inverseViewRotation()).mul(GraffitiRenderBridge.modelView());
        Matrix4f position = stack.peek().getPositionMatrix();
        Vector3f origin = new Matrix4f(toCamera).mul(position).transformPosition(new Vector3f());
        Vector3f forward = new Matrix4f().set(GraffitiRenderBridge.inverseViewRotation()).transformDirection(new Vector3f(0F, 0F, -1F)).normalize();
        float depth = origin.dot(forward);

        if (depth <= NEAREST)
        {
            return false;
        }

        float wanted = depth;

        if (mode == NONE)
        {
            wanted = depth - steps * STEP;
        }
        else
        {
            float[] bounds = targetDepths(self, target, forward, transition);

            if (bounds == null)
            {
                return false;
            }

            if (mode == FRONT)
            {
                wanted = Math.min(depth, bounds[0] - STEP * (1 + Math.max(0, steps)));
            }
            else
            {
                wanted = Math.max(depth, bounds[1] + STEP * (1 + Math.max(0, steps)));
            }
        }

        wanted = Math.max(NEAREST, wanted);

        if (Math.abs(wanted - depth) < 1.0E-4F)
        {
            return false;
        }

        float scale = wanted / depth;
        Matrix4f moved = new Matrix4f(toCamera).invert().mul(new Matrix4f().scaling(scale)).mul(toCamera).mul(position);

        position.set(moved);

        return true;
    }

    /** Depths (along the camera's view) of the near and far side of a replay's hitbox, or null. */
    public static float[] targetDepths(IEntity self, String target, Vector3f forward, float transition)
    {
        IEntity entity = findReplayEntity(self, target);

        if (entity == null)
        {
            return null;
        }

        AABB box = entity.getPickingHitbox();
        Vec3d camera = GraffitiRenderBridge.cameraPosition();
        double dx = (entity.getPrevX() - entity.getX()) * (1D - transition);
        double dy = (entity.getPrevY() - entity.getY()) * (1D - transition);
        double dz = (entity.getPrevZ() - entity.getZ()) * (1D - transition);
        float cx = (float) (box.x + box.w / 2D + dx - camera.x);
        float cy = (float) (box.y + box.h / 2D + dy - camera.y);
        float cz = (float) (box.z + box.d / 2D + dz - camera.z);
        float center = cx * forward.x + cy * forward.y + cz * forward.z;
        float extent = (float) (Math.abs(forward.x) * box.w + Math.abs(forward.y) * box.h + Math.abs(forward.z) * box.d) / 2F;

        return new float[] {center - extent, center + extent};
    }

    /** The entity of a replay of the film the given entity plays in: the film editor's or one played in the world. */
    public static IEntity findReplayEntity(IEntity self, String target)
    {
        if (target == null || target.isEmpty())
        {
            return null;
        }

        UIFilmPanel panel = CanvasPlayback.getFilmPanel();
        IEntity found = panel == null || panel.getController() == null ? null : find(panel.getController().getEntities(), self, target);

        if (found != null)
        {
            return found;
        }

        Films films = BBSModClient.getFilms();

        if (films != null)
        {
            for (BaseFilmController controller : films.getControllers())
            {
                found = find(controller.getEntities(), self, target);

                if (found != null)
                {
                    return found;
                }
            }
        }

        return null;
    }

    private static IEntity find(Map<String, IEntity> entities, IEntity self, String target)
    {
        if (entities == null)
        {
            return null;
        }

        if (self != null && !entities.containsValue(self))
        {
            return null;
        }

        IEntity entity = entities.get(target);

        return entity == self ? null : entity;
    }
}
