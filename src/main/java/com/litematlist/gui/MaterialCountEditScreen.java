package com.litematlist.gui;

import com.litematlist.I18n;
import fi.dy.masa.malilib.gui.GuiBase;
import fi.dy.masa.malilib.gui.button.ButtonGeneric;
import fi.dy.masa.malilib.gui.button.IButtonActionListener;
import net.minecraft.client.MinecraftClient;
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
import net.minecraft.client.gui.DrawContext;
//#elseif MC == 11701 || MC == 11904
//$$import net.minecraft.client.gui.DrawableHelper;
//$$import net.minecraft.client.util.math.MatrixStack;
//#endif
//#if MC == 11701
//$$import net.minecraft.text.LiteralText;
//#endif
//#if MC == 12110 || MC == 12111
import net.minecraft.client.input.KeyInput;
//#endif
import net.minecraft.client.gui.widget.TextFieldWidget;
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
import net.minecraft.text.Text;
//#endif

import java.util.function.Consumer;

/**
 * 修改材料总计数量界面：
 * 上方为「总计」输入框，下方提供 + - × ÷ 四个子输入框与【执行】按钮，
 * 玩家可像计算器一样多次对总计数量进行运算，点击【确定】后写入。
 */
public class MaterialCountEditScreen extends GuiBase {

    private static final int MAX_VALUE = 999999999;
    private static final int FIELD_HEIGHT = 18;

    private final GuiBase parent;
    private final int initialTotal;
    private final Consumer<Integer> onConfirm;

    private TextFieldWidget totalField;
    private final TextFieldWidget[] opFields = new TextFieldWidget[4];
    private int totalValue;

    private int panelLeft;
    private int panelTop;
    private int panelWidth;
    private int panelHeight;
    private int totalFieldX;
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
        this.totalFieldX = this.panelLeft + 80;
        this.totalFieldY = this.panelTop + 22;
        this.opStartY = this.panelTop + 64;

        this.totalField = createField(this.totalFieldX, this.totalFieldY, 130,
                String.valueOf(this.initialTotal));
        this.addSelectableChild(this.totalField);
        this.setFocused(this.totalField);

        String[] defaults = {"0", "0", "1", "1"};
        for (int i = 0; i < 4; i++) {
            int rowY = this.opStartY + i * 23;
            TextFieldWidget field = createField(this.panelLeft + 30, rowY, 80, defaults[i]);
            this.opFields[i] = field;
            this.addSelectableChild(field);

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
                MinecraftClient.getInstance().setScreen(this.parent));

