package com.litematlist.gui;
//#if MC == 11701
//$$import net.minecraft.text.LiteralText;
//#endif

import com.litematlist.I18n;
import com.litematlist.LitematListMod;
import fi.dy.masa.malilib.gui.GuiBase;
import fi.dy.masa.malilib.gui.button.ButtonGeneric;
import fi.dy.masa.malilib.gui.button.IButtonActionListener;
import net.minecraft.client.MinecraftClient;
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
import net.minecraft.client.gui.DrawContext;
//#endif
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
//#if MC == 11701 || MC == 11904
//$$import net.minecraft.client.gui.DrawableHelper;
//#endif
//#if MC == 11701 || MC == 11904
//$$import net.minecraft.client.util.math.MatrixStack;
//#endif

/**
 * 新建空材料列表界面 —— 输入列表名称，创建一个没有文件来源、物品全靠手动添加的普通材料列表。
 */
public class ManualListCreateScreen extends GuiBase {

    private final GuiBase parent;
    private TextFieldWidget textField;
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

//#if MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
        this.textField = new TextFieldWidget(this.textRenderer, fieldX, fieldY, fieldWidth, 20, Text.empty());
//#elseif MC == 11701
//$$        this.textField = new TextFieldWidget(this.textRenderer, fieldX, fieldY, fieldWidth, 20, LiteralText.EMPTY);
//#endif
        this.textField.setMaxLength(50);
        this.textField.setDrawsBackground(false);
        this.addSelectableChild(this.textField);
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
                MinecraftClient.getInstance().setScreen(this.parent));
    }

    private void confirmCreate() {
        if (this.textField == null) return;
        String name = this.textField.getText().trim();
        if (name.isEmpty()) return;
        // 阻止保留名称（与导出目录重名）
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
        LitematListMod.LOGGER.info("[ManualListCreateScreen] 已创建空材料列表: {}", name);
        MinecraftClient.getInstance().setScreen(new MaterialListScreen());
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
        super.render(drawContext, mouseX, mouseY, partialTicks);
//#elseif MC == 11701 || MC == 11904
//$$        super.render(matrices, mouseX, mouseY, partialTicks);
//#endif

        String hint = I18n.tr("litematlist.hint.enter_list_name");
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
        drawContext.drawCenteredTextWithShadow(this.textRenderer, hint,
                this.width / 2, this.height / 2 - 40, 0xFFFFFFFF);
//#elseif MC == 11701 || MC == 11904
//$$        this.textRenderer.drawWithShadow(matrices, hint,
//$$                this.width / 2 - this.textRenderer.getWidth(hint) / 2, this.height / 2 - 40, 0xFFFFFFFF);
//#endif

        if (this.duplicateName) {
            String dup = I18n.tr("litematlist.error.duplicate_name");
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
            drawContext.drawCenteredTextWithShadow(this.textRenderer, dup,
                    this.width / 2, this.height / 2 - 52, 0xFFFF5555);
//#elseif MC == 11701 || MC == 11904
//$$            this.textRenderer.drawWithShadow(matrices, dup,
//$$                    this.width / 2 - this.textRenderer.getWidth(dup) / 2, this.height / 2 - 52, 0xFFFF5555);
//#endif
        }

        if (this.textField != null) {
//#if MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
            int x1 = this.textField.getX() - 2;
//#elseif MC == 11701
//$$            int x1 = this.textField.x - 2;
//#endif
//#if MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
            int y1 = this.textField.getY() - 2;
//#elseif MC == 11701
//$$            int y1 = this.textField.y - 2;
//#endif
//#if MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
            int x2 = this.textField.getX() + this.textField.getWidth() + 2;
//#elseif MC == 11701
//$$            int x2 = this.textField.x + this.textField.getWidth() + 2;
//#endif
//#if MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
            int y2 = this.textField.getY() + this.textField.getHeight() + 2;
//#elseif MC == 11701
//$$            int y2 = this.textField.y + this.textField.getHeight() + 2;
//#endif
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
            drawContext.fill(x1 + 1, y1 + 1, x2 - 1, y2 - 1, 0x4D000000);
//#elseif MC == 11701 || MC == 11904
//$$            DrawableHelper.fill(matrices, x1 + 1, y1 + 1, x2 - 1, y2 - 1, 0x4D000000);
//#endif
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
            drawContext.fill(x1, y1, x2, y1 + 1, 0xFFFFFFFF);
//#elseif MC == 11701 || MC == 11904
//$$            DrawableHelper.fill(matrices, x1, y1, x2, y1 + 1, 0xFFFFFFFF);
//#endif
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
            drawContext.fill(x1, y2 - 1, x2, y2, 0xFFFFFFFF);
//#elseif MC == 11701 || MC == 11904
//$$            DrawableHelper.fill(matrices, x1, y2 - 1, x2, y2, 0xFFFFFFFF);
//#endif
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
            drawContext.fill(x1, y1, x1 + 1, y2, 0xFFFFFFFF);
//#elseif MC == 11701 || MC == 11904
//$$            DrawableHelper.fill(matrices, x1, y1, x1 + 1, y2, 0xFFFFFFFF);
//#endif
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
            drawContext.fill(x2 - 1, y1, x2, y2, 0xFFFFFFFF);
//#elseif MC == 11701 || MC == 11904
//$$            DrawableHelper.fill(matrices, x2 - 1, y1, x2, y2, 0xFFFFFFFF);
//#endif

            String text = this.textField.getText();
//#if MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
            int textX = this.textField.getX() + 4;
//#elseif MC == 11701
//$$            int textX = this.textField.x + 4;
//#endif
//#if MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
            int textY = this.textField.getY() + (this.textField.getHeight() - 8) / 2;
//#elseif MC == 11701
//$$            int textY = this.textField.y + (this.textField.getHeight() - 8) / 2;
//#endif
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
            drawContext.drawText(this.textRenderer, text, textX, textY, 0xFFFFFFFF, false);
//#elseif MC == 11701 || MC == 11904
//$$            this.textRenderer.draw(matrices, text, textX, textY, 0xFFFFFFFF);
//#endif
            if (this.textField.isFocused() && System.currentTimeMillis() % 1000 < 500) {
                int cursorPos = this.textField.getCursor();
                String beforeCursor = text.substring(0, Math.min(cursorPos, text.length()));
                int cursorX = textX + this.textRenderer.getWidth(beforeCursor);
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
                drawContext.fill(cursorX, y1 + 4, cursorX + 1, y2 - 4, 0xFFFFFFFF);
//#elseif MC == 11701 || MC == 11904
//$$                DrawableHelper.fill(matrices, cursorX, y1 + 4, cursorX + 1, y2 - 4, 0xFFFFFFFF);
//#endif
            }
        }
    }
}
