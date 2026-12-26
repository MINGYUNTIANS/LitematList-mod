package com.litematlist.gui.stocking;

import com.litematlist.gui.MaterialDataStore;
import com.litematlist.stocking.StockingManager;
import com.litematlist.stocking.StockingRegion;
import com.litematlist.util.I18n;
//#if MC < 12001
//$$ import com.mojang.blaze3d.vertex.PoseStack;
//#endif

import fi.dy.masa.malilib.config.options.ConfigHotkey;
import fi.dy.masa.malilib.gui.GuiBase;
import fi.dy.masa.malilib.gui.Message;
import fi.dy.masa.malilib.gui.button.ButtonGeneric;
import fi.dy.masa.malilib.gui.button.IButtonActionListener;
import fi.dy.masa.malilib.hotkeys.KeybindSettings;
//#if MC >= 260102
//$$ import fi.dy.masa.malilib.render.GuiContext;
//#endif
import fi.dy.masa.malilib.util.InfoUtils;

import net.minecraft.client.Minecraft;
//#if MC >= 12001 && MC < 260102
import net.minecraft.client.gui.GuiGraphics;
//#elseif MC >= 260102
//$$ import net.minecraft.client.gui.GuiGraphicsExtractor;
//#endif
//#if MC >= 12110
import net.minecraft.client.input.KeyEvent;
//#endif

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

//#if MC < 260102
/**
 * 备货区域设置：只保留“快捷打开此材料列表”快捷键（上传按钮已移除）。
 */
//#else
//$$ /**
 //$$ * 备货区域设置：只保留“快捷打开此材料列表”快捷键。
 //$$ */
//#endif
public class StockingConfigScreen extends GuiBase {

    private final GuiBase parent;
    private final StockingRegion region;
    private boolean listening = false;
    private final List<Integer> pressedKeys = new ArrayList<>();
    private final Set<Integer> heldKeys = new LinkedHashSet<>();

    private String labelText = "";
    private int labelX, labelY;
    private int setBtnX, setBtnY, setBtnW, setBtnH;

    public StockingConfigScreen(GuiBase parent, StockingRegion region) {
        super();
        this.parent = parent;
        this.region = region;
        this.title = I18n.tr("litematlist.title.stocking_config", region.name);
    }

    @Override
    public void initGui() {
        super.initGui();

        String label = I18n.tr("litematlist.config.quick_open");
        this.labelText = label;
        String hotkeyLabel =
                listening ? I18n.tr("litematlist.config.press_key") : getHotkeyDisplay();
        int labelW = this.font.width(label);
        int hotkeyW = Math.max(80, this.font.width(hotkeyLabel) + 16);
        int resetW = 60;
        int gap = 8;
        int totalW = labelW + gap + hotkeyW + 5 + resetW;
        int startX = (this.width - totalW) / 2;
        int rowY = 70;

        this.labelX = startX;
        this.labelY = rowY + 6;
        this.setBtnX = startX + labelW + gap;
        this.setBtnY = rowY;
        this.setBtnW = hotkeyW;
        this.setBtnH = 20;

        ButtonGeneric setBtn =
                new ButtonGeneric(this.setBtnX, this.setBtnY, hotkeyW, 20, hotkeyLabel);
        setBtn.setRenderDefaultBackground(true);
        this.addButton(
                setBtn,
                (IButtonActionListener)
                        (b, mb) -> {
                            this.listening = !this.listening;
                            if (this.listening) {
                                this.pressedKeys.clear();
                                this.heldKeys.clear();
                            }
                            initGui();
                        });

        int resetX = this.setBtnX + hotkeyW + 5;
        ButtonGeneric resetBtn =
                new ButtonGeneric(resetX, rowY, resetW, 20, I18n.tr("litematlist.button.reset"));
        resetBtn.setRenderDefaultBackground(true);
        this.addButton(
                resetBtn,
                (IButtonActionListener)
                        (b, mb) -> {
                            this.region.hotkey = "";
                            StockingManager.clearHotkeyCache();
                            StockingManager.save();
                            initGui();
                        });

        ButtonGeneric backBtn =
                new ButtonGeneric(
                        this.width / 2 - 60,
                        this.height - 38,
                        120,
                        20,
                        I18n.tr("litematlist.button.back"));
        backBtn.setRenderDefaultBackground(true);
        this.addButton(
                backBtn,
//#if MC < 260102
                (IButtonActionListener) (b, mb) -> Minecraft.getInstance().setScreen(parent));
//#else
                //$$ (IButtonActionListener)
                        //$$ (b, mb) -> Minecraft.getInstance().setScreenAndShow(parent));
//#endif

        String uploadLabel = I18n.tr("litematlist.button.upload_to_existing");
        int uploadW = Math.max(160, this.font.width(uploadLabel) + 16);
        ButtonGeneric uploadBtn =
                new ButtonGeneric(this.width / 2 - uploadW / 2, 100, uploadW, 20, uploadLabel);
        uploadBtn.setRenderDefaultBackground(true);
        boolean alreadyUploaded = region.id.equals(MaterialDataStore.existingUploadedRegionId);
        uploadBtn.setEnabled(!alreadyUploaded);
        this.addButton(
                uploadBtn,
                (IButtonActionListener)
                        (b, mb) -> {
                            StockingManager.uploadToExisting(region);
                            InfoUtils.showGuiOrInGameMessage(
                                    Message.MessageType.SUCCESS,
                                    I18n.tr(
                                            "litematlist.message.existing_upload_success",
                                            region.name));
                            initGui();
                        });
    }

