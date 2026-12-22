package com.hlsave;

import com.hlsave.net.NetworkHandler;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.loading.FMLEnvironment;

@Mod(HLSaveMod.MODID)
public final class HLSaveMod {

    public static final String MODID = "hlsave";

    public HLSaveMod(IEventBus modBus, ModContainer modContainer) {
        modContainer.registerConfig(ModConfig.Type.COMMON, HLConfig.SPEC);
        modBus.addListener(NetworkHandler::register);
        if (FMLEnvironment.dist == Dist.CLIENT) {
            com.hlsave.client.ClientSetup.registerConfigScreen(modContainer);
        }
    }
}
