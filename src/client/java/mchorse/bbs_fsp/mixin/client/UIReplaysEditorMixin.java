package mchorse.bbs_fsp.mixin.client;

import com.llamalad7.mixinextras.sugar.Local;
import mchorse.bbs_fsp.reference.ReferenceForm;
import mchorse.bbs_fsp.reference.References;
import mchorse.bbs_fsp.ui.reference.ReferenceKeys;
import mchorse.bbs_mod.camera.Camera;
import mchorse.bbs_mod.ui.film.replays.UIReplaysEditor;
import mchorse.bbs_mod.ui.framework.UIContext;
import mchorse.bbs_mod.ui.utils.context.ContextMenuManager;
import mchorse.bbs_mod.utils.MathUtils;
import org.joml.Vector3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import java.util.function.Consumer;

/**
 * "Add reference" in the menu a right click on the scene opens, next to adding a replay there:
 * a reference picture or video stands where the scene was clicked.
 */
@Mixin(value = UIReplaysEditor.class, remap = false)
public abstract class UIReplaysEditorMixin
{
    @ModifyArg(method = "clickViewport", at = @At(value = "INVOKE",
        target = "Lmchorse/bbs_mod/ui/framework/UIContext;replaceContextMenu(Ljava/util/function/Consumer;)V"), index = 0)
    private Consumer<ContextMenuManager> bbsFsp$addReference(Consumer<ContextMenuManager> menu, @Local(argsOnly = true) UIContext context,
        @Local(ordinal = 0) Vector3d position, @Local Camera camera)
    {
        Vector3d where = new Vector3d(position);
        float yaw = MathUtils.toDeg(camera.rotation.y);

        return (manager) ->
        {
            menu.accept(manager);
            manager.action(ReferenceForm.ICON, ReferenceKeys.ADD, () -> References.add(context, where, yaw));
        };
    }
}