    private String getHotkeyDisplay() {
        if (region.hotkey == null || region.hotkey.isEmpty()) {
            return I18n.tr("litematlist.config.no_hotkey");
        }
        try {
            ConfigHotkey hk =
                    new ConfigHotkey(
//#if MC >= 12101
                            "stocking_hotkey", region.hotkey, KeybindSettings.RELEASE_EXCLUSIVE);
//#else
                            //$$ "stocking_hotkey",
                            //$$ region.hotkey,
                            //$$ KeybindSettings.RELEASE_EXCLUSIVE,
                            //$$ "");
//#endif
            String s = hk.getKeybind().getKeysDisplayString();
            return (s == null || s.isEmpty()) ? region.hotkey : s;
        } catch (Exception e) {
            return region.hotkey;
        }
    }

    private void cancelRecording() {
        this.listening = false;
        this.pressedKeys.clear();
        this.heldKeys.clear();
        initGui();
    }

    private void finishRecording() {
        if (!this.pressedKeys.isEmpty()) {
            ConfigHotkey tmp =
//#if MC >= 12101
                    new ConfigHotkey("stocking_hotkey", "", KeybindSettings.RELEASE_EXCLUSIVE);
//#else
                    //$$ new ConfigHotkey("stocking_hotkey", "", KeybindSettings.RELEASE_EXCLUSIVE, "");
//#endif
            for (int key : this.pressedKeys) {
                tmp.getKeybind().addKey(key);
            }
            this.region.hotkey = tmp.getStringValue();
            StockingManager.clearHotkeyCache();
            StockingManager.save();
        }
        this.listening = false;
        this.pressedKeys.clear();
        this.heldKeys.clear();
        initGui();
    }

    @Override
//#if MC >= 12110 && MC < 260102
    public boolean keyPressed(KeyEvent keyInput) {
        int key = keyInput.key();
//#elseif MC < 12110
    //$$ public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        //$$ int key = keyCode;
//#else
    //$$ public boolean keyPressed(KeyEvent event) {
        //$$ int key = event.key();
//#endif
        if (this.listening) {
//#if MC < 260300
            if (key == 256) {
//#else
            //$$ if (key == 41) { // ESC（26.3 SDL scancode）：取消录制
//#endif
                cancelRecording();
                return true;
            }
            if (!this.pressedKeys.contains(key)) {
                this.pressedKeys.add(key);
            }
            this.heldKeys.add(key);
            return true;
        }
//#if MC < 260300
        if (key == 256) {
//#endif
//#if MC < 260102
            Minecraft.getInstance().setScreen(parent);
//#elseif MC >= 260300
        //$$ if (key == 41) { // ESC（26.3 SDL scancode）：返回上一级菜单
//#endif
//#if MC >= 260102
            //$$ Minecraft.getInstance().setScreenAndShow(parent);
//#endif
            return true;
        }
//#if MC >= 12110 && MC < 260102
        return super.keyPressed(keyInput);
    }

