package com.litematlist.gui;

import com.litematlist.I18n;
import com.litematlist.stocking.StockingManager;
import com.litematlist.stocking.StockingRegion;
import fi.dy.masa.malilib.config.options.ConfigHotkey;
import fi.dy.masa.malilib.gui.GuiBase;
import fi.dy.masa.malilib.gui.Message;
import fi.dy.masa.malilib.gui.button.ButtonGeneric;
import fi.dy.masa.malilib.gui.button.IButtonActionListener;
import fi.dy.masa.malilib.hotkeys.KeybindSettings;
import fi.dy.masa.malilib.util.InfoUtils;
import net.minecraft.client.MinecraftClient;
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
import net.minecraft.client.gui.DrawContext;
//#endif
//#if MC == 12110 || MC == 12111
import net.minecraft.client.input.KeyInput;
//#endif
//#if MC == 11701 || MC == 11904
//$$import net.minecraft.client.util.math.MatrixStack;
//#endif

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 备货区域设置：只保留“快捷打开此材料列表”快捷键（上传按钮已移除）。
 */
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
        String hotkeyLabel = listening ? I18n.tr("litematlist.config.press_key") : getHotkeyDisplay();
        int labelW = this.textRenderer.getWidth(label);
        int hotkeyW = Math.max(80, this.textRenderer.getWidth(hotkeyLabel) + 16);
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

        ButtonGeneric setBtn = new ButtonGeneric(this.setBtnX, this.setBtnY, hotkeyW, 20, hotkeyLabel);
        setBtn.setRenderDefaultBackground(true);
        this.addButton(setBtn, (IButtonActionListener) (b, mb) -> {
            this.listening = !this.listening;
            if (this.listening) {
                this.pressedKeys.clear();
                this.heldKeys.clear();
            }
            initGui();
        });

        int resetX = this.setBtnX + hotkeyW + 5;
        ButtonGeneric resetBtn = new ButtonGeneric(resetX, rowY, resetW, 20,
                I18n.tr("litematlist.button.reset"));
        resetBtn.setRenderDefaultBackground(true);
        this.addButton(resetBtn, (IButtonActionListener) (b, mb) -> {
            this.region.hotkey = "";
            StockingManager.clearHotkeyCache();
            StockingManager.save();
            initGui();
        });

        ButtonGeneric backBtn = new ButtonGeneric(this.width / 2 - 60, this.height - 38, 120, 20,
                I18n.tr("litematlist.button.back"));
        backBtn.setRenderDefaultBackground(true);
        this.addButton(backBtn, (IButtonActionListener) (b, mb) ->
                MinecraftClient.getInstance().setScreen(parent));

        String uploadLabel = I18n.tr("litematlist.button.upload_to_existing");
        int uploadW = Math.max(160, this.textRenderer.getWidth(uploadLabel) + 16);
        ButtonGeneric uploadBtn = new ButtonGeneric(this.width / 2 - uploadW / 2, 100, uploadW, 20, uploadLabel);
        uploadBtn.setRenderDefaultBackground(true);
        boolean alreadyUploaded = region.id.equals(MaterialDataStore.existingUploadedRegionId);
        uploadBtn.setEnabled(!alreadyUploaded);
        this.addButton(uploadBtn, (IButtonActionListener) (b, mb) -> {
            StockingManager.uploadToExisting(region);
            InfoUtils.showGuiOrInGameMessage(Message.MessageType.SUCCESS,
                    I18n.tr("litematlist.message.existing_upload_success", region.name));
            initGui();
        });
    }

    private String getHotkeyDisplay() {
        if (region.hotkey == null || region.hotkey.isEmpty()) {
            return I18n.tr("litematlist.config.no_hotkey");
        }
        try {
//#if MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
            ConfigHotkey hk = new ConfigHotkey("stocking_hotkey", region.hotkey, KeybindSettings.RELEASE_EXCLUSIVE);
//#elseif MC == 11701 || MC == 11904 || MC == 12001
//$$            ConfigHotkey hk = new ConfigHotkey("stocking_hotkey", region.hotkey, KeybindSettings.RELEASE_EXCLUSIVE, "");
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
//#if MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
            ConfigHotkey tmp = new ConfigHotkey("stocking_hotkey", "", KeybindSettings.RELEASE_EXCLUSIVE);
//#elseif MC == 11701 || MC == 11904 || MC == 12001
//$$            ConfigHotkey tmp = new ConfigHotkey("stocking_hotkey", "", KeybindSettings.RELEASE_EXCLUSIVE, "");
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
//#if MC == 12110 || MC == 12111
    public boolean keyPressed(KeyInput keyInput) {
        int key = keyInput.key();
//#elseif MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108
//$$    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
//$$        int key = keyCode;
//#endif
        if (this.listening) {
            if (key == 256) {
                cancelRecording();
                return true;
            }
            if (!this.pressedKeys.contains(key)) {
                this.pressedKeys.add(key);
            }
            this.heldKeys.add(key);
            return true;
        }
        if (key == 256) {
            MinecraftClient.getInstance().setScreen(parent);
            return true;
        }
//#if MC == 12110 || MC == 12111
        return super.keyPressed(keyInput);
//#elseif MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108
//$$        return super.keyPressed(keyCode, scanCode, modifiers);
//#endif
    }

    @Override
//#if MC == 12110 || MC == 12111
    public boolean keyReleased(KeyInput keyInput) {
        int key = keyInput.key();
//#elseif MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108
//$$    public boolean keyReleased(int keyCode, int scanCode, int modifiers) {
//$$        int key = keyCode;
//#endif
        if (this.listening) {
            this.heldKeys.remove(Integer.valueOf(key));
            if (this.heldKeys.isEmpty()) {
                finishRecording();
            }
            return true;
        }
//#if MC == 12110 || MC == 12111
        return super.keyReleased(keyInput);
//#elseif MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108
//$$        return super.keyReleased(keyCode, scanCode, modifiers);
//#endif
    }

    @Override
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
    public void render(DrawContext drawContext, int mouseX, int mouseY, float partialTicks) {
//#elseif MC == 11701 || MC == 11904
//$$    public void render(MatrixStack matrices, int mouseX, int mouseY, float partialTicks) {
//#endif
//#if MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
        this.renderBackground(drawContext, mouseX, mouseY, partialTicks);
//#elseif MC == 11701 || MC == 11904
//$$        this.renderBackground(matrices);
//#elseif MC == 12001
//$$        this.renderBackground(drawContext);
//#endif
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
        super.render(drawContext, mouseX, mouseY, partialTicks);
        drawContext.drawText(this.textRenderer, this.labelText, this.labelX, this.labelY, 0xFFFFFFFF, false);
//#elseif MC == 11701 || MC == 11904
//$$        super.render(matrices, mouseX, mouseY, partialTicks);
//$$        this.textRenderer.draw(matrices, this.labelText, this.labelX, this.labelY, 0xFFFFFFFF);
//#endif

        if (this.listening && !this.heldKeys.isEmpty()) {
            String realtimeKeys = getRealtimeKeyDisplay();
            int textW = this.textRenderer.getWidth(realtimeKeys);
            int textX = this.setBtnX + (this.setBtnW - textW) / 2;
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
            drawContext.drawText(this.textRenderer, realtimeKeys, textX, this.setBtnY + 5, 0xFFFFFF00, false);
//#elseif MC == 11701 || MC == 11904
//$$            this.textRenderer.draw(matrices, realtimeKeys, textX, this.setBtnY + 5, 0xFFFFFF00);
//#endif
        }
    }

    private String getRealtimeKeyDisplay() {
        try {
//#if MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
            ConfigHotkey tmp = new ConfigHotkey("stocking_hotkey", "", KeybindSettings.RELEASE_EXCLUSIVE);
//#elseif MC == 11701 || MC == 11904 || MC == 12001
//$$            ConfigHotkey tmp = new ConfigHotkey("stocking_hotkey", "", KeybindSettings.RELEASE_EXCLUSIVE, "");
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
