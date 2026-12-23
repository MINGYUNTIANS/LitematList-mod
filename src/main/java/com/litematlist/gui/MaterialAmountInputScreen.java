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
//#if MC == 12110 || MC == 12111
import net.minecraft.client.input.KeyInput;
//#endif
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.item.ItemStack;
//#if MC == 11701
//$$import net.minecraft.text.LiteralText;
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
import net.minecraft.text.Text;
//#endif

import java.util.function.Consumer;

/**
 * 数量输入界面：玩家选中方块/物品后输入要添加（或修改）的数量。
 * 添加物品时范围限制为 1 ~ 2^25；修改手动添加数量时允许 0（表示移除）。
 */
public class MaterialAmountInputScreen extends GuiBase {

    private static final int MAX_VALUE = 1 << 25;
    private static final int FIELD_HEIGHT = 20;

    private final GuiBase parent;
    private final ItemStack icon;
    private final String itemName;
    private final int initialValue;
    private final int minValue;
    private final Consumer<Integer> onConfirm;

    private TextFieldWidget valueField;
    private String errorText = null;

    private int panelLeft;
    private int panelTop;
    private int panelWidth;
    private int panelHeight;
    private int fieldY;

    public MaterialAmountInputScreen(GuiBase parent, ItemStack icon, String itemName,
                                     int initialValue, int minValue, Consumer<Integer> onConfirm) {
        super();
        this.parent = parent;
        this.icon = icon;
        this.itemName = itemName;
        this.initialValue = Math.max(0, Math.min(MAX_VALUE, initialValue));
        this.minValue = Math.max(0, Math.min(MAX_VALUE, minValue));
        this.onConfirm = onConfirm;
        this.title = this.minValue > 0 ? I18n.tr("litematlist.title.add_item_amount")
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

//#if MC == 11701
//$$        this.valueField = new TextFieldWidget(this.textRenderer, this.panelLeft + 90, this.fieldY, 120, FIELD_HEIGHT,
//$$                new LiteralText(""));
//#else
        this.valueField = new TextFieldWidget(this.textRenderer, this.panelLeft + 90, this.fieldY, 120, FIELD_HEIGHT,
                Text.empty());
//#endif
        this.valueField.setMaxLength(10);
        this.valueField.setText(String.valueOf(this.initialValue));
        this.addSelectableChild(this.valueField);
        this.setFocused(this.valueField);

        int buttonY = this.panelTop + this.panelHeight - 30;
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

    private void confirm() {
        if (this.valueField == null) return;
        int value;
        try {
            value = Integer.parseInt(this.valueField.getText().trim());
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

        // 面板背景：必须画在 super.render 之前，否则会把【取消】/【确认】按钮盖住
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
        drawContext.fill(this.panelLeft, this.panelTop, this.panelLeft + this.panelWidth,
                this.panelTop + this.panelHeight, 0x80000000);
//#elseif MC == 11701 || MC == 11904
//$$        DrawableHelper.fill(matrices, this.panelLeft, this.panelTop, this.panelLeft + this.panelWidth,
//$$                this.panelTop + this.panelHeight, 0x80000000);
//#endif

//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
        super.render(drawContext, mouseX, mouseY, partialTicks);
//#elseif MC == 11701 || MC == 11904
//$$        super.render(matrices, mouseX, mouseY, partialTicks);
//#endif

        // 物品图标与名称
        if (this.icon != null && !this.icon.isEmpty()) {
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
            drawContext.drawItem(this.icon, this.panelLeft + 14, this.panelTop + 18);
//#elseif MC == 11701
//$$            MaterialDetailScreen.drawVanillaItemIcon(this.icon, this.panelLeft + 14, this.panelTop + 18);
//#elseif MC == 11904
//$$            MinecraftClient.getInstance().getItemRenderer().renderInGui(matrices, this.icon, this.panelLeft + 14, this.panelTop + 18);
//#endif
        }
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
        drawContext.drawTextWithShadow(this.textRenderer, this.itemName, this.panelLeft + 36, this.panelTop + 22, 0xFFFFFFFF);
//#elseif MC == 11701 || MC == 11904
//$$        this.textRenderer.drawWithShadow(matrices, this.itemName, this.panelLeft + 36, this.panelTop + 22, 0xFFFFFFFF);
//#endif

        // 数量标签
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
        drawContext.drawTextWithShadow(this.textRenderer, I18n.tr("litematlist.label.amount"),
                this.panelLeft + 30, this.fieldY + 6, 0xFFFFFFFF);
//#elseif MC == 11701 || MC == 11904
//$$        this.textRenderer.drawWithShadow(matrices, I18n.tr("litematlist.label.amount"),
//$$                this.panelLeft + 30, this.fieldY + 6, 0xFFFFFFFF);
//#endif

        // 输入框（只注册为 selectable，需要手动渲染）
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
        drawContext.fill(this.panelLeft + 88, this.fieldY - 2, this.panelLeft + 212, this.fieldY + FIELD_HEIGHT + 2, 0xFF000000);
//#elseif MC == 11701 || MC == 11904
//$$        DrawableHelper.fill(matrices, this.panelLeft + 88, this.fieldY - 2, this.panelLeft + 212, this.fieldY + FIELD_HEIGHT + 2, 0xFF000000);
//#endif
        if (this.valueField != null) {
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
            this.valueField.render(drawContext, mouseX, mouseY, partialTicks);
//#elseif MC == 11701 || MC == 11904
//$$            this.valueField.render(matrices, mouseX, mouseY, partialTicks);
//#endif
        }

        // 范围提示
        String rangeText = this.minValue > 0
                ? I18n.tr("litematlist.hint.amount_range", String.valueOf(this.minValue), String.valueOf(MAX_VALUE))
                : I18n.tr("litematlist.hint.amount_range_zero", String.valueOf(MAX_VALUE));
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
        drawContext.drawCenteredTextWithShadow(this.textRenderer, rangeText,
                this.width / 2, this.panelTop + 90, 0xFFAAAAAA);
//#elseif MC == 11701 || MC == 11904
//$$        this.textRenderer.drawWithShadow(matrices, rangeText,
//$$                this.width / 2 - this.textRenderer.getWidth(rangeText) / 2, this.panelTop + 90, 0xFFAAAAAA);
//#endif

        if (this.errorText != null) {
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
            drawContext.drawCenteredTextWithShadow(this.textRenderer, this.errorText,
                    this.width / 2, this.panelTop + 106, 0xFFFF5555);
//#elseif MC == 11701 || MC == 11904
//$$            this.textRenderer.drawWithShadow(matrices, this.errorText,
//$$                    this.width / 2 - this.textRenderer.getWidth(this.errorText) / 2, this.panelTop + 106, 0xFFFF5555);
//#endif
        }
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
        if (this.valueField == null) {
            return;
        }
        // 直接用输入框布局坐标判断（1.17 的 TextFieldWidget 没有 getX()/getY()）
        int fieldX = this.panelLeft + 90;
        int fieldTop = this.fieldY;
        if (mouseX >= fieldX && mouseX < fieldX + 120
                && mouseY >= fieldTop && mouseY < fieldTop + FIELD_HEIGHT) {
            return;
        }
//#if MC == 11701
//$$        this.valueField.setTextFieldFocused(false);
//#else
        this.valueField.setFocused(false);
        this.setFocused((net.minecraft.client.gui.Element) null);
//#endif
    }

//#if MC == 12110 || MC == 12111
    @Override
    public boolean keyPressed(KeyInput input) {
        if (input.key() == 256) {
            MinecraftClient.getInstance().setScreen(this.parent);
            return true;
        }
        if (input.key() == 257 || input.key() == 335) {
            confirm();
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
//$$        if (keyCode == 257 || keyCode == 335) {
//$$            confirm();
//$$            return true;
//$$        }
//$$        return super.keyPressed(keyCode, scanCode, modifiers);
//$$    }
//#endif
}
