package mchorse.bbs_fsp.mixin.client;

import mchorse.bbs_fsp.ui.BbsFspKeys;
import mchorse.bbs_fsp.curve.FspCurves;
import mchorse.bbs_mod.l10n.keys.IKey;
import mchorse.bbs_mod.settings.values.base.BaseValueBasic;
import mchorse.bbs_mod.ui.film.clips.UICurveClip;
import mchorse.bbs_mod.ui.framework.UIContext;
import mchorse.bbs_mod.ui.utils.Label;
import mchorse.bbs_mod.utils.keyframes.KeyframeChannel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

/**
 * Offers the addon's sky and weather channels in the curve clip's "add channel" list, next to
 * BBS's own (brightness, sun rotation, weather...). The list is built in {@code offerCurveKeys}
 * (BBS 2.6) or {@code offerCurveKeyList} (BBS 2.7).
 */
@Mixin(value = UICurveClip.class, remap = false)
public abstract class UICurveClipMixin
{
    @Unique
    private static List<String> bbsFsp$existing = Collections.emptyList();

    @Inject(method = {"offerCurveKeys", "offerCurveKeyList"}, at = @At("HEAD"), require = 1)
    private static void bbsFsp$rememberExisting(UIContext context, List<String> existing, Consumer<String> callback, CallbackInfo info)
    {
        bbsFsp$existing = existing == null ? Collections.emptyList() : existing;
    }

    @ModifyArg(method = {"offerCurveKeys", "offerCurveKeyList"}, at = @At(value = "INVOKE",
        target = "Lmchorse/bbs_mod/ui/framework/elements/overlay/UILabelListOverlayPanel;<init>(Lmchorse/bbs_mod/l10n/keys/IKey;Ljava/util/Collection;Ljava/util/function/Consumer;)V"), index = 1, require = 1)
    private static Collection<Label<String>> bbsFsp$addChannels(Collection<Label<String>> labels)
    {
        for (String channel : FspCurves.CHANNELS)
        {
            if (!bbsFsp$existing.contains(channel))
            {
                labels.add(new Label<>(BbsFspKeys.curve(channel), channel));
            }
        }

        bbsFsp$existing = Collections.emptyList();

        return labels;
    }

    /** The track of a channel of the addon is called by its name, not by its id. */
    @ModifyArg(method = "addKeyframeSheet", at = @At(value = "INVOKE",
        target = "Lmchorse/bbs_mod/ui/framework/elements/input/keyframes/UIKeyframeSheet;<init>(Ljava/lang/String;Lmchorse/bbs_mod/l10n/keys/IKey;ILmchorse/bbs_mod/utils/keyframes/KeyframeChannel;Lmchorse/bbs_mod/settings/values/base/BaseValueBasic;)V"),
        index = 1, require = 1)
    private IKey bbsFsp$channelName(String id, IKey title, int color, KeyframeChannel<?> channel, BaseValueBasic<?> property)
    {
        return FspCurves.isOwn(id) ? BbsFspKeys.curve(id) : title;
    }
}
