package mchorse.bbs_fsp.mixin.client;

import mchorse.bbs_mod.film.replays.Replay;
import mchorse.bbs_mod.ui.film.replays.UIReplayList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** The tail every way of adding a replay shares: rebuild the rows, select and show the newcomer. */
@Mixin(value = UIReplayList.class, remap = false)
public interface UIReplayListAccessor
{
    @Invoker("showNewReplay")
    void bbsFsp$showNewReplay(Replay replay);
}
