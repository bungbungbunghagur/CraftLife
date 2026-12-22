package com.hlsave.client;

import com.hlsave.hev.HevEvents;
import com.hlsave.hev.HevFlashlight;
import com.hlsave.hev.HevLights;
import net.minecraft.client.Minecraft;

/**
 * Half-Life flashlight battery, same as the HEV Suit mod.
 * Battery has 100 units. While on, 1 unit drains every 24 ticks (2 minutes).
 * While off, 1 unit recharges every 4 ticks (20 seconds). Low battery is below 20 units.
 */
public final class HLFlashlight {

    private static boolean inWorld;

    public static void tick(Minecraft minecraft) {
        inWorld = true;
        HevFlashlight.tick(minecraft);
        HevLights.tick(minecraft);
    }

    public static void reset() {
        if (inWorld) {
            inWorld = false;
            HevFlashlight.resetBattery();
            HevLights.reset();
            HevEvents.resetTracking();
        }
    }

    public static boolean isOn() {
        return HevFlashlight.isOn();
    }

    public static int getBattery() {
        return HevFlashlight.getBattery();
    }

    public static boolean isLowBattery() {
        return HevFlashlight.isLowBattery();
    }

    public static float battery() {
        return HevFlashlight.getBattery();
    }

    public static float batteryFraction() {
        return HevFlashlight.getBattery() / 100.0F;
    }

    public static boolean isEmpty() {
        return HevFlashlight.getBattery() <= 0;
    }

    private HLFlashlight() {
    }
}
