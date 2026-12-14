package mchorse.bbs_fsp.neoforge;

import mchorse.bbs_fsp.BbsFspClient;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

/**
 * Starts the client side of the addon right after BBS FS starts its own: BBS FS does it on the
 * first client registration event, and the addon is ordered after BBS FS, so its listener of the
 * same event runs once BBS FS is ready, the same order Fabric's client entrypoints have.
 */
final class BbsFspNeoForgeClient
{
    private static boolean initialized;

    private BbsFspNeoForgeClient()
    {}

    static void register(IEventBus modBus)
    {
        modBus.addListener((RegisterClientExtensionsEvent event) ->
        {
            if (!initialized)
            {
                initialized = true;
                new BbsFspClient().onInitializeClient();
            }
        });
    }
}
