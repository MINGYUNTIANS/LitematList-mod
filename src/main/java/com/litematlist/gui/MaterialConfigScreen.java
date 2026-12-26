package com.litematlist.gui;

import com.litematlist.LitematListMod;
import com.litematlist.LitematicReader.MaterialEntry;
import com.litematlist.RawMaterialTreeAnalyzer;
import com.litematlist.material.upload.UploadSelection;
import com.litematlist.material.upload.UploadedMaterials;
import com.litematlist.recipe.RawMaterialAnalyzer;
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

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
//#if MC >= 12001 && MC < 260102
import net.minecraft.client.gui.GuiGraphics;
//#elseif MC < 12001
//$$ import net.minecraft.client.gui.GuiComponent;
//#else
//$$ import net.minecraft.client.gui.GuiGraphicsExtractor;
//#endif
//#if MC >= 12110
import net.minecraft.client.input.KeyEvent;
//#endif

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

//#if MC >= 12001
/**
 * 单个材料列表/项目文件夹的配置界面。
 * 提供「快捷打开」的快捷键设置。
 */
//#endif
public class MaterialConfigScreen extends GuiBase {

    private final GuiBase parent;
    private final MaterialListScreen.LoadedEntry entry;
    private boolean listening = false;
    private final List<Integer> pressedKeys = new ArrayList<>();
    private final Set<Integer> heldKeys = new LinkedHashSet<>();

    private String labelText = "";
    private int labelX, labelY;
    private int setBtnX, setBtnY, setBtnW, setBtnH;
    // 「上传此材料列表」按钮的边界（用于悬停提示）
    private int tmBtnX = -1, tmBtnY, tmBtnW, tmBtnH;

    // PlayerControl++ 注入失败日志的频率阈值：同一路径 30 秒内只输出一条，避免高频重试时刷屏
    private static final long PCP_FAIL_LOG_COOLDOWN = 30000;
    private static final Map<String, Long> lastPcpFailLogTimes = new HashMap<>();

    /** 按路径做频率限制的注入失败 warn：同一路径 30 秒内只输出一条。 */
    private static void logPcpInjectFailThrottled(String pathKey) {
        long now = System.currentTimeMillis();
        Long last = lastPcpFailLogTimes.get(pathKey);
        if (last != null && now - last < PCP_FAIL_LOG_COOLDOWN) {
            return;
        }
        lastPcpFailLogTimes.put(pathKey, now);
        LitematListMod.LOGGER.warn(
                "[MaterialConfigScreen] PlayerControl++ 注入失败：无法加载材料列表: {}", pathKey);
    }

    public MaterialConfigScreen(GuiBase parent, MaterialListScreen.LoadedEntry entry) {
        super();
        this.parent = parent;
        this.entry = entry;
        this.title = I18n.tr("litematlist.title.material_config", entry.name());
    }

    @Override
    public void initGui() {
        super.initGui();

//#if MC >= 12001
        // 横向排列：标签 + 快捷键按钮 + 重置按钮
//#endif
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
                            this.entry.hotkey = "";
                            MaterialDataStore.savePersistence();
                            LitematListMod.clearEntryHotkeyCache();
                            initGui();
                        });

//#if MC >= 12001
        // 上传按钮：仅主页面（根级）条目显示，项目文件夹内部不显示
