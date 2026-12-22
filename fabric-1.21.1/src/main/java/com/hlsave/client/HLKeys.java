package com.hlsave.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;

public final class HLKeys {

    public static final String CATEGORY = "key.categories.hlsave";

    public static final KeyMapping QUICKSAVE = new KeyMapping(
            "key.hlsave.quicksave", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_F6, CATEGORY);

    public static final KeyMapping QUICKLOAD = new KeyMapping(
            "key.hlsave.quickload", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_F7, CATEGORY);

    public static final KeyMapping MENU = new KeyMapping(
            "key.hlsave.menu", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_F8, CATEGORY);

    public static final KeyMapping INTERACT = new KeyMapping(
            "key.hlsave.interact", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_E, "key.categories.gameplay");

    public static final KeyMapping FLASHLIGHT = new KeyMapping(
            "key.hlsave.flashlight", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_F, CATEGORY);

    public static final KeyMapping OPEN_CONFIG = new KeyMapping(
            "key.hlsave.open_config", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_J, "key.categories.hev_suit");

    private HLKeys() {
    }
}
