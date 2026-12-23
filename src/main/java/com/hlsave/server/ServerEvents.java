package com.hlsave.server;

import com.hlsave.HLConfig;
import com.hlsave.HLSaveMod;
import com.hlsave.logic.HLSaveService;
import com.hlsave.logic.WorldSnapshot;
import com.hlsave.net.UseModes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = HLSaveMod.MODID)
public final class ServerEvents {

    private static final Map<UUID, Integer> LAST_AUTOSAVE_TICK = new HashMap<>();
    private static final Set<UUID> PENDING_AUTOSAVE = new HashSet<>();

    private static MinecraftServer server;

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        server = event.getServer();
        LAST_AUTOSAVE_TICK.clear();
        PENDING_AUTOSAVE.clear();
        ServerUseModes.clearAll();
        ServerHL1.clearAll();
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getLevel().isClientSide()) {
            return;
        }
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        int mode = ServerUseModes.get(player);
        if (mode == UseModes.PLACE) {
            event.setUseBlock(Event.Result.DENY);
        } else if (mode == UseModes.INTERACT) {
            event.setUseBlock(Event.Result.ALLOW);
            event.setUseItem(Event.Result.DENY);
        }
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        MinecraftServer running = server;
        if (running == null) {
            return;
        }
        int tick = running.getTickCount();
        WorldSnapshot.tick(running);
        Set<UUID> respawnLoaded = HLSaveService.tickPendingRespawnLoads(running);
        runPendingAutosaves(running, tick, respawnLoaded);
        for (ServerPlayer player : running.getPlayerList().getPlayers()) {
            if (player != null) {
                com.hlsave.weapon.WeaponAmmo.tickPlayer(player);
                com.hlsave.weapon.ExplosionPhysics.tickPlayer(player);
            }
        }
    }

    private static void runPendingAutosaves(MinecraftServer running, int tick, Set<UUID> skip) {
        if (PENDING_AUTOSAVE.isEmpty() || HLSaveService.isServer(running)) {
            PENDING_AUTOSAVE.clear();
            return;
        }
        Set<UUID> due = new HashSet<>(PENDING_AUTOSAVE);
        PENDING_AUTOSAVE.clear();
        int cooldown = HLConfig.AUTOSAVE_COOLDOWN_TICKS.get();
        for (UUID id : due) {
            ServerPlayer player = running.getPlayerList().getPlayer(id);
            if (player == null || skip.contains(id) || HLSaveService.isLoading(player)
                    || HLSaveService.hasPendingRespawnLoad(id)
                    || HLSaveService.isSaveOverwritten(player)
                    || player.isDeadOrDying() || player.getHealth() <= 0.0F) {
                continue;
            }
            Integer last = LAST_AUTOSAVE_TICK.get(id);
            if (last != null && tick - last < cooldown) {
                continue;
            }
            LAST_AUTOSAVE_TICK.put(id, tick);
            HLSaveService.autosave(player);
        }
    }

    @SubscribeEvent
    public static void onDimensionChange(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            if (HLConfig.AUTOSAVE_ON_DIMENSION_CHANGE.get()
                    && !HLSaveService.isServer(player.getServer())
                    && !HLSaveService.isSaveOverwritten(player)
                    && !HLSaveService.consumeDimensionAutosaveSkip(player.getUUID())
                    && !HLSaveService.hasPendingRespawnLoad(player.getUUID())) {
                // Save at the start of the new level on the next server tick, like a Half-Life level transition.
                PENDING_AUTOSAVE.add(player.getUUID());
            }
        }
    }

    /** Called by the vanilla save hook. The Half-Life autosave is made on the next server tick. */
    public static void queueVanillaAutosave(MinecraftServer running) {
        if (running == null || running.getPlayerList() == null || HLSaveService.isServer(running)) {
            return;
        }
        for (ServerPlayer player : running.getPlayerList().getPlayers()) {
            if (player != null && !HLSaveService.isLoading(player)
                    && !HLSaveService.isSaveOverwritten(player)
                    && !player.isDeadOrDying() && player.getHealth() > 0.0F) {
                PENDING_AUTOSAVE.add(player.getUUID());
            }
        }
    }

    /** Queues one autosave on first join, so a new world has a save to go back to. */
    private static void queueInitialAutosave(ServerPlayer player) {
        if (player != null && HLSaveService.needsInitialAutosave(player)) {
            PENDING_AUTOSAVE.add(player.getUUID());
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            HLSaveService.removeServerSaves(player);
            queueInitialAutosave(player);
            com.hlsave.weapon.WeaponAmmo.sync(player, true);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            UUID id = player.getUUID();
            LAST_AUTOSAVE_TICK.remove(id);
            PENDING_AUTOSAVE.remove(id);
            ServerUseModes.clear(player);
            ServerHL1.clear(player);
            com.hlsave.weapon.WeaponAmmo.onLogout(player);
            com.hlsave.weapon.ExplosionPhysics.onLogout(player);
            com.hlsave.weapon.WeaponFire.onLogout(player);
            HLSaveService.onLogout(player);
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        HLSaveService.flushAll(event.getServer());
        WorldSnapshot.clearPending();
        LAST_AUTOSAVE_TICK.clear();
        PENDING_AUTOSAVE.clear();
        ServerUseModes.clearAll();
        ServerHL1.clearAll();
        server = null;
    }
}
