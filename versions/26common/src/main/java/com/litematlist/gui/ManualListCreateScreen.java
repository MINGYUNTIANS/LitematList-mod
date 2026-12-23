package com.litematlist.gui;

import com.litematlist.I18n;
import com.litematlist.LitematListMod;
import fi.dy.masa.malilib.gui.GuiBase;
import fi.dy.masa.malilib.gui.button.ButtonGeneric;
import fi.dy.masa.malilib.gui.button.IButtonActionListener;
import fi.dy.masa.malilib.render.GuiContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

/**
 * Create empty material list screen (26.x).
 */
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

        this.textField = new EditBox(this.font, fieldX, fieldY, fieldWidth, 20, Component.empty());
        this.textField.setMaxLength(50);
        this.textField.setBordered(false);
        this.addRenderableWidget(this.textField);
        this.setFocused(this.textField);

        int buttonY = this.height - 38;

        ButtonGeneric confirmBtn = new ButtonGeneric(this.width / 2 - 85, buttonY, 80, 20,
                I18n.tr("litematlist.button.confirm"));
        confirmBtn.setRenderDefaultBackground(true);
        this.addButton(confirmBtn, (IButtonActionListener) (b, mb) -> confirmCreate());

        ButtonGeneric cancelBtn = new ButtonGeneric(this.width / 2 + 5, buttonY, 80, 20,
                I18n.tr("litematlist.button.cancel"));
        cancelBtn.setRenderDefaultBackground(true);
        this.addButton(cancelBtn, (IButtonActionListener) (b, mb) ->
                Minecraft.getInstance().setScreenAndShow(this.parent));
    }

    private void confirmCreate() {
        if (this.textField == null) return;
        String name = this.textField.getValue().trim();
        if (name.isEmpty()) return;
        if ("rawmaterials".equalsIgnoreCase(name) || "project".equalsIgnoreCase(name) || "treetable".equalsIgnoreCase(name)) {
            this.duplicateName = true;
            return;
        }
        if (MaterialListScreen.hasEntryName(name)) {
            this.duplicateName = true;
            return;
        }
        this.duplicateName = false;
        MaterialListScreen.createManualList(name);
        LitematListMod.LOGGER.info("[ManualListCreateScreen] Created empty material list: {}", name);
        Minecraft.getInstance().setScreenAndShow(new MaterialListScreen());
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

        ctx.drawCenteredString(this.font, I18n.tr("litematlist.hint.enter_list_name"),
                this.width / 2, this.height / 2 - 40, 0xFFFFFFFF);
        if (this.duplicateName) {
            ctx.drawCenteredString(this.font, I18n.tr("litematlist.error.duplicate_name"),
                    this.width / 2, this.height / 2 - 52, 0xFFFF5555);
        }
        drawField(ctx, this.textField);
    }

    /** 手动绘制输入框（EditBox 文本在 26.x 不会自动渲染） */
    private void drawField(GuiContext ctx, EditBox field) {
        if (field == null) return;
        int x1 = field.getX() - 2;
        int y1 = field.getY() - 2;
        int x2 = field.getX() + field.getWidth() + 2;
        int y2 = field.getY() + field.getHeight() + 2;
        // 白色边框
        ctx.fill(x1, y1, x2, y1 + 1, 0xFFFFFFFF);
        ctx.fill(x1, y2 - 1, x2, y2, 0xFFFFFFFF);
        ctx.fill(x1, y1, x1 + 1, y2, 0xFFFFFFFF);
        ctx.fill(x2 - 1, y1, x2, y2, 0xFFFFFFFF);
        // 半透明填充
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