//#endif
        if (entry.projectId == null) {
            boolean pcpLoaded = FabricLoader.getInstance().isModLoaded("playercontrolpp");

            MaterialListScreen.LoadedEntry alreadyUploaded = MaterialListScreen.getUploadedEntry();
            boolean tmDisabled = (alreadyUploaded != null);

            String tmLabel = I18n.tr("litematlist.button.upload_to_tweakermore");
            int uploadBtnW = Math.max(140, this.font.width(tmLabel) + 16);
            int buttonGap = 6;
            int uploadY = 100;
            int tmX =
                    pcpLoaded
                            ? this.width / 2 - uploadBtnW - buttonGap / 2
                            : this.width / 2 - uploadBtnW / 2;

            ButtonGeneric tmBtn = new ButtonGeneric(tmX, uploadY, uploadBtnW, 20, tmLabel);
            tmBtn.setRenderDefaultBackground(true);
            this.tmBtnX = tmX;
            this.tmBtnY = uploadY;
            this.tmBtnW = uploadBtnW;
            this.tmBtnH = 20;
            if (tmDisabled) tmBtn.setEnabled(false);
            this.addButton(
                    tmBtn,
                    (IButtonActionListener)
                            (b, mb) -> {
                                MaterialListScreen.uploadEntry(entry);
//#if MC < 260102
                                Minecraft.getInstance().setScreen(parent);
//#else
                                //$$ Minecraft.getInstance().setScreenAndShow(parent);
//#endif
                                InfoUtils.showGuiOrInGameMessage(
                                        Message.MessageType.SUCCESS,
                                        "litematlist.message.upload_success");
                            });

            if (pcpLoaded) {
                boolean pcpDisabled = MaterialListScreen.getPlayerControlEntry() != null;
                String pcpLabel = I18n.tr("litematlist.button.upload_to_pcp");
                int pcpW = Math.max(140, this.font.width(pcpLabel) + 16);

                ButtonGeneric pcpBtn =
                        new ButtonGeneric(
                                this.width / 2 + buttonGap / 2, uploadY, pcpW, 20, pcpLabel);
                pcpBtn.setRenderDefaultBackground(true);
                if (pcpDisabled) pcpBtn.setEnabled(false);
                this.addButton(
                        pcpBtn,
                        (IButtonActionListener)
                                (b, mb) -> {
                                    boolean pcpOk = injectPlayerControlPlus(entry);
//#if MC < 260102
                                    Minecraft.getInstance().setScreen(parent);
//#else
                                    //$$ Minecraft.getInstance().setScreenAndShow(parent);
//#endif
                                    if (pcpOk) {
                                        InfoUtils.showGuiOrInGameMessage(
                                                Message.MessageType.SUCCESS,
                                                "litematlist.message.pcp_upload_success");
                                    } else {
                                        InfoUtils.showGuiOrInGameMessage(
                                                Message.MessageType.ERROR,
                                                "litematlist.message.pcp_upload_failed");
                                    }
                                });
            }
        }

        int buttonY = this.height - 38;
        ButtonGeneric backBtn =
                new ButtonGeneric(
                        this.width / 2 - 60, buttonY, 120, 20, I18n.tr("litematlist.button.back"));
        backBtn.setRenderDefaultBackground(true);
        this.addButton(
                backBtn,
//#if MC < 260102
                (IButtonActionListener) (b, mb) -> Minecraft.getInstance().setScreen(parent));
//#else
                //$$ (IButtonActionListener)
                        //$$ (b, mb) -> Minecraft.getInstance().setScreenAndShow(parent));
//#endif
    }

//#if MC >= 12001
    /** 获取当前快捷键的显示名称（未设置则返回「未设置」） */
//#endif
    private String getHotkeyDisplay() {
        if (entry.hotkey == null || entry.hotkey.isEmpty()) {
            return I18n.tr("litematlist.config.no_hotkey");
        }
        try {
            ConfigHotkey hk =
                    new ConfigHotkey(
//#if MC >= 12101
                            "entry_hotkey", entry.hotkey, KeybindSettings.RELEASE_EXCLUSIVE);
//#else
                            //$$ "entry_hotkey", entry.hotkey, KeybindSettings.RELEASE_EXCLUSIVE, "");
//#endif
            String s = hk.getKeybind().getKeysDisplayString();
            return (s == null || s.isEmpty()) ? entry.hotkey : s;
        } catch (Exception e) {
            return entry.hotkey;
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
                    new ConfigHotkey("entry_hotkey", "", KeybindSettings.RELEASE_EXCLUSIVE);
//#else
                    //$$ new ConfigHotkey("entry_hotkey", "", KeybindSettings.RELEASE_EXCLUSIVE, "");
//#endif
            for (int key : this.pressedKeys) {
                tmp.getKeybind().addKey(key);
            }
            this.entry.hotkey = tmp.getStringValue();
            MaterialDataStore.savePersistence();
            LitematListMod.clearEntryHotkeyCache();
        }
        this.listening = false;
        this.pressedKeys.clear();
        this.heldKeys.clear();
        initGui();
    }

    @Override
