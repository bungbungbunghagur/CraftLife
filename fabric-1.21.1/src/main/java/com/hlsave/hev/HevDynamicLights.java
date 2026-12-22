package com.hlsave.hev;

import dev.lambdaurora.lambdynlights.api.DynamicLightsContext;
import dev.lambdaurora.lambdynlights.api.DynamicLightsInitializer;
import dev.lambdaurora.lambdynlights.api.behavior.DynamicLightBehavior;
import dev.lambdaurora.lambdynlights.api.behavior.DynamicLightBehaviorManager;
import dev.lambdaurora.lambdynlights.api.item.ItemLightSourceManager;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;

/**
 * Flashlight light for the LambDynamicLights mod, ported from the HEV Suit mod.
 * HL2 mode uses a cone light that follows the view. HL1 mode uses a point light at the
 * block the player looks at.
 */
public class HevDynamicLights implements DynamicLightsInitializer {
    private static DynamicLightBehaviorManager manager;
    private static FlashlightPointLight pointLight;
    private static FlashlightConeLight coneLight;
    private static Player coneLightOwner;
    private static DynamicLightBehavior activeLight;

    @Override
    public void onInitializeDynamicLights(ItemLightSourceManager itemLightSources) {
    }

    @Override
    public void onInitializeDynamicLights(DynamicLightsContext context) {
        manager = context.dynamicLightBehaviorManager();
    }

    public static void tick(Minecraft client) {
        if (manager == null) {
            return;
        }
        Player player = client.player;
        boolean hl2Mode = HevSettings.hl2FlashlightEnabled;
        boolean flashlightOn = HevFlashlight.isOn() && player != null;
        DynamicLightBehavior wanted = null;
        if (flashlightOn && hl2Mode) {
            if (coneLight == null || coneLightOwner != player) {
                coneLight = new FlashlightConeLight(player);
                coneLightOwner = player;
            }
            wanted = coneLight;
        } else if (flashlightOn) {
            BlockPos target = HevFlashlight.getTargetPos();
            if (target != null) {
                if (pointLight == null) {
                    pointLight = new FlashlightPointLight(target);
                } else {
                    pointLight.setPosition(target);
                }
                wanted = pointLight;
            }
        }
        if (wanted != activeLight) {
            if (activeLight != null) {
                manager.remove(activeLight);
            }
            if (wanted != null) {
                manager.add(wanted);
            }
            activeLight = wanted;
        }
    }
}
