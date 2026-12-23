package com.litematlist.gui;

import com.litematlist.I18n;
import com.litematlist.stocking.ChestCacheHolder;
import com.litematlist.stocking.ChestCacheSettings;
import fi.dy.masa.malilib.gui.GuiBase;
import fi.dy.masa.malilib.gui.button.ButtonGeneric;
import fi.dy.masa.malilib.gui.button.IButtonActionListener;
import net.minecraft.client.MinecraftClient;
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
import net.minecraft.client.gui.DrawContext;
//#endif
import net.minecraft.client.gui.widget.TextFieldWidget;
//#if MC == 12110 || MC == 12111
import net.minecraft.client.input.KeyInput;
//#endif
//#if MC == 11701
//$$import net.minecraft.text.LiteralText;
//#endif
import net.minecraft.text.Text;
//#if MC == 11701 || MC == 11904
//$$import net.minecraft.client.util.math.MatrixStack;
//#endif

/**
 * 缓存配置界面：设置「箱子追踪」的容器缓存有效时间（小时）。
 */
public class ChestCacheConfigScreen extends GuiBase {

    private final GuiBase parent;
    private TextFieldWidget hoursField;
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

//#if MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
        this.hoursField = new TextFieldWidget(this.textRenderer, fieldX, fieldY, fieldW, fieldH, Text.empty());
//#elseif MC == 11701
//$$        this.hoursField = new TextFieldWidget(this.textRenderer, fieldX, fieldY, fieldW, fieldH, LiteralText.EMPTY);
//#endif
        this.hoursField.setMaxLength(7);
        this.hoursField.setText(formatHours(ChestCacheHolder.hours));
//#if MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
        this.hoursField.setCursorToEnd(true);
//#elseif MC == 11701 || MC == 11904 || MC == 12001
//$$        this.hoursField.setCursorToEnd();
//#endif
        this.addSelectableChild(this.hoursField);

        int buttonY = this.height - 38;
        ButtonGeneric saveBtn = new ButtonGeneric(this.width / 2 - 85, buttonY, 80, 20,
                I18n.tr("litematlist.button.save"));
        saveBtn.setRenderDefaultBackground(true);
        this.addButton(saveBtn, (IButtonActionListener) (b, mb) -> applySetting());

        ButtonGeneric backBtn = new ButtonGeneric(this.width / 2 + 5, buttonY, 80, 20,
                I18n.tr("litematlist.button.back"));
        backBtn.setRenderDefaultBackground(true);
        this.addButton(backBtn, (IButtonActionListener) (b, mb) ->
                MinecraftClient.getInstance().setScreen(parent));
    }

    private static String formatHours(double hours) {
        if (hours == Math.floor(hours)) return String.valueOf((long) hours);
        return String.valueOf(hours);
    }

    private void applySetting() {
        String raw = this.hoursField.getText().trim();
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
        this.hoursField.setText(formatHours(clamped));
        this.status = I18n.tr("litematlist.message.cache_lifetime_saved", formatHours(clamped));
        this.statusError = false;
        this.statusTime = System.currentTimeMillis();
    }

    @Override
//#if MC == 12110 || MC == 12111
    public boolean keyPressed(KeyInput keyInput) {
//#elseif MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108
//$$    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
//#endif
//#if MC == 12110 || MC == 12111
        if (keyInput.key() == 256) { // ESC：返回上一级菜单
//#elseif MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108
//$$        if (keyCode == 256) { // ESC：返回上一级菜单
//#endif
            MinecraftClient.getInstance().setScreen(parent);
            return true;
        }
//#if MC == 12110 || MC == 12111
        return super.keyPressed(keyInput);
//#elseif MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108
//$$        return super.keyPressed(keyCode, scanCode, modifiers);
//#endif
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

        // 输入框只注册为 selectable，需要手动渲染才会显示
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
        this.hoursField.render(drawContext, mouseX, mouseY, partialTicks);
//#elseif MC == 11701 || MC == 11904
//$$        this.hoursField.render(matrices, mouseX, mouseY, partialTicks);
//#endif

        // 标题画在 super.render 之后，避免被背景层压暗（保证纯白）
        String label = I18n.tr("litematlist.label.cache_lifetime_hours");
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
        drawContext.drawCenteredTextWithShadow(this.textRenderer, label,
                this.width / 2, this.fieldY - 16, 0xFFFFFFFF);
//#elseif MC == 11701 || MC == 11904
//$$        this.textRenderer.drawWithShadow(matrices, label,
//$$                this.width / 2 - this.textRenderer.getWidth(label) / 2, this.fieldY - 16, 0xFFFFFFFF);
//#endif

        // 输入框悬停提示：取值范围
        if (mouseX >= this.fieldX && mouseX <= this.fieldX + this.fieldW
                && mouseY >= this.fieldY && mouseY <= this.fieldY + this.fieldH) {
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
            drawContext.drawTooltip(this.textRenderer,
                    Text.literal(I18n.tr("litematlist.tooltip.cache_lifetime_range")), mouseX, mouseY);
//#elseif MC == 11701
//$$            this.renderTooltip(matrices, new LiteralText(I18n.tr("litematlist.tooltip.cache_lifetime_range")), mouseX, mouseY);
//#elseif MC == 11904
//$$            this.renderTooltip(matrices, Text.literal(I18n.tr("litematlist.tooltip.cache_lifetime_range")), mouseX, mouseY);
//#endif
        }

        if (!this.status.isEmpty() && System.currentTimeMillis() - this.statusTime < 3000L) {
            int color = this.statusError ? 0xFFFF5555 : 0xFF55FF55;
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
            drawContext.drawCenteredTextWithShadow(this.textRenderer, this.status,
                    this.width / 2, this.fieldY + this.fieldH + 10, color);
//#elseif MC == 11701 || MC == 11904
//$$            this.textRenderer.drawWithShadow(matrices, this.status,
//$$                    this.width / 2 - this.textRenderer.getWidth(this.status) / 2,
//$$                    this.fieldY + this.fieldH + 10, color);
//#endif
        }
    }
}
