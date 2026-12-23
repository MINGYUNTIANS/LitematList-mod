package com.litematlist.gui;

import com.litematlist.I18n;
import fi.dy.masa.malilib.gui.GuiBase;
import fi.dy.masa.malilib.gui.button.ButtonGeneric;
import fi.dy.masa.malilib.gui.button.IButtonActionListener;
import fi.dy.masa.malilib.render.GuiContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

import java.util.function.Consumer;

/**
 * 修改材料总计数量界面（26.x）：
 * 上方为「总计」输入框，下方提供 + - × ÷ 四个子输入框与【执行】按钮，
 * 玩家可像计算器一样多次对总计数量进行运算，点击【确定】后写入。
 */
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
        this.totalFieldY = this.panelTop + 22;
        this.opStartY = this.panelTop + 64;

        this.totalField = createField(this.panelLeft + 80, this.totalFieldY, 130,
                String.valueOf(this.initialTotal));
        this.setFocused((net.minecraft.client.gui.components.events.GuiEventListener) this.totalField);

        String[] defaults = {"0", "0", "1", "1"};
        for (int i = 0; i < 4; i++) {
            int rowY = this.opStartY + i * 23;
            this.opFields[i] = createField(this.panelLeft + 30, rowY, 80, defaults[i]);

            final int opIndex = i;
            ButtonGeneric execBtn = new ButtonGeneric(this.panelLeft + 120, rowY, 50, FIELD_HEIGHT,
                    I18n.tr("litematlist.button.execute"));
            execBtn.setRenderDefaultBackground(true);
            this.addButton(execBtn, (IButtonActionListener) (b, mb) -> execute(opIndex));
        }

        int buttonY = this.panelTop + this.panelHeight - 28;
        ButtonGeneric cancelBtn = new ButtonGeneric(this.width / 2 - 85, buttonY, 80, 20,
                I18n.tr("litematlist.button.cancel"));
        cancelBtn.setRenderDefaultBackground(true);
        this.addButton(cancelBtn, (IButtonActionListener) (b, mb) ->
                Minecraft.getInstance().setScreenAndShow(this.parent));

        ButtonGeneric confirmBtn = new ButtonGeneric(this.width / 2 + 5, buttonY, 80, 20,
                I18n.tr("litematlist.button.confirm"));
        confirmBtn.setRenderDefaultBackground(true);
        this.addButton(confirmBtn, (IButtonActionListener) (b, mb) -> confirm());
    }

    private EditBox createField(int x, int y, int width, String value) {
        EditBox field = new EditBox(this.font, x, y, width, FIELD_HEIGHT, Component.empty());
        field.setMaxLength(10);
        field.setValue(value);
        field.setBordered(false);
        this.addRenderableWidget(field);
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
            case 2 -> result = total * operand;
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
            result = Math.max(0, Math.min(MAX_VALUE,
                    Integer.parseInt(this.totalField.getValue().trim())));
        } catch (NumberFormatException ignored) {
            // 输入框内容非法时沿用上一次执行后的数值
        }
        this.onConfirm.accept(result);
        Minecraft.getInstance().setScreenAndShow(this.parent);
    }

    @Override
//#if MC == 260400
    public void extractRenderState(GuiGraphicsExtractor gfx) {
        int mouseX = gfx.mouseX();
        int mouseY = gfx.mouseY();
        float partialTicks = gfx.partialTicks();
//#else
    public void extractRenderState(GuiGraphicsExtractor gfx, int mouseX, int mouseY, float partialTicks) {
//#endif
        GuiContext ctx = GuiContext.fromGuiGraphics(gfx);
//#if MC == 260400
        this.extractBackground(gfx);
//#else
        this.extractBackground(gfx, mouseX, mouseY, partialTicks);
//#endif
//#if MC == 260400
        super.extractRenderState(gfx);
//#else
        super.extractRenderState(gfx, mouseX, mouseY, partialTicks);
//#endif

        // 标签（在界面背景与按钮之后绘制，避免被覆盖）
        ctx.drawString(this.font, I18n.tr("litematlist.label.total_count"),
                this.panelLeft + 10, this.totalFieldY + 5, 0xFFFFFFFF);
        String[] ops = {"+", "-", "×", "÷"};
        for (int i = 0; i < 4; i++) {
            ctx.drawString(this.font, ops[i], this.panelLeft + 10,
                    this.opStartY + i * 23 + 5, 0xFFFFFFFF);
        }

        // 输入框需要手动绘制（EditBox 文本在 26.x 不会自动渲染）
        drawField(ctx, this.totalField);
        for (EditBox field : this.opFields) {
            drawField(ctx, field);
        }
    }

    /** 手动绘制输入框 */
    private void drawField(GuiContext ctx, EditBox field) {
        if (field == null) return;
        int x1 = field.getX() - 2;
        int y1 = field.getY() - 2;
        int x2 = field.getX() + field.getWidth() + 2;
        int y2 = field.getY() + field.getHeight() + 2;
        ctx.fill(x1, y1, x2, y1 + 1, 0xFFFFFFFF);
        ctx.fill(x1, y2 - 1, x2, y2, 0xFFFFFFFF);
        ctx.fill(x1, y1, x1 + 1, y2, 0xFFFFFFFF);
        ctx.fill(x2 - 1, y1, x2, y2, 0xFFFFFFFF);
        ctx.fill(x1 + 1, y1 + 1, x2 - 1, y2 - 1, 0x4D000000);
        ctx.fill(field.getX(), field.getY(), field.getX() + field.getWidth(),
                field.getY() + field.getHeight(), 0x4D333333);

        String text = field.getValue();
        int textX = field.getX() + 4;
        int textY = field.getY() + (field.getHeight() - 8) / 2;
        ctx.drawString(this.font, text, textX, textY, 0xFFFFFFFF);

        if (field.isFocused() && System.currentTimeMillis() % 1000 < 500) {
            int cursorPos = field.getCursorPosition();
            String beforeCursor = text.substring(0, Math.min(cursorPos, text.length()));
            int cursorX = textX + this.font.width(beforeCursor);
            ctx.fill(cursorX, field.getY() + 2, cursorX + 1,
                    field.getY() + field.getHeight() - 2, 0xFFFFFFFF);
        }
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
//#if MC == 260300 || MC == 260400
        if (event.key() == 41) { // 26.3+ SDL scancode：ESC 返回
//#else
        if (event.key() == 256) { // ESC 返回
//#endif
            Minecraft.getInstance().setScreenAndShow(this.parent);
            return true;
        }
        return super.keyPressed(event);
    }
}
