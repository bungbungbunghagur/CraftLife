package com.hlsave.hev;

import com.hlsave.HLConfig;

/** Entry point for the HEV Suit code that was taken from the HEV Suit mod (MIT licence). */
public final class Hev {
    public static void init() {
        HevSettings.loadSettings();
        if (HLConfig.FLASHLIGHT_HL2.get()) {
            HevSettings.hl2FlashlightEnabled = true;
        }
        HevSounds.registerSounds();
    }

    private Hev() {
    }
}
