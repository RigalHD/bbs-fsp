package mchorse.bbs_fsp.test;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.MixinEnvironment;

/**
 * With BBS_FSP_MIXIN_AUDIT=true in the environment, every mixin is applied as soon as the
 * client is up, instead of when its target class is first used. An injection point that no
 * longer matches then fails here, even when the game test never gets as far as using the class
 * (on a machine too slow to load the test world, for one).
 */
public final class MixinAudit implements ClientModInitializer
{
    private static final Logger LOGGER = LoggerFactory.getLogger("bbs_fsp mixin audit");

    @Override
    public void onInitializeClient()
    {
        if (!"true".equals(System.getenv("BBS_FSP_MIXIN_AUDIT")))
        {
            return;
        }

        ClientLifecycleEvents.CLIENT_STARTED.register((client) ->
        {
            LOGGER.info("auditing every mixin");
            MixinEnvironment.getCurrentEnvironment().audit();
            LOGGER.info("mixin audit finished");
        });
    }
}
