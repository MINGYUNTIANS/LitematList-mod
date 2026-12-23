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
import net.minecraft.world.item.ItemStack;

import java.util.function.Consumer;

/**
 * Amount input screen (26.x): player enters the amount of items to add or modify.
 * Add flow range is 1..2^25; manual count edit allows 0 (remove).
 */
public class MaterialAmountInputScreen extends GuiBase {

    private static final int MAX_VALUE = 1 << 25;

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

        this.valueField = new EditBox(this.font, this.panelLeft + 90, this.fieldY, 120, 20, Component.empty());
        this.valueField.setMaxLength(10);
        this.valueField.setValue(String.valueOf(this.initialValue));
        this.valueField.setBordered(false);
        this.addRenderableWidget(this.valueField);
        this.setFocused(this.valueField);

        int buttonY = this.panelTop + this.panelHeight - 30;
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

        ctx.fill(this.panelLeft, this.panelTop, this.panelLeft + this.panelWidth,
                this.panelTop + this.panelHeight, 0x80000000);
        if (this.icon != null && !this.icon.isEmpty()) {
            ctx.renderItem(this.icon, this.panelLeft + 14, this.panelTop + 18);
        }
        ctx.drawString(this.font, this.itemName, this.panelLeft + 36, this.panelTop + 22, 0xFFFFFFFF);
        ctx.drawString(this.font, I18n.tr("litematlist.label.amount"),
                this.panelLeft + 30, this.fieldY + 6, 0xFFFFFFFF);
        drawField(ctx, this.valueField);

        String rangeText = this.minValue > 0
                ? I18n.tr("litematlist.hint.amount_range", String.valueOf(this.minValue), String.valueOf(MAX_VALUE))
                : I18n.tr("litematlist.hint.amount_range_zero", String.valueOf(MAX_VALUE));
        ctx.drawCenteredString(this.font, rangeText, this.width / 2, this.panelTop + 90, 0xFFAAAAAA);
        if (this.errorText != null) {
            ctx.drawCenteredString(this.font, this.errorText, this.width / 2, this.panelTop + 106, 0xFFFF5555);
        }
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
//#if MC == 260300 || MC == 260400
        if (event.key() == 41) { // ESC
//#else
        if (event.key() == 256) { // ESC
//#endif
            Minecraft.getInstance().setScreenAndShow(this.parent);
            return true;
        }
        return super.keyPressed(event);
    }

    /** 手动绘制输入框（EditBox 文本在 26.x 不会自动渲染） */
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
}
