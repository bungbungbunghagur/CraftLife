package com.hlsave.server;

import com.hlsave.HLSaveMod;
import com.hlsave.data.SlotInfo;
import com.hlsave.logic.HLSaveService;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

@EventBusSubscriber(modid = HLSaveMod.MODID, bus = EventBusSubscriber.Bus.GAME)
public final class HLSaveCommand {

    @SubscribeEvent
    public static void onRegister(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("hlsave")
                .then(Commands.literal("quicksave")
                        .executes(context -> report(context, HLSaveService.quicksave(player(context)))))
                .then(Commands.literal("quickload")
                        .executes(context -> report(context, HLSaveService.quickload(player(context)))))
                .then(Commands.literal("autosave")
                        .executes(context -> {
                            HLSaveService.autosave(player(context));
                            return 1;
                        }))
                .then(Commands.literal("list")
                        .executes(context -> {
                            for (SlotInfo slot : HLSaveService.list(player(context))) {
                                context.getSource().sendSuccess(() -> Component.literal(
                                                slot.id() + "  " + slot.name() + "  " + slot.kind()
                                                        + "  " + slot.health() + "/" + slot.maxHealth()
                                                        + "  " + slot.shortDimension()
                                                        + "  x " + slot.x() + " z " + slot.z())
                                        .withStyle(ChatFormatting.GRAY), false);
                            }
                            return 1;
                        }))
                .then(Commands.literal("save")
                        .then(Commands.argument("name", StringArgumentType.greedyString())
                                .executes(context -> report(context, HLSaveService.saveSlot(
                                        player(context), StringArgumentType.getString(context, "name"))))))
                .then(Commands.literal("load")
                        .then(Commands.argument("slot", StringArgumentType.string())
                                .executes(context -> report(context, HLSaveService.loadSlot(
                                        player(context), StringArgumentType.getString(context, "slot"))))))
                .then(Commands.literal("delete")
                        .then(Commands.argument("slot", StringArgumentType.word())
                                .executes(context -> report(context, HLSaveService.deleteSlot(
                                        player(context), StringArgumentType.getString(context, "slot")))))));
    }

    private static ServerPlayer player(CommandContext<CommandSourceStack> context)
            throws CommandSyntaxException {
        return context.getSource().getPlayerOrException();
    }

    private static int report(CommandContext<CommandSourceStack> context, HLSaveService.Result result) {
        if (result.message() != null) {
            context.getSource().sendSuccess(() -> Component.literal(result.message())
                    .withStyle(result.ok() ? ChatFormatting.GRAY : ChatFormatting.RED), false);
        }
        return result.ok() ? 1 : 0;
    }

    private HLSaveCommand() {
    }
}
