package com.hlsave;

import com.hlsave.item.ModItems;
import com.hlsave.net.NetworkHandler;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(HLSaveMod.MODID)
public final class HLSaveMod {

    public static final String MODID = "hlsave";

    public HLSaveMod() {
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, HLConfig.SPEC);
        NetworkHandler.register();
        ModItems.ITEMS.register(FMLJavaModLoadingContext.get().getModEventBus());
    }
}
