package mchorse.bbs_fsp.curve;

import net.minecraft.client.MinecraftClient;

/**
 * Lightning of the storm channel: the sky flashes on ticks picked from the film's own tick, so a
 * film flashes at the same moments every time it plays and in the exported video.
 */
public final class FspWeather
{
    private static int lastTick = Integer.MIN_VALUE;

    private FspWeather()
    {}

    public static void tick(MinecraftClient client)
    {
        if (client.world == null)
        {
            lastTick = Integer.MIN_VALUE;

            return;
        }

        int tick = FspCurves.tick();
        float storm = FspCurves.thunder();

        if (tick != lastTick && storm > 0F && FspCurves.lightningAt(tick, storm))
        {
            client.world.setLightningTicksLeft(2);
        }

        lastTick = tick;
    }
}
