package mchorse.bbs_fsp.devtest.neoforge;

import mchorse.bbs_fsp.devtest.CanvasDevTest;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

/** The in-game checks of the 1.21.1 target, started on NeoForge (runDevtest in neoforge/). */
@Mod(value = "bbs_fsp_devtest", dist = Dist.CLIENT)
public final class BbsFspDevtestNeoForge
{
    private boolean started;

    public BbsFspDevtestNeoForge(IEventBus modBus)
    {
        modBus.addListener((RegisterClientExtensionsEvent event) ->
        {
            if (!this.started)
            {
                this.started = true;
                new CanvasDevTest().onInitializeClient();
            }
        });
    }
}
