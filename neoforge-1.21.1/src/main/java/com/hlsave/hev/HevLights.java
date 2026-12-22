package com.hlsave.hev;

import net.minecraft.client.Minecraft;

/** Calls the LambDynamicLights integration only when the LambDynamicLights API is on the classpath. */
public final class HevLights {
    private static final boolean PRESENT = checkPresent();

    private static boolean checkPresent() {
        try {
            Class.forName("dev.lambdaurora.lambdynlights.api.behavior.DynamicLightBehavior");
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

    private HevLights() {
    }
}
