package com.hlsave.client;

import com.hlsave.data.Action;
import com.hlsave.data.SlotInfo;
import com.hlsave.net.NetworkHandler;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * The save / load menu. It shows the quick save, the autosave and the named saves.
 */
public class SaveMenuScreen extends Screen {

    private static final int ROWS = 7;
    private static final int ROW_HEIGHT = 22;
    private static final int PANEL_WIDTH = 400;

    private int page;
    private EditBox nameBox;
    private String pendingName;

    public SaveMenuScreen() {
        super(Component.literal("Save / Load Game"));
    }

    public void updateSlots(List<SlotInfo> slots) {
        this.clearWidgets();
        this.init();
    }

    @Override
    protected void init() {
        List<SlotInfo> slots = ClientSaveData.slots();
        int pages = Math.max(1, (slots.size() + ROWS - 1) / ROWS);
        this.page = Math.min(this.page, pages - 1);

        int left = this.width / 2 - PANEL_WIDTH / 2;
        int top = 44;

        for (int row = 0; row < ROWS; row++) {
            int index = this.page * ROWS + row;
            if (index >= slots.size()) {
                break;
            }
            SlotInfo slot = slots.get(index);
            int y = top + row * ROW_HEIGHT;
            this.addRenderableWidget(Button.builder(Component.literal("Load"),
                            button -> NetworkHandler.sendAction(Action.LOAD, slot.id()))
                    .bounds(left + 296, y, 44, 18).build());
            if (SlotInfo.KIND_MANUAL.equals(slot.kind())) {
                this.addRenderableWidget(Button.builder(Component.literal("Del"),
                                button -> NetworkHandler.sendAction(Action.DELETE, slot.id()))
                        .bounds(left + 344, y, 44, 18).build());
            }
        }

        int bottom = this.height - 28;
        if (this.pendingName == null) {
            this.pendingName = "Save " + new SimpleDateFormat("MM-dd HH:mm", Locale.ROOT).format(new Date());
        }
        this.nameBox = new EditBox(this.font, left, bottom, 150, 20, Component.literal("Save name"));
        this.nameBox.setMaxLength(32);
        this.nameBox.setValue(this.pendingName);
        this.addRenderableWidget(this.nameBox);

        this.addRenderableWidget(Button.builder(Component.literal("New save"), button -> {
                    this.pendingName = this.nameBox.getValue();
                    NetworkHandler.sendAction(Action.SAVE, this.nameBox.getValue());
                })
                .bounds(left + 156, bottom, 78, 20).build());

        this.addRenderableWidget(Button.builder(Component.literal("Quick save"),
                        button -> NetworkHandler.sendAction(Action.QUICKSAVE, ""))
                .bounds(left + 240, bottom, 76, 20).build());

        this.addRenderableWidget(Button.builder(Component.literal("Quick load"),
                        button -> NetworkHandler.sendAction(Action.QUICKLOAD, ""))
                .bounds(left + 320, bottom, 76, 20).build());

        Button previous = Button.builder(Component.literal("<"), button -> {
            this.page = Math.max(0, this.page - 1);
            this.clearWidgets();
            this.init();
        }).bounds(left, this.height - 54, 30, 18).build();
        previous.active = this.page > 0;
        this.addRenderableWidget(previous);

        Button next = Button.builder(Component.literal(">"), button -> {
            this.page = this.page + 1;
            this.clearWidgets();
            this.init();
        }).bounds(left + 34, this.height - 54, 30, 18).build();
        next.active = this.page + 1 < pages;
        this.addRenderableWidget(next);

        this.addRenderableWidget(Button.builder(Component.literal("Done"), button -> this.onClose())
                .bounds(left + PANEL_WIDTH - 60, this.height - 54, 60, 18).build());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(this.font, this.title, this.width / 2, 16, 0xFFFFFF);

        List<SlotInfo> slots = ClientSaveData.slots();
        int left = this.width / 2 - PANEL_WIDTH / 2;
        int top = 44;
        graphics.fill(left - 6, top - 6, left + PANEL_WIDTH + 6,
                top + ROWS * ROW_HEIGHT + 2, 0xA0000000);

        if (slots.isEmpty()) {
            graphics.drawCenteredString(this.font,
                    Component.literal("No saves yet. Press F6 to quick save."),
                    this.width / 2, top + 60, 0xAAAAAA);
        }

        SimpleDateFormat format = new SimpleDateFormat("MM-dd HH:mm", Locale.ROOT);
        for (int row = 0; row < ROWS; row++) {
            int index = this.page * ROWS + row;
            if (index >= slots.size()) {
                break;
            }
            SlotInfo slot = slots.get(index);
            int y = top + row * ROW_HEIGHT + 5;
            String name = slot.name().length() > 18 ? slot.name().substring(0, 18) : slot.name();
            graphics.drawString(this.font, name, left + 4, y, 0xFFFFFF, false);
            String info = String.format(Locale.ROOT, "%s  %s  HP %.0f/%.0f  x %d z %d",
                    slot.kind(), format.format(new Date(slot.timestamp())),
                    slot.health(), slot.maxHealth(), slot.x(), slot.z());
            graphics.drawString(this.font, this.font.plainSubstrByWidth(info, 140),
                    left + 148, y, 0x9E9E9E, false);
        }

        graphics.drawString(this.font, "Page " + (this.page + 1),
                left + 70, this.height - 49, 0xAAAAAA, false);

        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return true;
    }
}
