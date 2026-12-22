package com.hlsave.client;

import com.hlsave.hev.Hev;
import com.hlsave.hev.HevCommands;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.network.chat.Component;

public final class ClientSetup implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        KeyBindingHelper.registerKeyBinding(HLKeys.QUICKSAVE);
        KeyBindingHelper.registerKeyBinding(HLKeys.QUICKLOAD);
        KeyBindingHelper.registerKeyBinding(HLKeys.MENU);
        KeyBindingHelper.registerKeyBinding(HLKeys.INTERACT);
        KeyBindingHelper.registerKeyBinding(HLKeys.FLASHLIGHT);
        KeyBindingHelper.registerKeyBinding(HLKeys.OPEN_CONFIG);
        Hev.init();
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) -> dispatcher.register(HevCommands.build(
                new HevCommands.Adapter<FabricClientCommandSource>() {
                    @Override
                    public LiteralArgumentBuilder<FabricClientCommandSource> literal(String name) {
                        return ClientCommandManager.literal(name);
                    }

                    @Override
                    public RequiredArgumentBuilder<FabricClientCommandSource, String> word(String name) {
                        return ClientCommandManager.argument(name, StringArgumentType.word());
                    }

                    @Override
                    public RequiredArgumentBuilder<FabricClientCommandSource, String> string(String name) {
                        return ClientCommandManager.argument(name, StringArgumentType.string());
                    }

                    @Override
                    public void feedback(FabricClientCommandSource source, Component message) {
                        source.sendFeedback(message);
                    }

                    @Override
                    public void openConfigScreen() {
                        HevCommands.openConfigScreen();
                    }
                })));
        ClientNet.registerReceivers();
        ClientTickEvents.END_CLIENT_TICK.register(ClientEvents::onClientTick);
        HudRenderCallback.EVENT.register((graphics, delta) -> ClientEvents.onRenderGui(graphics));
    }
}
