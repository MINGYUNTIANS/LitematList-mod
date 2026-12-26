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
//#if MC >= 11904 && MC < 260102
import net.minecraft.client.gui.components.events.GuiEventListener;
//#elseif MC == 11701
//$$ import net.minecraft.network.chat.TextComponent;
//#endif
//#if MC >= 12110
import net.minecraft.client.input.KeyEvent;
//#endif
//#if MC >= 12110 && MC < 260102
import net.minecraft.client.input.MouseButtonEvent;
//#endif
//#if MC >= 11904
import net.minecraft.network.chat.Component;
//#endif
import net.minecraft.world.item.ItemStack;

import java.util.function.Consumer;

//#if MC < 260102
/**
 * 数量输入界面：玩家选中方块/物品后输入要添加（或修改）的数量。
 * 添加物品时范围限制为 1 ~ 2^25；修改手动添加数量时允许 0（表示移除）。
 */
//#else
//$$ /**
 //$$ * Amount input screen (26.x): player enters the amount of items to add or modify.
 //$$ * Add flow range is 1..2^25; manual count edit allows 0 (remove).
 //$$ */
//#endif
public class MaterialAmountInputScreen extends GuiBase {

    private static final int MAX_VALUE = 1 << 25;
//#if MC < 260102
    private static final int FIELD_HEIGHT = 20;
//#endif

    private final GuiBase parent;
    private final ItemStack icon;
    private final String itemName;
    private final int initialValue;
    private final int minValue;
    private final Consumer<Integer> onConfirm;

    private EditBox valueField;
    private String errorText = null;

    private int panelLeft;
    private int panelTop;
    private int panelWidth;
    private int panelHeight;
    private int fieldY;

    public MaterialAmountInputScreen(
            GuiBase parent,
            ItemStack icon,
            String itemName,
            int initialValue,
            int minValue,
            Consumer<Integer> onConfirm) {
        super();
        this.parent = parent;
        this.icon = icon;
        this.itemName = itemName;
        this.initialValue = Math.max(0, Math.min(MAX_VALUE, initialValue));
        this.minValue = Math.max(0, Math.min(MAX_VALUE, minValue));
        this.onConfirm = onConfirm;
        this.title =
                this.minValue > 0
                        ? I18n.tr("litematlist.title.add_item_amount")
                        : I18n.tr("litematlist.title.modify_count");
    }

    @Override
    public void initGui() {
        super.initGui();

        this.panelWidth = 300;
        this.panelHeight = 150;
        this.panelLeft = (this.width - this.panelWidth) / 2;
        this.panelTop = (this.height - this.panelHeight) / 2;
        this.fieldY = this.panelTop + 63;

        this.valueField =
                new EditBox(
//#if MC < 260102
                        this.font,
                        this.panelLeft + 90,
                        this.fieldY,
                        120,
                        FIELD_HEIGHT,
//#endif
//#if MC >= 11904 && MC < 260102
                        Component.empty());
//#elseif MC == 11701
                        //$$ new TextComponent(""));
//#else
                        //$$ this.font, this.panelLeft + 90, this.fieldY, 120, 20, Component.empty());
//#endif
        this.valueField.setMaxLength(10);
        this.valueField.setValue(String.valueOf(this.initialValue));
//#if MC < 260102
        this.addWidget(this.valueField);
//#else
        //$$ this.valueField.setBordered(false);
        //$$ this.addRenderableWidget(this.valueField);
//#endif
        this.setFocused(this.valueField);

        int buttonY = this.panelTop + this.panelHeight - 30;
        ButtonGeneric cancelBtn =
                new ButtonGeneric(
                        this.width / 2 - 85, buttonY, 80, 20, I18n.tr("litematlist.button.cancel"));
        cancelBtn.setRenderDefaultBackground(true);
        this.addButton(
                cancelBtn,
//#if MC < 260102
                (IButtonActionListener) (b, mb) -> Minecraft.getInstance().setScreen(this.parent));
//#else
                //$$ (IButtonActionListener)
                        //$$ (b, mb) -> Minecraft.getInstance().setScreenAndShow(this.parent));
//#endif

        ButtonGeneric confirmBtn =
                new ButtonGeneric(
                        this.width / 2 + 5, buttonY, 80, 20, I18n.tr("litematlist.button.confirm"));
        confirmBtn.setRenderDefaultBackground(true);
        this.addButton(confirmBtn, (IButtonActionListener) (b, mb) -> confirm());
    }

    private void confirm() {
        if (this.valueField == null) return;
        int value;
        try {
            value = Integer.parseInt(this.valueField.getValue().trim());
        } catch (NumberFormatException e) {
            this.errorText = I18n.tr("litematlist.error.invalid_amount");
            return;
        }
        if (value < this.minValue || value > MAX_VALUE) {
            this.errorText = I18n.tr("litematlist.error.invalid_amount");
            return;
        }
        this.errorText = null;
        this.onConfirm.accept(value);
//#if MC < 260102
        Minecraft.getInstance().setScreen(this.parent);
    }

