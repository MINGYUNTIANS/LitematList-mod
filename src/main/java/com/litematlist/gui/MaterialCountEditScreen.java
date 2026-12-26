package com.litematlist.gui;

import com.litematlist.material.MaterialAmounts;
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
//#if MC >= 11904
import net.minecraft.client.gui.components.events.GuiEventListener;
//#else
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

import java.util.function.Consumer;

//#if MC < 260102
/**
 * 修改材料总计数量界面：
 * 上方为「总计」输入框，下方提供 + - × ÷ 四个子输入框与【执行】按钮，
 * 玩家可像计算器一样多次对总计数量进行运算，点击【确定】后写入。
 */
//#else
//$$ /**
 //$$ * 修改材料总计数量界面（26.x）：
 //$$ * 上方为「总计」输入框，下方提供 + - × ÷ 四个子输入框与【执行】按钮，
 //$$ * 玩家可像计算器一样多次对总计数量进行运算，点击【确定】后写入。
 //$$ */
//#endif
public class MaterialCountEditScreen extends GuiBase {

    private static final int MAX_VALUE = 999999999;
    private static final int FIELD_HEIGHT = 18;

    private final GuiBase parent;
    private final int initialTotal;
    private final Consumer<Integer> onConfirm;

    private EditBox totalField;
    private final EditBox[] opFields = new EditBox[4];
    private int totalValue;

    private int panelLeft;
    private int panelTop;
    private int panelWidth;
    private int panelHeight;
//#if MC < 260102
    private int totalFieldX;
//#endif
    private int totalFieldY;
    private int opStartY;

    public MaterialCountEditScreen(GuiBase parent, int initialTotal, Consumer<Integer> onConfirm) {
        super();
        this.parent = parent;
        this.initialTotal = Math.max(0, initialTotal);
        this.totalValue = this.initialTotal;
        this.onConfirm = onConfirm;
        this.title = I18n.tr("litematlist.title.modify_count");
    }

