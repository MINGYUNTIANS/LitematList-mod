package com.litematlist.gui;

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
//#elseif MC < 12001
//$$ import net.minecraft.client.gui.GuiComponent;
//#else
//$$ import net.minecraft.client.gui.GuiGraphicsExtractor;
//#endif
import net.minecraft.client.gui.components.EditBox;
//#if MC != 11701
import net.minecraft.network.chat.Component;
//#else
//$$ import net.minecraft.network.chat.TextComponent;
//#endif

//#if MC < 260102
/**
 * 新建空材料列表界面 —— 输入列表名称，创建一个没有文件来源、物品全靠手动添加的普通材料列表。
 */
//#else
//$$ /**
 //$$ * Create empty material list screen (26.x).
 //$$ */
//#endif
public class ManualListCreateScreen extends GuiBase {

    private final GuiBase parent;
    private EditBox textField;
    private boolean duplicateName = false;

    public ManualListCreateScreen(GuiBase parent) {
        super();
        this.parent = parent;
        this.title = I18n.tr("litematlist.title.new_material_list");
    }

    @Override
    public void initGui() {
        super.initGui();

        int fieldWidth = 300;
        int fieldX = this.width / 2 - fieldWidth / 2;
        int fieldY = this.height / 2 - 20;

//#if MC != 11701
        this.textField = new EditBox(this.font, fieldX, fieldY, fieldWidth, 20, Component.empty());
//#else
        //$$ this.textField =
                //$$ new EditBox(this.font, fieldX, fieldY, fieldWidth, 20, TextComponent.EMPTY);
//#endif
        this.textField.setMaxLength(50);
        this.textField.setBordered(false);
//#if MC < 260102
        this.addWidget(this.textField);
//#else
        //$$ this.addRenderableWidget(this.textField);
//#endif
        this.setFocused(this.textField);

        int buttonY = this.height - 38;

        ButtonGeneric confirmBtn =
                new ButtonGeneric(
                        this.width / 2 - 85,
                        buttonY,
                        80,
                        20,
                        I18n.tr("litematlist.button.confirm"));
        confirmBtn.setRenderDefaultBackground(true);
        this.addButton(confirmBtn, (IButtonActionListener) (b, mb) -> confirmCreate());

        ButtonGeneric cancelBtn =
                new ButtonGeneric(
                        this.width / 2 + 5, buttonY, 80, 20, I18n.tr("litematlist.button.cancel"));
        cancelBtn.setRenderDefaultBackground(true);
        this.addButton(
                cancelBtn,
//#if MC < 260102
                (IButtonActionListener) (b, mb) -> Minecraft.getInstance().setScreen(this.parent));
//#else
                //$$ (IButtonActionListener)
                        //$$ (b, mb) -> Minecraft.getInstance().setScreenAndShow(this.parent));
//#endif
    }

    private void confirmCreate() {
        if (this.textField == null) return;
        String name = this.textField.getValue().trim();
        if (name.isEmpty()) return;
//#if MC < 260102
        // 阻止保留名称（与导出目录重名）
//#endif
        if ("rawmaterials".equalsIgnoreCase(name)
                || "project".equalsIgnoreCase(name)
                || "treetable".equalsIgnoreCase(name)) {
            this.duplicateName = true;
            return;
        }
        if (MaterialListScreen.hasEntryName(name)) {
            this.duplicateName = true;
            return;
        }
        this.duplicateName = false;
        MaterialListScreen.createManualList(name);

//#if MC < 260102
        Minecraft.getInstance().setScreen(new MaterialListScreen());
    }

