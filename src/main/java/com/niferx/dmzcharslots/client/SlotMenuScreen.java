package com.niferx.dmzcharslots.client;

import com.niferx.dmzcharslots.DmzCharSlotsMod;
import com.niferx.dmzcharslots.SlotSummary;
import com.niferx.dmzcharslots.network.C2SSlotAction;
import com.niferx.dmzcharslots.network.ModNetwork;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

import java.util.List;

public class SlotMenuScreen extends Screen {
    private static final int PANEL_WIDTH = 340;
    private static final int ROW_HEIGHT = 28;

    private final List<SlotSummary> slots;
    private int selected;
    private int scroll;
    private boolean confirmErase;
    private Button wakeButton;
    private Button createButton;
    private Button eraseButton;

    public SlotMenuScreen(List<SlotSummary> slots) {
        super(Component.translatable("dmzcharslots.screen.title"));
        this.slots = List.copyOf(slots);
        this.selected = 0;
        for (int i = 0; i < this.slots.size(); i++) {
            if (this.slots.get(i).active()) {
                this.selected = i;
                break;
            }
        }
    }

    @Override
    protected void init() {
        int left = panelLeft();
        int bottom = panelTop() + panelHeight() - 28;
        wakeButton = addRenderableWidget(Button.builder(Component.translatable("dmzcharslots.screen.play"), button -> wake())
                .bounds(left + 12, bottom, 74, 20)
                .build());
        createButton = addRenderableWidget(Button.builder(Component.translatable("dmzcharslots.screen.create"), button -> {
                    minecraft.setScreen(null);
                    ModNetwork.sendAction(0, C2SSlotAction.CREATE);
                })
                .bounds(left + 92, bottom, 74, 20)
                .build());
        eraseButton = addRenderableWidget(Button.builder(eraseLabel(), button -> erase())
                .bounds(left + 172, bottom, 74, 20)
                .build());
        addRenderableWidget(Button.builder(Component.translatable("dmzcharslots.screen.close"), button -> onClose())
                .bounds(left + 252, bottom, 74, 20)
                .build());
        scroll = Mth.clamp(scroll, 0, maxScroll());
        refreshButtons();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        int left = panelLeft();
        int top = panelTop();
        int height = panelHeight();
        graphics.fill(left - 4, top - 4, left + PANEL_WIDTH + 4, top + height + 4, 0xFF6A3A12);
        graphics.fill(left, top, left + PANEL_WIDTH, top + height, 0xF0120C18);
        graphics.fill(left, top, left + PANEL_WIDTH, top + 3, 0xFFD4A24A);

        graphics.drawCenteredString(font, title, left + PANEL_WIDTH / 2, top + 10, 0xFFF2D48A);
        graphics.drawCenteredString(font, Component.translatable("dmzcharslots.screen.hint"), left + PANEL_WIDTH / 2, top + 24, 0xFFC8B7D4);

        int listTop = listTop();
        int listBottom = listBottom();
        graphics.enableScissor(left + 12, listTop, left + PANEL_WIDTH - 12, listBottom);
        for (int i = 0; i < slots.size(); i++) {
            int y = listTop - scroll + i * ROW_HEIGHT;
            if (y + ROW_HEIGHT - 4 < listTop || y > listBottom) {
                continue;
            }
            SlotSummary slot = slots.get(i);
            boolean hovered = mouseX >= left + 12 && mouseX < left + PANEL_WIDTH - 12
                    && mouseY >= y && mouseY < y + ROW_HEIGHT - 4
                    && mouseY >= listTop && mouseY < listBottom;
            int color = i == selected ? 0xFF3A2458 : hovered ? 0xFF2A183C : 0xFF1A1028;
            graphics.fill(left + 12, y, left + PANEL_WIDTH - 12, y + ROW_HEIGHT - 4, color);
            if (slot.active()) {
                graphics.fill(left + 12, y, left + 15, y + ROW_HEIGHT - 4, 0xFFD4A24A);
            }
            graphics.drawString(font, Component.translatable("dmzcharslots.screen.slot", i + 1), left + 22, y + 4, 0xFFF6E7C1);
            graphics.drawString(font, describe(slot), left + 22, y + 14, slot.created() ? 0xFFD8D0E4 : 0xFF8E8498);
            if (slot.active()) {
                String mark = I18n.get("dmzcharslots.screen.active");
                graphics.drawString(font, mark, left + PANEL_WIDTH - 24 - font.width(mark), y + 8, 0xFFD4A24A);
            }
        }
        graphics.disableScissor();
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int left = panelLeft();
        int listTop = listTop();
        int listBottom = listBottom();
        for (int i = 0; i < slots.size(); i++) {
            int y = listTop - scroll + i * ROW_HEIGHT;
            if (mouseX >= left + 12 && mouseX < left + PANEL_WIDTH - 12
                    && mouseY >= y && mouseY < y + ROW_HEIGHT - 4
                    && mouseY >= listTop && mouseY < listBottom) {
                if (selected != i) {
                    confirmErase = false;
                    eraseButton.setMessage(eraseLabel());
                }
                selected = i;
                refreshButtons();
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        int next = Mth.clamp(scroll - (int) Math.signum(delta) * ROW_HEIGHT, 0, maxScroll());
        if (next == scroll) {
            return super.mouseScrolled(mouseX, mouseY, delta);
        }
        scroll = next;
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private void wake() {
        SlotSummary slot = slots.get(selected);
        if (slot.active()) {
            return;
        }
        minecraft.setScreen(null);
        ModNetwork.sendAction(slot.id(), C2SSlotAction.WAKE);
    }

    private void erase() {
        SlotSummary slot = slots.get(selected);
        if (slot.active() || slots.size() <= 1) {
            return;
        }
        if (!confirmErase) {
            confirmErase = true;
            eraseButton.setMessage(Component.translatable("dmzcharslots.screen.delete_confirm"));
            return;
        }
        ModNetwork.sendAction(slot.id(), C2SSlotAction.ERASE);
    }

    private void refreshButtons() {
        SlotSummary slot = slots.get(selected);
        wakeButton.active = !slot.active();
        createButton.active = slots.size() < DmzCharSlotsMod.MAX_SLOTS;
        eraseButton.active = !slot.active() && slots.size() > 1;
    }

    private Component eraseLabel() {
        return Component.translatable("dmzcharslots.screen.delete");
    }

    private Component describe(SlotSummary slot) {
        if (!slot.created() || slot.race().isBlank()) {
            return Component.translatable("dmzcharslots.screen.empty");
        }
        Component race = raceName(slot.race());
        return Component.translatable("dmzcharslots.screen.level", slot.level()).append("  ").append(race);
    }

    private static Component raceName(String race) {
        String ours = "dmzcharslots.race." + race;
        if (I18n.exists(ours)) {
            return Component.translatable(ours);
        }
        String vanilla = "race.dragonminez." + race;
        if (I18n.exists(vanilla)) {
            return Component.translatable(vanilla);
        }
        return Component.literal(race);
    }

    private int panelLeft() {
        return (width - PANEL_WIDTH) / 2;
    }

    private int panelTop() {
        return Mth.clamp((height - panelHeight()) / 2, 12, 80);
    }

    private int panelHeight() {
        int natural = 44 + slots.size() * ROW_HEIGHT + 40;
        return Math.min(natural, Math.max(168, this.height - 24));
    }

    private int listTop() {
        return panelTop() + 44;
    }

    private int listBottom() {
        return panelTop() + panelHeight() - 36;
    }

    private int maxScroll() {
        return Math.max(0, slots.size() * ROW_HEIGHT - (listBottom() - listTop()));
    }
}
