package com.litematlist.gui.stocking;

import com.litematlist.stocking.ChestCacheHolder;
import com.litematlist.stocking.ChestCacheSettings;
import com.litematlist.util.I18n;
//#if MC < 12001
//$$ import com.mojang.blaze3d.vertex.PoseStack;
//#endif

import fi.dy.masa.malilib.gui.GuiBase;
import fi.dy.masa.malilib.gui.button.ButtonGeneric;
import fi.dy.masa.malilib.gui.button.IButtonActionListener;
//#if MC >= 260102
//$$ import fi.dy.masa.malilib.render.GuiContext;
//#endif

import net.minecraft.client.Minecraft;
//#if MC >= 12001 && MC < 260102
import net.minecraft.client.gui.GuiGraphics;
//#elseif MC >= 260102
//$$ import net.minecraft.client.gui.GuiGraphicsExtractor;
//#endif
import net.minecraft.client.gui.components.EditBox;
//#if MC >= 12110
import net.minecraft.client.input.KeyEvent;
//#elseif MC == 11701
//$$ import net.minecraft.network.chat.TextComponent;
//#endif
//#if MC != 11701
import net.minecraft.network.chat.Component;
//#endif

/**
 * 缓存配置界面：设置「箱子追踪」的容器缓存有效时间（小时）。
 */
public class ChestCacheConfigScreen extends GuiBase {

    private final GuiBase parent;
    private EditBox hoursField;
    private int fieldX, fieldY, fieldW, fieldH;
    private String status = "";
    private boolean statusError = false;
    private long statusTime = 0L;

    public ChestCacheConfigScreen(GuiBase parent) {
        super();
        this.parent = parent;
        this.title = I18n.tr("litematlist.title.cache_config");
    }

