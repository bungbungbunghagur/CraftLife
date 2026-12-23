package com.hlsave.weapon;

import com.hlsave.client.ClientNet;
import com.hlsave.net.NetworkHandler;
import net.minecraft.server.level.ServerPlayer;

public final class WeaponNet {

    public static void sendFire(int mode) {
        ClientNet.sendFire(mode);
    }

    public static void sendAmmo(ServerPlayer player, int arrows, int rockets) {
        NetworkHandler.sendAmmo(player, arrows, rockets);
    }

    private WeaponNet() {
    }
}
