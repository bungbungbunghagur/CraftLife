package com.hlsave.client;

import com.hlsave.data.Action;
import com.hlsave.net.NetworkHandler;

/** Small wrapper so shared screens can send save actions on every loader. */
public final class HLActions {

    public static void send(Action action, String arg) {
        NetworkHandler.sendAction(action, arg);
    }

    private HLActions() {
    }
}