        ButtonGeneric confirmBtn = new ButtonGeneric(this.width / 2 + 5, buttonY, 80, 20,
                I18n.tr("litematlist.button.confirm"));
        confirmBtn.setRenderDefaultBackground(true);
        this.addButton(confirmBtn, (IButtonActionListener) (b, mb) -> confirm());
    }

    private TextFieldWidget createField(int x, int y, int width, String value) {
//#if MC == 11701
//$$        TextFieldWidget field = new TextFieldWidget(this.textRenderer, x, y, width, FIELD_HEIGHT,
//$$                new LiteralText(""));
//#else
        TextFieldWidget field = new TextFieldWidget(this.textRenderer, x, y, width, FIELD_HEIGHT,
                Text.empty());
//#endif
        field.setMaxLength(10);
        field.setText(value);
        return field;
    }

    /** 执行第 index 个运算：0=+ 1=- 2=× 3=÷ */
    private void execute(int index) {
        if (this.opFields[index] == null || this.totalField == null) {
            return;
        }
        long operand;
        try {
            String text = this.opFields[index].getText().trim();
            if (text.isEmpty()) {
                text = index < 2 ? "0" : "1";
            }
            operand = Long.parseLong(text);
        } catch (NumberFormatException e) {
            return;
        }
        long total;
        try {
            total = Long.parseLong(this.totalField.getText().trim());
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
        this.totalField.setText(String.valueOf(this.totalValue));
    }

    private void confirm() {
        int result = this.totalValue;
        try {
            result = Math.max(0, Math.min(MAX_VALUE,
                    Integer.parseInt(this.totalField.getText().trim())));
        } catch (NumberFormatException ignored) {
            // 输入框内容非法时沿用上一次执行后的数值
        }
        this.onConfirm.accept(result);
        MinecraftClient.getInstance().setScreen(this.parent);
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
        Object ui = drawContext;
//#elseif MC == 11701 || MC == 11904
//$$        Object ui = matrices;
//#endif

//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
        super.render(drawContext, mouseX, mouseY, partialTicks);
//#elseif MC == 11701 || MC == 11904
//$$        super.render(matrices, mouseX, mouseY, partialTicks);
//#endif

        // 标签（在界面背景与按钮之后绘制，避免被覆盖）
        drawText(ui, this.panelLeft + 10, this.totalFieldY + 5,
                I18n.tr("litematlist.label.total_count"));
        String[] ops = {"+", "-", "×", "÷"};
        for (int i = 0; i < 4; i++) {
            drawText(ui, this.panelLeft + 10, this.opStartY + i * 23 + 5, ops[i]);
        }

        // 输入框只注册为 selectable，需要手动渲染
        renderField(ui, this.totalField, mouseX, mouseY, partialTicks);
        for (TextFieldWidget field : this.opFields) {
            renderField(ui, field, mouseX, mouseY, partialTicks);
        }
    }

    private void drawText(Object ui, int x, int y, String text) {
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
        ((DrawContext) ui).drawText(this.textRenderer, text, x, y, 0xFFFFFFFF, false);
//#elseif MC == 11701 || MC == 11904
//$$        this.textRenderer.draw((MatrixStack) ui, text, x, y, 0xFFFFFFFF);
//#endif
    }

    private void renderField(Object ui, TextFieldWidget field, int mouseX, int mouseY, float partialTicks) {
        if (field == null) {
            return;
        }
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
        field.render((DrawContext) ui, mouseX, mouseY, partialTicks);
//#elseif MC == 11701 || MC == 11904
//$$        field.render((MatrixStack) ui, mouseX, mouseY, partialTicks);
//#endif
    }

//#if MC == 12110 || MC == 12111
    @Override
    public boolean mouseClicked(net.minecraft.client.gui.Click click, boolean doubleClick) {
        clearFieldFocusIfOutside(click.x(), click.y());
        return super.mouseClicked(click, doubleClick);
    }
//#elseif MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108
//$$    @Override
//$$    public boolean mouseClicked(double mouseX, double mouseY, int mouseButton) {
//$$        clearFieldFocusIfOutside(mouseX, mouseY);
//$$        return super.mouseClicked(mouseX, mouseY, mouseButton);
//$$    }
//#endif

    /** 点击输入框以外的空白处时取消输入焦点（隐藏光标并停止键盘输入） */
    private void clearFieldFocusIfOutside(double mouseX, double mouseY) {
        // 直接用输入框布局坐标判断（1.17 的 TextFieldWidget 没有 getX()/getY()）
        if (isInsideRect(mouseX, mouseY, this.totalFieldX, this.totalFieldY, 130, FIELD_HEIGHT)) {
            return;
        }
        for (int i = 0; i < 4; i++) {
            if (isInsideRect(mouseX, mouseY, this.panelLeft + 30, this.opStartY + i * 23, 80, FIELD_HEIGHT)) {
                return;
            }
        }
//#if MC == 11701
//$$        if (this.totalField != null) this.totalField.setTextFieldFocused(false);
//$$        for (TextFieldWidget field : this.opFields) {
//$$            if (field != null) field.setTextFieldFocused(false);
//$$        }
//#else
        if (this.totalField != null) this.totalField.setFocused(false);
        for (TextFieldWidget field : this.opFields) {
            if (field != null) field.setFocused(false);
        }
        this.setFocused((net.minecraft.client.gui.Element) null);
//#endif
    }

    private static boolean isInsideRect(double mouseX, double mouseY, int x, int y, int width, int height) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }

//#if MC == 12110 || MC == 12111
    @Override
    public boolean keyPressed(KeyInput input) {
        if (input.key() == 256) {
            MinecraftClient.getInstance().setScreen(this.parent);
            return true;
        }
        return super.keyPressed(input);
    }
//#elseif MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108
//$$    @Override
//$$    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
//$$        if (keyCode == 256) {
//$$            MinecraftClient.getInstance().setScreen(this.parent);
//$$            return true;
//$$        }
//$$        return super.keyPressed(keyCode, scanCode, modifiers);
//$$    }
//#endif
}
