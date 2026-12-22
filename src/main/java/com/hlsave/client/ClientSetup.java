package com.hlsave.client;

import com.hlsave.HLSaveMod;
import com.hlsave.hev.Hev;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = HLSaveMod.MODID, value = Dist.CLIENT,
        bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ClientSetup {

    @SubscribeEvent
    public static void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(HLKeys.QUICKSAVE);
        event.register(HLKeys.QUICKLOAD);
        event.register(HLKeys.MENU);
        event.register(HLKeys.INTERACT);
        event.register(HLKeys.FLASHLIGHT);
        event.register(HLKeys.OPEN_CONFIG);
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(Hev::init);
        ModLoadingContext.get().registerExtensionPoint(ConfigScreenHandler.ConfigScreenFactory.class,
                () -> new ConfigScreenHandler.ConfigScreenFactory((minecraft, parent) -> HLConfigScreen.create(parent)));
    }

    private ClientSetup() {
    }
}
