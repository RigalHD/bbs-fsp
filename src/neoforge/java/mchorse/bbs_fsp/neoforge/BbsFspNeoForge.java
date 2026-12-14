package mchorse.bbs_fsp.neoforge;

import mchorse.bbs_fsp.BbsFspMod;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

/**
 * The addon on NeoForge. BBS FS finds the addon itself through the mod properties in
 * neoforge.mods.toml ({@code bbs-addon}, {@code bbs-client-addon}); what Fabric starts through
 * the {@code client} entrypoint starts here.
 */
@Mod(BbsFspMod.MOD_ID)
public final class BbsFspNeoForge
{
    public BbsFspNeoForge(IEventBus modBus, Dist dist)
    {
        if (dist.isClient())
        {
            BbsFspNeoForgeClient.register(modBus);
        }
    }
}