    @Override
//#endif
//#if MC >= 12001 && MC < 260102
    public void render(GuiGraphics drawContext, int mouseX, int mouseY, float partialTicks) {
//#elseif MC < 12001
    //$$ public void render(PoseStack matrices, int mouseX, int mouseY, float partialTicks) {
        //$$ this.renderBackground(matrices);
//#endif
//#if MC >= 12101 && MC < 260102
        this.renderBackground(drawContext, mouseX, mouseY, partialTicks);
//#elseif MC == 12001
        //$$ this.renderBackground(drawContext);
//#endif
//#if MC < 260102

        // 面板背景：必须画在 super.render 之前，否则会把【取消】/【确认】按钮盖住
//#endif
//#if MC >= 12001 && MC < 260102
        drawContext.fill(
//#elseif MC < 12001
        //$$ GuiComponent.fill(
                //$$ matrices,
//#else
        //$$ Minecraft.getInstance().setScreenAndShow(this.parent);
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
        //$$ ctx.fill(
//#endif
                this.panelLeft,
                this.panelTop,
                this.panelLeft + this.panelWidth,
                this.panelTop + this.panelHeight,
                0x80000000);
//#if MC < 260102

//#endif
//#if MC >= 12001 && MC < 260102
        super.render(drawContext, mouseX, mouseY, partialTicks);
//#elseif MC < 12001
        //$$ super.render(matrices, mouseX, mouseY, partialTicks);
//#endif
//#if MC < 260102

//#endif
        if (this.icon != null && !this.icon.isEmpty()) {
//#if MC == 11701
            //$$ MaterialDetailScreen.drawVanillaItemIcon(
                    //$$ this.icon, this.panelLeft + 14, this.panelTop + 18);
//#elseif MC == 11904
            //$$ Minecraft.getInstance()
                    //$$ .getItemRenderer()
                    //$$ .renderAndDecorateFakeItem(
                            //$$ matrices, this.icon, this.panelLeft + 14, this.panelTop + 18);
//#endif
//#if MC >= 12001 && MC < 260102
            drawContext.renderItem(this.icon, this.panelLeft + 14, this.panelTop + 18);
        }
        drawContext.drawString(
//#elseif MC < 12001
        //$$ }
        //$$ this.font.drawShadow(
                //$$ matrices, this.itemName, this.panelLeft + 36, this.panelTop + 22, 0xFFFFFFFF);
//$$
        //$$ this.font.drawShadow(
                //$$ matrices,
//#else
            //$$ ctx.renderItem(this.icon, this.panelLeft + 14, this.panelTop + 18);
        //$$ }
        //$$ ctx.drawString(
//#endif
//#if MC >= 12001
                this.font, this.itemName, this.panelLeft + 36, this.panelTop + 22, 0xFFFFFFFF);
//#endif
//#if MC >= 12001 && MC < 260102

        drawContext.drawString(
//#elseif MC >= 260102
        //$$ ctx.drawString(
//#endif
//#if MC >= 12001
                this.font,
//#endif
                I18n.tr("litematlist.label.amount"),
                this.panelLeft + 30,
                this.fieldY + 6,
                0xFFFFFFFF);
//#if MC < 260102

        // 输入框（只注册为 selectable，需要手动渲染）
//#endif
//#if MC >= 12001 && MC < 260102
        drawContext.fill(
//#elseif MC < 12001
        //$$ GuiComponent.fill(
                //$$ matrices,
//#endif
//#if MC < 260102
                this.panelLeft + 88,
                this.fieldY - 2,
                this.panelLeft + 212,
                this.fieldY + FIELD_HEIGHT + 2,
                0xFF000000);
        if (this.valueField != null) {
//#endif
//#if MC >= 12001 && MC < 260102
            this.valueField.render(drawContext, mouseX, mouseY, partialTicks);
//#elseif MC < 12001
            //$$ this.valueField.render(matrices, mouseX, mouseY, partialTicks);
//#endif
//#if MC < 260102
        }
//#else
        //$$ drawField(ctx, this.valueField);
//#endif

        String rangeText =
                this.minValue > 0
                        ? I18n.tr(
                                "litematlist.hint.amount_range",
                                String.valueOf(this.minValue),
                                String.valueOf(MAX_VALUE))
                        : I18n.tr("litematlist.hint.amount_range_zero", String.valueOf(MAX_VALUE));
//#if MC >= 12001 && MC < 260102
        drawContext.drawCenteredString(
//#elseif MC < 12001
        //$$ this.font.drawShadow(
                //$$ matrices,
                //$$ rangeText,
                //$$ this.width / 2 - this.font.width(rangeText) / 2,
                //$$ this.panelTop + 90,
                //$$ 0xFFAAAAAA);
//#else
        //$$ ctx.drawCenteredString(
//#endif
//#if MC >= 12001
                this.font, rangeText, this.width / 2, this.panelTop + 90, 0xFFAAAAAA);
//#endif
//#if MC < 260102

//#endif
        if (this.errorText != null) {
//#if MC >= 12001 && MC < 260102
            drawContext.drawCenteredString(
//#elseif MC < 12001
            //$$ this.font.drawShadow(
                    //$$ matrices,
                    //$$ this.errorText,
                    //$$ this.width / 2 - this.font.width(this.errorText) / 2,
                    //$$ this.panelTop + 106,
                    //$$ 0xFFFF5555);
//#else
            //$$ ctx.drawCenteredString(
//#endif
//#if MC >= 12001
                    this.font, this.errorText, this.width / 2, this.panelTop + 106, 0xFFFF5555);
//#endif
        }
    }

