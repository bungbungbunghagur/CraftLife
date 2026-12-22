package com.hlsave;

import com.hlsave.net.NetworkHandler;
import com.hlsave.server.HLSaveCommand;
import com.hlsave.server.ServerEvents;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;

public final class HLSaveMod implements ModInitializer {

    public static final String MODID = "hlsave";

    @Override
    public void onInitialize() {
        HLConfig.load();
        NetworkHandler.registerPayloads();
        ServerEvents.register();
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> HLSaveCommand.register(dispatcher));
    }
}
