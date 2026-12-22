package com.hlsave.hev;

import net.minecraft.client.Minecraft;

/** Calls the RyoamicLights integration only when the RyoamicLights API is on the classpath. */
public final class HevLights {
    private static final boolean PRESENT = checkPresent();

    private static boolean checkPresent() {
        try {
            Class.forName("org.thinkingstudio.ryoamiclights.RyoamicLights");
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    public static void tick(Minecraft client) {
        if (PRESENT) {
            HevDynamicLights.tick(client);
        }
    }

    public static void reset() {
        if (PRESENT) {
            HevDynamicLights.reset();
        }
    }

    private HevLights() {
    }
}