    @Override
//#if MC >= 12110 && MC < 260102
    public boolean mouseClicked(MouseButtonEvent click, boolean doubleClick) {
        clearFieldFocusIfOutside(click.x(), click.y());
        return super.mouseClicked(click, doubleClick);
//#elseif MC < 12110
    //$$ public boolean mouseClicked(double mouseX, double mouseY, int mouseButton) {
        //$$ clearFieldFocusIfOutside(mouseX, mouseY);
        //$$ return super.mouseClicked(mouseX, mouseY, mouseButton);
//#endif
//#if MC < 260102
    }

    /** 点击输入框以外的空白处时取消输入焦点（隐藏光标并停止键盘输入） */
    private void clearFieldFocusIfOutside(double mouseX, double mouseY) {
        if (this.valueField == null) {
            return;
        }
        // 直接用输入框布局坐标判断（1.17 的 TextFieldWidget 没有 getX()/getY()）
        int fieldX = this.panelLeft + 90;
        int fieldTop = this.fieldY;
        if (mouseX >= fieldX
                && mouseX < fieldX + 120
                && mouseY >= fieldTop
                && mouseY < fieldTop + FIELD_HEIGHT) {
            return;
        }
//#endif
//#if MC >= 11904 && MC < 260102
        this.valueField.setFocused(false);
        this.setFocused((GuiEventListener) null);
//#elseif MC == 11701
        //$$ this.valueField.setFocus(false);
//#endif
//#if MC < 260102
    }

    @Override
//#endif
//#if MC >= 12110 && MC < 260102
    public boolean keyPressed(KeyEvent input) {
        if (input.key() == 256) {
//#elseif MC < 12110
    //$$ public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        //$$ if (keyCode == 256) {
//#endif
//#if MC < 260102
            Minecraft.getInstance().setScreen(this.parent);
//#else
    //$$ public boolean keyPressed(KeyEvent event) {
//#endif
//#if MC >= 260102 && MC < 260300
        //$$ if (event.key() == 256) {
//#elseif MC >= 260300
        //$$ if (event.key() == 41) {
//#endif
//#if MC >= 260102
            //$$ Minecraft.getInstance().setScreenAndShow(this.parent);
//#endif
            return true;
        }
//#if MC >= 12110 && MC < 260102
        if (input.key() == 257 || input.key() == 335) {
//#elseif MC < 12110
        //$$ if (keyCode == 257 || keyCode == 335) {
//#endif
//#if MC < 260102
            confirm();
            return true;
        }
//#endif
//#if MC >= 12110 && MC < 260102
        return super.keyPressed(input);
//#elseif MC < 12110
        //$$ return super.keyPressed(keyCode, scanCode, modifiers);
//#else
        //$$ return super.keyPressed(event);
    //$$ }
//$$
    //$$ /** 手动绘制输入框（EditBox 文本在 26.x 不会自动渲染） */
    //$$ private void drawField(GuiContext ctx, EditBox field) {
        //$$ if (field == null) return;
        //$$ int x1 = field.getX() - 2;
        //$$ int y1 = field.getY() - 2;
        //$$ int x2 = field.getX() + field.getWidth() + 2;
        //$$ int y2 = field.getY() + field.getHeight() + 2;
        //$$ ctx.fill(x1, y1, x2, y1 + 1, 0xFFFFFFFF);
        //$$ ctx.fill(x1, y2 - 1, x2, y2, 0xFFFFFFFF);
        //$$ ctx.fill(x1, y1, x1 + 1, y2, 0xFFFFFFFF);
        //$$ ctx.fill(x2 - 1, y1, x2, y2, 0xFFFFFFFF);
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
        //$$ }
//#endif
    }
}