//#if MC == 12110 || MC == 12111
    public boolean keyPressed(KeyEvent keyInput) {
//#elseif MC < 12110
    //$$ public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
//#else
    //$$ public boolean keyPressed(KeyEvent event) {
//#endif
        if (this.listening) {
//#if MC == 12110 || MC == 12111
            int key = keyInput.key();
//#elseif MC < 12110
            //$$ int key = keyCode;
//#else
            //$$ int key = event.key();
//#endif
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
//#if MC == 12110 || MC == 12111
        if (keyInput.key() == 256) {
//#elseif MC < 12110
        //$$ if (keyCode == 256) {
//#endif
//#if MC < 260102
            Minecraft.getInstance().setScreen(parent);
//#elseif MC >= 260102 && MC < 260300
        //$$ if (event.key() == 256) {
//#else
        //$$ if (event.key() == 41) { // ESC（26.3 SDL scancode）：返回上一级菜单
//#endif
//#if MC >= 260102
            //$$ Minecraft.getInstance().setScreenAndShow(parent);
//#endif
            return true;
        }
//#if MC == 12110 || MC == 12111
        return super.keyPressed(keyInput);
    }

    @Override
    public boolean keyReleased(KeyEvent keyInput) {
//#elseif MC < 12110
        //$$ return super.keyPressed(keyCode, scanCode, modifiers);
    //$$ }
//$$
    //$$ @Override
    //$$ public boolean keyReleased(int keyCode, int scanCode, int modifiers) {
//#else
        //$$ return super.keyPressed(event);
    //$$ }
//$$
    //$$ @Override
    //$$ public boolean keyReleased(KeyEvent event) {
//#endif
        if (this.listening) {
//#if MC == 12110 || MC == 12111
            this.heldKeys.remove(Integer.valueOf(keyInput.key()));
//#elseif MC < 12110
            //$$ this.heldKeys.remove(Integer.valueOf(keyCode));
//#else
            //$$ this.heldKeys.remove(Integer.valueOf(event.key()));
//#endif
            if (this.heldKeys.isEmpty()) {
                finishRecording();
            }
            return true;
        }
//#if MC < 12101
        //$$ return super.keyReleased(keyCode, 0, 0);
    //$$ }
//$$
    //$$ @Override
//#endif
//#if MC == 12110 || MC == 12111
        return super.keyReleased(keyInput);
//#elseif MC < 12001
    //$$ public void render(PoseStack matrices, int mouseX, int mouseY, float partialTicks) {
        //$$ this.renderBackground(matrices);
        //$$ super.render(matrices, mouseX, mouseY, partialTicks);
//$$
        //$$ this.font.draw(matrices, this.labelText, this.labelX, this.labelY, 0xFFFFFFFF);
//$$
//#elseif MC >= 12101 && MC < 12110
        //$$ return super.keyReleased(keyCode, scanCode, modifiers);
//#endif
//#if MC >= 12101 && MC < 260102
    }

    @Override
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
//$$
        //$$ ctx.drawString(this.font, this.labelText, this.labelX, this.labelY, 0xFFFFFFFF);
//#endif
//#if MC >= 12001

        // 录制快捷键时，实时显示当前按下的按键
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

        if (mouseX >= this.setBtnX
                && mouseX <= this.setBtnX + this.setBtnW
                && mouseY >= this.setBtnY
                && mouseY <= this.setBtnY + this.setBtnH) {
//#if MC >= 12001 && MC < 260102
            drawTooltip(
                    drawContext, I18n.tr("litematlist.tooltip.hotkey_conflict"), mouseX, mouseY);
//#elseif MC < 12001
            //$$ drawTooltip(matrices, I18n.tr("litematlist.tooltip.hotkey_conflict"), mouseX, mouseY);
//#else
            //$$ drawTooltip(ctx, I18n.tr("litematlist.tooltip.hotkey_conflict"), mouseX, mouseY);
//#endif
        }

        // 「上传此材料列表」按钮悬停提示
        if (this.tmBtnX >= 0
                && mouseX >= this.tmBtnX
                && mouseX <= this.tmBtnX + this.tmBtnW
                && mouseY >= this.tmBtnY
                && mouseY <= this.tmBtnY + this.tmBtnH) {
            drawTooltip(
//#if MC >= 12001 && MC < 260102
                    drawContext,
//#elseif MC < 12001
                    //$$ matrices,
//#endif
//#if MC < 260102
                    I18n.tr("litematlist.tooltip.uploaded_list_tweakermore"),
                    mouseX,
                    mouseY);
//#else
                    //$$ ctx, I18n.tr("litematlist.tooltip.uploaded_list_tweakermore"), mouseX, mouseY);
//#endif
        }
    }

    private String getRealtimeKeyDisplay() {
        try {
            ConfigHotkey tmp =
//#if MC >= 12101
                    new ConfigHotkey("entry_hotkey", "", KeybindSettings.RELEASE_EXCLUSIVE);
//#else
                    //$$ new ConfigHotkey("entry_hotkey", "", KeybindSettings.RELEASE_EXCLUSIVE, "");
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

//#if MC >= 12001 && MC < 260102
    private void drawTooltip(GuiGraphics drawContext, String tip, int mouseX, int mouseY) {
//#elseif MC < 12001
    //$$ private void drawTooltip(PoseStack matrices, String tip, int mouseX, int mouseY) {
//#else
    //$$ private void drawTooltip(GuiContext ctx, String tip, int mouseX, int mouseY) {
//#endif
        int w = this.font.width(tip) + 8;
        int x = mouseX + 8;
        int y = mouseY + 12;
//#if MC >= 12001 && MC < 260102
        drawContext.fill(x, y, x + w, y + 14, 0xF0000000);
        drawContext.drawString(this.font, tip, x + 4, y + 3, 0xFFFFFFFF, false);
//#elseif MC < 12001
        //$$ GuiComponent.fill(matrices, x, y, x + w, y + 14, 0xF0000000);
        //$$ this.font.draw(matrices, tip, x + 4, y + 3, 0xFFFFFFFF);
//#else
        //$$ ctx.fill(x, y, x + w, y + 14, 0xF0000000);
        //$$ ctx.drawString(this.font, tip, x + 4, y + 3, 0xFFFFFFFF);
//#endif
    }

    /** 上传成品需求。配方树只作为兼容缓存，读取上传清单无需先生成配方树。 */
    public static boolean injectPlayerControlPlus(MaterialListScreen.LoadedEntry entry) {
        String pathKey = entry.filePath() == null ? entry.name() : entry.filePath().toString();
        List<MaterialEntry> materials = UploadedMaterials.read(entry);
        if (materials.isEmpty()) {
            logPcpInjectFailThrottled(pathKey);
            return false;
        }
        MaterialDataStore.playerControlPlusUploaded = UploadSelection.key(entry);
        MaterialDataStore.playerControlPlusMaterialList = null;
        try {
            RawMaterialTreeAnalyzer analyzer = new RawMaterialTreeAnalyzer();
            analyzer.setMaxDepth(20);
            MaterialDataStore.playerControlPlusMaterialList = analyzer.analyze(materials).roots();
            var raw = new RawMaterialAnalyzer().analyze(materials);
            MaterialDataStore.rawMaterials.put(pathKey, raw.rawMaterials());
            MaterialDataStore.rawMaterialRedundancy.put(pathKey, raw.redundancy());
        } catch (RuntimeException error) {
            LitematListMod.LOGGER.warn("无法生成上传清单的原材料缓存: {}", pathKey, error);
        }
        MaterialDataStore.savePersistence();
        return true;
    }
}
