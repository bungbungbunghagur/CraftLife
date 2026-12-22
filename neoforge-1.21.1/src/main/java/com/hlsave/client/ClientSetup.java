package com.hlsave.client;

import com.hlsave.HLSaveMod;
import com.hlsave.hev.Hev;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

import java.util.function.Supplier;

@EventBusSubscriber(modid = HLSaveMod.MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class ClientSetup {

    public static void registerConfigScreen(ModContainer container) {
        Supplier<IConfigScreenFactory> factory = () -> (modContainer, parent) -> HLConfigScreen.create(parent);
        container.registerExtensionPoint(IConfigScreenFactory.class, factory);
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(Hev::init);
    }

    @SubscribeEvent
    public static void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(HLKeys.QUICKSAVE);
        event.register(HLKeys.QUICKLOAD);
        event.register(HLKeys.MENU);
        event.register(HLKeys.INTERACT);
        event.register(HLKeys.FLASHLIGHT);
        event.register(HLKeys.OPEN_CONFIG);
    }

    private ClientSetup() {
    }
}