    @Override
    public void initGui() {
        super.initGui();

        this.fieldW = 200;
        this.fieldH = 20;
        this.fieldX = this.width / 2 - this.fieldW / 2;
        this.fieldY = this.height / 2 - 10;

//#if MC != 11701
        this.hoursField = new EditBox(this.font, fieldX, fieldY, fieldW, fieldH, Component.empty());
//#else
        //$$ this.hoursField =
                //$$ new EditBox(this.font, fieldX, fieldY, fieldW, fieldH, TextComponent.EMPTY);
//#endif
        this.hoursField.setMaxLength(7);
        this.hoursField.setValue(formatHours(ChestCacheHolder.hours));
//#if MC >= 12101 && MC < 260102
        this.hoursField.moveCursorToEnd(true);
//#elseif MC < 12101
        //$$ this.hoursField.moveCursorToEnd();
//#endif
//#if MC < 260102
        this.addWidget(this.hoursField);
//#else
        //$$ this.hoursField.moveCursorToEnd(false);
        //$$ this.addRenderableWidget(this.hoursField);
//#endif

        int buttonY = this.height - 38;
        ButtonGeneric saveBtn =
                new ButtonGeneric(
                        this.width / 2 - 85, buttonY, 80, 20, I18n.tr("litematlist.button.save"));
        saveBtn.setRenderDefaultBackground(true);
        this.addButton(saveBtn, (IButtonActionListener) (b, mb) -> applySetting());

        ButtonGeneric backBtn =
                new ButtonGeneric(
                        this.width / 2 + 5, buttonY, 80, 20, I18n.tr("litematlist.button.back"));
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

    private static String formatHours(double hours) {
        if (hours == Math.floor(hours)) return String.valueOf((long) hours);
        return String.valueOf(hours);
    }

    private void applySetting() {
        String raw = this.hoursField.getValue().trim();
        double value;
        try {
            value = Double.parseDouble(raw);
        } catch (NumberFormatException e) {
            this.status = I18n.tr("litematlist.message.cache_hours_invalid");
            this.statusError = true;
            this.statusTime = System.currentTimeMillis();
            return;
        }
        double clamped = ChestCacheSettings.clamp(value);
        ChestCacheSettings.save(clamped);
        this.hoursField.setValue(formatHours(clamped));
        this.status = I18n.tr("litematlist.message.cache_lifetime_saved", formatHours(clamped));
        this.statusError = false;
        this.statusTime = System.currentTimeMillis();
    }

    @Override
//#if MC == 12110 || MC == 12111
    public boolean keyPressed(KeyEvent keyInput) {
        if (keyInput.key() == 256) {
//#elseif MC < 12110
    //$$ public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        //$$ if (keyCode == 256) {
//#endif
//#if MC < 260102
            Minecraft.getInstance().setScreen(parent);
//#else
    //$$ public boolean keyPressed(KeyEvent event) {
//#endif
//#if MC >= 260102 && MC < 260300
        //$$ if (event.key() == 256) {
//#elseif MC >= 260300
        //$$ if (event.key() == 41) { // ESC（26.3 SDL scancode）：返回上一级菜单
//#endif
//#if MC >= 260102
            //$$ Minecraft.getInstance().setScreenAndShow(parent);
//#endif
            return true;
        }
//#if MC < 12110
        //$$ return super.keyPressed(keyCode, scanCode, modifiers);
    //$$ }
//$$
    //$$ @Override
//#endif
//#if MC == 12110 || MC == 12111
        return super.keyPressed(keyInput);
    }

    @Override
//#elseif MC < 12001
    //$$ public void render(PoseStack matrices, int mouseX, int mouseY, float partialTicks) {
        //$$ this.renderBackground(matrices);
//$$
        //$$ super.render(matrices, mouseX, mouseY, partialTicks);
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
//#endif
//#if MC < 260102

        // 输入框只注册为 selectable，需要手动渲染才会显示
//#endif
//#if MC >= 12001 && MC < 260102
        this.hoursField.render(drawContext, mouseX, mouseY, partialTicks);
//#elseif MC < 12001
        //$$ this.hoursField.render(matrices, mouseX, mouseY, partialTicks);
//#endif
//#if MC < 260102

        // 标题画在 super.render 之后，避免被背景层压暗（保证纯白）
//#else
        //$$ return super.keyPressed(event);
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
//$$
        //$$ super.extractRenderState(gfx, mouseX, mouseY, partialTicks);
//#elseif MC == 260400
        //$$ this.extractBackground(gfx);
//$$
        //$$ super.extractRenderState(gfx);
//#endif
//#if MC >= 260102
//$$
        //$$ // 标题画在 super 之后，避免被背景层压暗（保证纯白）
//#endif
        String label = I18n.tr("litematlist.label.cache_lifetime_hours");
//#if MC >= 12001 && MC < 260102
        drawContext.drawCenteredString(
                this.font, label, this.width / 2, this.fieldY - 16, 0xFFFFFFFF);
//#elseif MC < 12001
        //$$ this.font.drawShadow(
                //$$ matrices,
                //$$ label,
                //$$ this.width / 2 - this.font.width(label) / 2,
                //$$ this.fieldY - 16,
                //$$ 0xFFFFFFFF);
//#else
        //$$ ctx.drawCenteredString(this.font, label, this.width / 2, this.fieldY - 16, 0xFFFFFFFF);
//#endif

        if (mouseX >= this.fieldX
                && mouseX <= this.fieldX + this.fieldW
                && mouseY >= this.fieldY
                && mouseY <= this.fieldY + this.fieldH) {
//#if MC < 12001
            //$$ this.renderTooltip(
                    //$$ matrices,
//#endif
//#if MC >= 12106 && MC < 260102
            drawContext.setTooltipForNextFrame(
//#elseif MC == 11701
                    //$$ new TextComponent(I18n.tr("litematlist.tooltip.cache_lifetime_range")),
//#elseif MC >= 12001 && MC < 12106
            //$$ drawContext.renderTooltip(
//#elseif MC >= 260102
            //$$ ctx.renderTooltip(
//#endif
//#if MC >= 12001
                    this.font,
//#endif
//#if MC != 11701
                    Component.literal(I18n.tr("litematlist.tooltip.cache_lifetime_range")),
//#endif
                    mouseX,
                    mouseY);
        }

        if (!this.status.isEmpty() && System.currentTimeMillis() - this.statusTime < 3000L) {
            int color = this.statusError ? 0xFFFF5555 : 0xFF55FF55;
//#if MC >= 12001 && MC < 260102
            drawContext.drawCenteredString(
//#elseif MC < 12001
            //$$ this.font.drawShadow(
                    //$$ matrices,
                    //$$ this.status,
                    //$$ this.width / 2 - this.font.width(this.status) / 2,
                    //$$ this.fieldY + this.fieldH + 10,
                    //$$ color);
//#else
            //$$ ctx.drawCenteredString(
//#endif
//#if MC >= 12001
                    this.font, this.status, this.width / 2, this.fieldY + this.fieldH + 10, color);
//#endif
        }
    }
}