    @Override
//#endif
//#if MC >= 12001 && MC < 260102
    public void render(GuiGraphics drawContext, int mouseX, int mouseY, float partialTicks) {
//#elseif MC < 12001
    //$$ public void render(PoseStack matrices, int mouseX, int mouseY, float partialTicks) {
        //$$ this.renderBackground(matrices);
        //$$ super.render(matrices, mouseX, mouseY, partialTicks);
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

        String hint = I18n.tr("litematlist.hint.enter_list_name");
//#endif
//#if MC < 12001
        //$$ this.font.drawShadow(
                //$$ matrices,
                //$$ hint,
                //$$ this.width / 2 - this.font.width(hint) / 2,
//#elseif MC >= 260102
        //$$ Minecraft.getInstance().setScreenAndShow(new MaterialListScreen());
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
        //$$ ctx.drawCenteredString(
                //$$ this.font,
                //$$ I18n.tr("litematlist.hint.enter_list_name"),
                //$$ this.width / 2,
//#endif
//#if MC >= 12001 && MC < 260102
        drawContext.drawCenteredString(
                this.font, hint, this.width / 2, this.height / 2 - 40, 0xFFFFFFFF);
//#else
                //$$ this.height / 2 - 40,
                //$$ 0xFFFFFFFF);
//#endif
//#if MC < 260102

//#endif
        if (this.duplicateName) {
//#if MC < 260102
            String dup = I18n.tr("litematlist.error.duplicate_name");
//#endif
//#if MC < 12001
            //$$ this.font.drawShadow(
                    //$$ matrices,
                    //$$ dup,
                    //$$ this.width / 2 - this.font.width(dup) / 2,
//#elseif MC >= 260102
            //$$ ctx.drawCenteredString(
                    //$$ this.font,
                    //$$ I18n.tr("litematlist.error.duplicate_name"),
                    //$$ this.width / 2,
//#endif
//#if MC >= 12001 && MC < 260102
            drawContext.drawCenteredString(
                    this.font, dup, this.width / 2, this.height / 2 - 52, 0xFFFF5555);
//#else
                    //$$ this.height / 2 - 52,
                    //$$ 0xFFFF5555);
//#endif
//#if MC < 260102
        }

        if (this.textField != null) {
//#endif
//#if MC >= 11904 && MC < 260102
            int x1 = this.textField.getX() - 2;
            int y1 = this.textField.getY() - 2;
            int x2 = this.textField.getX() + this.textField.getWidth() + 2;
            int y2 = this.textField.getY() + this.textField.getHeight() + 2;
//#elseif MC == 11701
            //$$ int x1 = this.textField.x - 2;
            //$$ int y1 = this.textField.y - 2;
            //$$ int x2 = this.textField.x + this.textField.getWidth() + 2;
            //$$ int y2 = this.textField.y + this.textField.getHeight() + 2;
//#endif
//#if MC >= 12001 && MC < 260102
            drawContext.fill(x1 + 1, y1 + 1, x2 - 1, y2 - 1, 0x4D000000);
            drawContext.fill(x1, y1, x2, y1 + 1, 0xFFFFFFFF);
            drawContext.fill(x1, y2 - 1, x2, y2, 0xFFFFFFFF);
            drawContext.fill(x1, y1, x1 + 1, y2, 0xFFFFFFFF);
            drawContext.fill(x2 - 1, y1, x2, y2, 0xFFFFFFFF);
//#elseif MC < 12001
            //$$ GuiComponent.fill(matrices, x1 + 1, y1 + 1, x2 - 1, y2 - 1, 0x4D000000);
            //$$ GuiComponent.fill(matrices, x1, y1, x2, y1 + 1, 0xFFFFFFFF);
            //$$ GuiComponent.fill(matrices, x1, y2 - 1, x2, y2, 0xFFFFFFFF);
            //$$ GuiComponent.fill(matrices, x1, y1, x1 + 1, y2, 0xFFFFFFFF);
            //$$ GuiComponent.fill(matrices, x2 - 1, y1, x2, y2, 0xFFFFFFFF);
//#endif
//#if MC < 260102

            String text = this.textField.getValue();
//#endif
//#if MC >= 11904 && MC < 260102
            int textX = this.textField.getX() + 4;
            int textY = this.textField.getY() + (this.textField.getHeight() - 8) / 2;
//#elseif MC == 11701
            //$$ int textX = this.textField.x + 4;
            //$$ int textY = this.textField.y + (this.textField.getHeight() - 8) / 2;
//#endif
//#if MC >= 12001 && MC < 260102
            drawContext.drawString(this.font, text, textX, textY, 0xFFFFFFFF, false);
//#elseif MC < 12001
            //$$ this.font.draw(matrices, text, textX, textY, 0xFFFFFFFF);
//#endif
//#if MC < 260102
            if (this.textField.isFocused() && System.currentTimeMillis() % 1000 < 500) {
                int cursorPos = this.textField.getCursorPosition();
                String beforeCursor = text.substring(0, Math.min(cursorPos, text.length()));
                int cursorX = textX + this.font.width(beforeCursor);
//#endif
//#if MC >= 12001 && MC < 260102
                drawContext.fill(cursorX, y1 + 4, cursorX + 1, y2 - 4, 0xFFFFFFFF);
//#elseif MC < 12001
                //$$ GuiComponent.fill(matrices, cursorX, y1 + 4, cursorX + 1, y2 - 4, 0xFFFFFFFF);
//#endif
//#if MC < 260102
            }
//#else
        //$$ }
        //$$ drawField(ctx, this.textField);
    //$$ }
//$$
    //$$ /** 手动绘制输入框（EditBox 文本在 26.x 不会自动渲染） */
    //$$ private void drawField(GuiContext ctx, EditBox field) {
        //$$ if (field == null) return;
        //$$ int x1 = field.getX() - 2;
        //$$ int y1 = field.getY() - 2;
        //$$ int x2 = field.getX() + field.getWidth() + 2;
        //$$ int y2 = field.getY() + field.getHeight() + 2;
//$$
        //$$ ctx.fill(x1, y1, x2, y1 + 1, 0xFFFFFFFF);
        //$$ ctx.fill(x1, y2 - 1, x2, y2, 0xFFFFFFFF);
        //$$ ctx.fill(x1, y1, x1 + 1, y2, 0xFFFFFFFF);
        //$$ ctx.fill(x2 - 1, y1, x2, y2, 0xFFFFFFFF);
//$$
        //$$ ctx.fill(x1 + 1, y1 + 1, x2 - 1, y2 - 1, 0x4D000000);
        //$$ ctx.fill(
                //$$ field.getX(),
                //$$ field.getY(),
                //$$ field.getX() + field.getWidth(),
                //$$ field.getY() + field.getHeight(),
                //$$ 0x4D333333);
//$$
        //$$ String text = field.getValue();
        //$$ int textX = field.getX() + 4;
        //$$ int textY = field.getY() + (field.getHeight() - 8) / 2;
        //$$ ctx.drawString(this.font, text, textX, textY, 0xFFFFFFFF);
//$$
        //$$ if (field.isFocused() && System.currentTimeMillis() % 1000 < 500) {
            //$$ int cursorPos = field.getCursorPosition();
            //$$ String beforeCursor = text.substring(0, Math.min(cursorPos, text.length()));
            //$$ int cursorX = textX + this.font.width(beforeCursor);
            //$$ ctx.fill(
                    //$$ cursorX,
                    //$$ field.getY() + 2,
                    //$$ cursorX + 1,
                    //$$ field.getY() + field.getHeight() - 2,
                    //$$ 0xFFFFFFFF);
//#endif
        }
    }
}
