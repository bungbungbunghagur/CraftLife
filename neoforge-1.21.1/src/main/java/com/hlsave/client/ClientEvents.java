package com.hlsave.client;

import com.hlsave.HLSaveMod;
import com.hlsave.data.Action;
import com.hlsave.hev.HevCommands;
import com.hlsave.hev.HevEvents;
import com.hlsave.hev.HevHud;
import com.hlsave.movement.HL1Movement;
import com.hlsave.net.NetworkHandler;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

@EventBusSubscriber(modid = HLSaveMod.MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.GAME)
public final class ClientEvents {

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        HLControls.applyDefaultsOnce(minecraft);
        if (minecraft.player == null) {
            HL1Movement.reset();
            HLFlashlight.reset();
            com.hlsave.weapon.WeaponClient.reset();
            return;
        }
        HevEvents.tick(minecraft);
        HevHud.tick(minecraft);
        if (minecraft.player.isDeadOrDying()) {
            HL1Movement.reset();
            if (!(minecraft.screen instanceof HLDeathScreen)) {
                minecraft.setScreen(new HLDeathScreen());
            }
            return;
        }
        if (minecraft.screen instanceof HLDeathScreen) {
            minecraft.setScreen(null);
        }
        HLFlashlight.tick(minecraft);
        com.hlsave.weapon.WeaponClient.tick(minecraft);
        while (HLKeys.QUICKSAVE.consumeClick()) {
            NetworkHandler.sendAction(Action.QUICKSAVE, "");
        }
        while (HLKeys.QUICKLOAD.consumeClick()) {
            NetworkHandler.sendAction(Action.QUICKLOAD, "");
        }
        while (HLKeys.MENU.consumeClick()) {
            if (minecraft.screen == null) {
                NetworkHandler.sendAction(Action.LIST, "");
            }
        }
        while (HLKeys.INTERACT.consumeClick()) {
            if (minecraft.screen == null) {
                HLControls.startInteract(minecraft);
            }
        }
    }

    @SubscribeEvent
    public static void onRegisterClientCommands(RegisterClientCommandsEvent event) {
        event.getDispatcher().register(HevCommands.build(new HevCommands.Adapter<CommandSourceStack>() {
            @Override
            public LiteralArgumentBuilder<CommandSourceStack> literal(String name) {
                return Commands.literal(name);
            }

            @Override
            public RequiredArgumentBuilder<CommandSourceStack, String> word(String name) {
                return Commands.argument(name, StringArgumentType.word());
            }

            @Override
            public RequiredArgumentBuilder<CommandSourceStack, String> string(String name) {
                return Commands.argument(name, StringArgumentType.string());
            }

            @Override
            public void feedback(CommandSourceStack source, Component message) {
                source.sendSuccess(() -> message, false);
            }

            @Override
            public void openConfigScreen() {
                HevCommands.openConfigScreen();
            }
        }));
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (!event.getLevel().isClientSide()) {
            return;
        }
        if (HLControls.isPlaceMode()) {
            event.setUseBlock(TriState.FALSE);
        } else if (HLControls.isInteractMode()) {
            event.setUseBlock(TriState.TRUE);
            event.setUseItem(TriState.FALSE);
        }
    }

    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Post event) {
        HLHud.render(event.getGuiGraphics(), Minecraft.getInstance());
    }

    @SubscribeEvent
    public static void onRenderGuiLayerPre(RenderGuiLayerEvent.Pre event) {
        if (VanillaGuiLayers.FOOD_LEVEL.equals(event.getName())
                || VanillaGuiLayers.PLAYER_HEALTH.equals(event.getName())
                || VanillaGuiLayers.ARMOR_LEVEL.equals(event.getName())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        event.setRoll(HL1Movement.getRoll());
    }

    private ClientEvents() {
    }
}