    @Override
    public void initGui() {
        super.initGui();

        this.panelWidth = 280;
        this.panelHeight = 190;
        this.panelLeft = (this.width - this.panelWidth) / 2;
        this.panelTop = (this.height - this.panelHeight) / 2;
//#if MC < 260102
        this.totalFieldX = this.panelLeft + 80;
//#endif
        this.totalFieldY = this.panelTop + 22;
        this.opStartY = this.panelTop + 64;

        this.totalField =
                createField(
//#if MC < 260102
                        this.totalFieldX, this.totalFieldY, 130, String.valueOf(this.initialTotal));
        this.addWidget(this.totalField);
        this.setFocused(this.totalField);
//#else
                        //$$ this.panelLeft + 80,
                        //$$ this.totalFieldY,
                        //$$ 130,
                        //$$ String.valueOf(this.initialTotal));
        //$$ this.setFocused((GuiEventListener) this.totalField);
//#endif

        String[] defaults = {"0", "0", "1", "1"};
        for (int i = 0; i < 4; i++) {
            int rowY = this.opStartY + i * 23;
//#if MC < 260102
            EditBox field = createField(this.panelLeft + 30, rowY, 80, defaults[i]);
            this.opFields[i] = field;
            this.addWidget(field);
//#else
            //$$ this.opFields[i] = createField(this.panelLeft + 30, rowY, 80, defaults[i]);
//#endif

            final int opIndex = i;
            ButtonGeneric execBtn =
                    new ButtonGeneric(
                            this.panelLeft + 120,
                            rowY,
                            50,
                            FIELD_HEIGHT,
                            I18n.tr("litematlist.button.execute"));
            execBtn.setRenderDefaultBackground(true);
            this.addButton(execBtn, (IButtonActionListener) (b, mb) -> execute(opIndex));
        }

        int buttonY = this.panelTop + this.panelHeight - 28;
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

    private EditBox createField(int x, int y, int width, String value) {
//#if MC >= 11904
        EditBox field = new EditBox(this.font, x, y, width, FIELD_HEIGHT, Component.empty());
//#else
        //$$ EditBox field = new EditBox(this.font, x, y, width, FIELD_HEIGHT, new TextComponent(""));
//#endif
        field.setMaxLength(10);
        field.setValue(value);
//#if MC >= 260102
        //$$ field.setBordered(false);
        //$$ this.addRenderableWidget(field);
//#endif
        return field;
    }

    /** 执行第 index 个运算：0=+ 1=- 2=× 3=÷ */
    private void execute(int index) {
        if (this.opFields[index] == null || this.totalField == null) {
            return;
        }
        long operand;
        try {
            String text = this.opFields[index].getValue().trim();
            if (text.isEmpty()) {
                text = index < 2 ? "0" : "1";
            }
            operand = Long.parseLong(text);
        } catch (NumberFormatException e) {
            return;
        }
        long total;
        try {
            total = Long.parseLong(this.totalField.getValue().trim());
        } catch (NumberFormatException e) {
            total = this.totalValue;
        }
        long result;
        switch (index) {
            case 0 -> result = total + operand;
            case 1 -> result = total - operand;
            case 2 -> result = MaterialAmounts.multiply(total, operand, MAX_VALUE);
            default -> {
                if (operand == 0) {
                    return; // 除数为 0 时不执行
                }
                result = total / operand;
            }
        }
        result = Math.max(0, Math.min(MAX_VALUE, result));
        this.totalValue = (int) result;
        this.totalField.setValue(String.valueOf(this.totalValue));
    }

    private void confirm() {
        int result = this.totalValue;
        try {
            result =
                    Math.max(
                            0,
                            Math.min(
                                    MAX_VALUE,
                                    Integer.parseInt(this.totalField.getValue().trim())));
        } catch (NumberFormatException ignored) {
            // 输入框内容非法时沿用上一次执行后的数值
        }
        this.onConfirm.accept(result);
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
//$$
        //$$ Object ui = matrices;
//$$
        //$$ super.render(matrices, mouseX, mouseY, partialTicks);
//#endif
//#if MC >= 12101 && MC < 260102
        this.renderBackground(drawContext, mouseX, mouseY, partialTicks);
//#elseif MC == 12001
        //$$ this.renderBackground(drawContext);
//#endif
//#if MC >= 12001 && MC < 260102

        Object ui = drawContext;

        super.render(drawContext, mouseX, mouseY, partialTicks);
//#elseif MC >= 260102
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

        // 标签（在界面背景与按钮之后绘制，避免被覆盖）
//#if MC < 260102
        drawText(
                ui,
//#else
        //$$ ctx.drawString(
                //$$ this.font,
                //$$ I18n.tr("litematlist.label.total_count"),
//#endif
                this.panelLeft + 10,
                this.totalFieldY + 5,
//#if MC < 260102
                I18n.tr("litematlist.label.total_count"));
//#else
                //$$ 0xFFFFFFFF);
//#endif
        String[] ops = {"+", "-", "×", "÷"};
        for (int i = 0; i < 4; i++) {
//#if MC < 260102
            drawText(ui, this.panelLeft + 10, this.opStartY + i * 23 + 5, ops[i]);
        }

        // 输入框只注册为 selectable，需要手动渲染
        renderField(ui, this.totalField, mouseX, mouseY, partialTicks);
//#else
            //$$ ctx.drawString(
                    //$$ this.font, ops[i], this.panelLeft + 10, this.opStartY + i * 23 + 5, 0xFFFFFFFF);
        //$$ }
//$$
        //$$ // 输入框需要手动绘制（EditBox 文本在 26.x 不会自动渲染）
        //$$ drawField(ctx, this.totalField);
//#endif
        for (EditBox field : this.opFields) {
//#if MC < 260102
            renderField(ui, field, mouseX, mouseY, partialTicks);
        }
    }

    private void drawText(Object ui, int x, int y, String text) {
//#endif
//#if MC >= 12001 && MC < 260102
        ((GuiGraphics) ui).drawString(this.font, text, x, y, 0xFFFFFFFF, false);
//#elseif MC < 12001
        //$$ this.font.draw((PoseStack) ui, text, x, y, 0xFFFFFFFF);
//#endif
//#if MC < 260102
    }

    private void renderField(Object ui, EditBox field, int mouseX, int mouseY, float partialTicks) {
        if (field == null) {
            return;
        }
//#endif
//#if MC >= 12001 && MC < 260102
        field.render((GuiGraphics) ui, mouseX, mouseY, partialTicks);
//#elseif MC < 12001
        //$$ field.render((PoseStack) ui, mouseX, mouseY, partialTicks);
//#endif
//#if MC < 260102
    }

    @Override
//#endif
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
        // 直接用输入框布局坐标判断（1.17 的 TextFieldWidget 没有 getX()/getY()）
        if (isInsideRect(mouseX, mouseY, this.totalFieldX, this.totalFieldY, 130, FIELD_HEIGHT)) {
            return;
        }
        for (int i = 0; i < 4; i++) {
            if (isInsideRect(
                    mouseX,
                    mouseY,
                    this.panelLeft + 30,
                    this.opStartY + i * 23,
                    80,
                    FIELD_HEIGHT)) {
                return;
            }
        }
//#endif
//#if MC >= 11904 && MC < 260102
        if (this.totalField != null) this.totalField.setFocused(false);
//#elseif MC == 11701
        //$$ if (this.totalField != null) this.totalField.setFocus(false);
//#endif
//#if MC < 260102
        for (EditBox field : this.opFields) {
//#endif
//#if MC >= 11904 && MC < 260102
            if (field != null) field.setFocused(false);
        }
        this.setFocused((GuiEventListener) null);
//#elseif MC == 11701
            //$$ if (field != null) field.setFocus(false);
        //$$ }
//#endif
//#if MC < 260102
    }

    private static boolean isInsideRect(
            double mouseX, double mouseY, int x, int y, int width, int height) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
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
            //$$ drawField(ctx, field);
        //$$ }
    //$$ }
//$$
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
    //$$ }
//$$
    //$$ @Override
    //$$ public boolean keyPressed(KeyEvent event) {
//#endif
//#if MC >= 260102 && MC < 260300
        //$$ if (event.key() == 256) {
//#elseif MC >= 260300
        //$$ if (event.key() == 41) { // 26.3+ SDL scancode：ESC 返回
//#endif
//#if MC >= 260102
            //$$ Minecraft.getInstance().setScreenAndShow(this.parent);
//#endif
            return true;
        }
//#if MC >= 12110 && MC < 260102
        return super.keyPressed(input);
//#elseif MC < 12110
        //$$ return super.keyPressed(keyCode, scanCode, modifiers);
//#else
        //$$ return super.keyPressed(event);
//#endif
    }
}