    @Override
    public boolean keyReleased(KeyEvent keyInput) {
        int key = keyInput.key();
//#elseif MC < 12110
        //$$ return super.keyPressed(keyCode, scanCode, modifiers);
    //$$ }
//$$
    //$$ @Override
    //$$ public boolean keyReleased(int keyCode, int scanCode, int modifiers) {
        //$$ int key = keyCode;
//#else
        //$$ return super.keyPressed(event);
    //$$ }
//$$
    //$$ @Override
    //$$ public boolean keyReleased(KeyEvent event) {
        //$$ int key = event.key();
//#endif
        if (this.listening) {
            this.heldKeys.remove(Integer.valueOf(key));
            if (this.heldKeys.isEmpty()) {
                finishRecording();
            }
            return true;
        }
//#if MC < 12110
        //$$ return super.keyReleased(keyCode, scanCode, modifiers);
    //$$ }
//$$
    //$$ @Override
//#endif
//#if MC >= 12110 && MC < 260102
        return super.keyReleased(keyInput);
    }

    @Override
//#elseif MC < 12001
    //$$ public void render(PoseStack matrices, int mouseX, int mouseY, float partialTicks) {
        //$$ this.renderBackground(matrices);
        //$$ super.render(matrices, mouseX, mouseY, partialTicks);
        //$$ this.font.draw(matrices, this.labelText, this.labelX, this.labelY, 0xFFFFFFFF);
//#endif
//#if MC >= 12001 && MC < 260102
    public void render(GuiGraphics drawContext, int mouseX, int mouseY, float partialTicks) {
//#endif
//#if MC >= 12101 && MC < 260102
        this.renderBackground(drawContext, mouseX, mouseY, partialTicks);
//#elseif MC == 12001
        //$$ this.renderBackground(drawContext);
//#endif
//#if MC >= 12001 && MC < 260102
        super.render(drawContext, mouseX, mouseY, partialTicks);
        drawContext.drawString(
                this.font, this.labelText, this.labelX, this.labelY, 0xFFFFFFFF, false);
//#elseif MC >= 260102
        //$$ return super.keyReleased(event);
    //$$ }
//$$
    //$$ @Override
//#endif
//#if MC >= 260102 && MC < 260400
    //$$ public void extractRenderState(
            //$$ GuiGraphicsExtractor gfx, int mouseX, int mouseY, float partialTicks) {
//#elseif MC == 260400
    //$$ public void extractRenderState(GuiGraphicsExtractor gfx) {
        //$$ int mouseX = gfx.mouseX();
        //$$ int mouseY = gfx.mouseY();
        //$$ float partialTicks = gfx.partialTicks();
//#endif
//#if MC >= 260102
        //$$ GuiContext ctx = GuiContext.fromGuiGraphics(gfx);
//#endif
//#if MC >= 260102 && MC < 260400
        //$$ this.extractBackground(gfx, mouseX, mouseY, partialTicks);
        //$$ super.extractRenderState(gfx, mouseX, mouseY, partialTicks);
//#elseif MC == 260400
        //$$ this.extractBackground(gfx);
        //$$ super.extractRenderState(gfx);
//#endif
//#if MC >= 260102
        //$$ ctx.drawString(this.font, this.labelText, this.labelX, this.labelY, 0xFFFFFFFF);
//#endif

        if (this.listening && !this.heldKeys.isEmpty()) {
            String realtimeKeys = getRealtimeKeyDisplay();
            int textW = this.font.width(realtimeKeys);
            int textX = this.setBtnX + (this.setBtnW - textW) / 2;
//#if MC >= 12001 && MC < 260102
            drawContext.drawString(
                    this.font, realtimeKeys, textX, this.setBtnY + 5, 0xFFFFFF00, false);
//#elseif MC < 12001
            //$$ this.font.draw(matrices, realtimeKeys, textX, this.setBtnY + 5, 0xFFFFFF00);
//#else
            //$$ ctx.drawString(this.font, realtimeKeys, textX, this.setBtnY + 5, 0xFFFFFF00);
//#endif
        }
    }

    private String getRealtimeKeyDisplay() {
        try {
            ConfigHotkey tmp =
//#if MC >= 12101
                    new ConfigHotkey("stocking_hotkey", "", KeybindSettings.RELEASE_EXCLUSIVE);
//#else
                    //$$ new ConfigHotkey("stocking_hotkey", "", KeybindSettings.RELEASE_EXCLUSIVE, "");
//#endif
            for (int key : this.pressedKeys) {
                tmp.getKeybind().addKey(key);
            }
            String s = tmp.getKeybind().getKeysDisplayString();
            return (s == null || s.isEmpty()) ? "..." : s;
        } catch (Exception e) {
            return "...";
        }
    }
}
