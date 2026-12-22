package com.hlsave.client;

import com.hlsave.data.Action;

/** Small wrapper so shared screens can send save actions on every loader. */
public final class HLActions {

    public static void send(Action action, String arg) {
        ClientNet.sendAction(action, arg);
    }

    private HLActions() {
    }
}
