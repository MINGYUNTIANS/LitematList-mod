package com.litematlist.gui;

import com.litematlist.I18n;
import com.litematlist.stocking.StockingManager;
import com.litematlist.stocking.StockingRegion;
import fi.dy.masa.malilib.gui.GuiBase;
import fi.dy.masa.malilib.gui.Message;
import fi.dy.masa.malilib.gui.button.ButtonGeneric;
import fi.dy.masa.malilib.gui.button.IButtonActionListener;
import fi.dy.masa.malilib.util.InfoUtils;
import net.minecraft.client.MinecraftClient;
//#if MC == 12110 || MC == 12111
import net.minecraft.client.gui.Click;
//#endif
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
import net.minecraft.client.gui.DrawContext;
//#endif
//#if MC == 12110 || MC == 12111
import net.minecraft.client.input.KeyInput;
//#endif
//#if MC == 11701 || MC == 11904
//$$import net.minecraft.client.gui.DrawableHelper;
//#endif
//#if MC == 11701 || MC == 11904
//$$import net.minecraft.client.util.math.MatrixStack;
//#endif

import java.util.ArrayList;
import java.util.List;

/**
 * 选择备货区域要添加到的材料列表或项目文件夹。
 * 交互与主界面的「添加至项目...」一致：选中后点确定。
 */
public class StockingTargetSelectScreen extends GuiBase {

    private static final int ROW_HEIGHT = 22;
    private static final int LIST_TOP = 50;

    private final StockingAreaScreen parent;
    private final StockingRegion region;
    private final List<MaterialListScreen.LoadedEntry> targets = new ArrayList<>();
    private int selectedIdx = -1;
    private int scrollOffset = 0;
    private int visibleRows;

    public StockingTargetSelectScreen(StockingAreaScreen parent, StockingRegion region) {
        super();
        this.parent = parent;
        this.region = region;
        this.title = I18n.tr("litematlist.title.select_stocking_target");
    }

    @Override
    public void initGui() {
        super.initGui();
        this.visibleRows = Math.max(1, (this.height - 110) / ROW_HEIGHT);

        this.targets.clear();
        for (MaterialListScreen.LoadedEntry entry : MaterialListScreen.getLoadedEntries()) {
            if (entry.projectId == null && (entry.isProject() || entry.filePath() != null)) {
                this.targets.add(entry);
            }
        }

        int buttonY = this.height - 38;
        ButtonGeneric confirmBtn = new ButtonGeneric(this.width / 2 - 85, buttonY, 80, 20,
                I18n.tr("litematlist.button.ok"));
        confirmBtn.setRenderDefaultBackground(true);
        this.addButton(confirmBtn, (IButtonActionListener) (b, mb) -> {
            if (selectedIdx >= 0 && selectedIdx < targets.size()) {
                MaterialListScreen.LoadedEntry target = targets.get(selectedIdx);
                StockingManager.bind(region, target);
                InfoUtils.showGuiOrInGameMessage(Message.MessageType.SUCCESS,
                        I18n.tr("litematlist.message.stocking_bound", target.name()));
                parent.initGui();
            }
            MinecraftClient.getInstance().setScreen(parent);
        });

        ButtonGeneric cancelBtn = new ButtonGeneric(this.width / 2 + 5, buttonY, 80, 20,
                I18n.tr("litematlist.button.cancel"));
        cancelBtn.setRenderDefaultBackground(true);
        this.addButton(cancelBtn, (IButtonActionListener) (b, mb) ->
                MinecraftClient.getInstance().setScreen(parent));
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

        int listBottom = LIST_TOP + visibleRows * ROW_HEIGHT;
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
        drawContext.fill(8, LIST_TOP - 2, this.width - 8, listBottom + 2, 0x40000000);
//#elseif MC == 11701 || MC == 11904
//$$        DrawableHelper.fill(matrices, 8, LIST_TOP - 2, this.width - 8, listBottom + 2, 0x40000000);
//#endif

        int maxIdx = Math.min(this.targets.size(), scrollOffset + visibleRows);
        for (int i = scrollOffset; i < maxIdx; i++) {
            int rowY = LIST_TOP + (i - scrollOffset) * ROW_HEIGHT;
            int color = (i == selectedIdx) ? 0xCC3B82F6
                    : (((i - scrollOffset) % 2 == 0) ? 0x20FFFFFF : 0x10FFFFFF);
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
            drawContext.fill(10, rowY, this.width - 10, rowY + ROW_HEIGHT, color);
//#elseif MC == 11701 || MC == 11904
//$$            DrawableHelper.fill(matrices, 10, rowY, this.width - 10, rowY + ROW_HEIGHT, color);
//#endif
        }

//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
        super.render(drawContext, mouseX, mouseY, partialTicks);

        drawContext.drawCenteredTextWithShadow(this.textRenderer,
                I18n.tr("litematlist.message.select_stocking_target_hint"),
                this.width / 2, 26, 0xFFFFFFFF);
//#elseif MC == 11701 || MC == 11904
//$$        super.render(matrices, mouseX, mouseY, partialTicks);

//$$        String hint = I18n.tr("litematlist.message.select_stocking_target_hint");
//$$        this.textRenderer.drawWithShadow(matrices, hint,
//$$                this.width / 2 - this.textRenderer.getWidth(hint) / 2, 26, 0xFFFFFFFF);
//#endif

        for (int i = scrollOffset; i < maxIdx; i++) {
            int rowY = LIST_TOP + (i - scrollOffset) * ROW_HEIGHT;
            MaterialListScreen.LoadedEntry target = this.targets.get(i);
            String type = target.isProject() ? I18n.tr("litematlist.label.project")
                    : I18n.tr("litematlist.label.material_list");
            String label = target.name() + "  [" + type + "]";
            label = this.textRenderer.trimToWidth(label, this.width - 40);
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
            drawContext.drawTextWithShadow(this.textRenderer, label, 14, rowY + 7,
                    target.isProject() ? 0xFFFFE27A : 0xFFFFFFFF);
//#elseif MC == 11701 || MC == 11904
//$$            this.textRenderer.drawWithShadow(matrices, label, 14, rowY + 7,
//$$                    target.isProject() ? 0xFFFFE27A : 0xFFFFFFFF);
//#endif
        }

        if (this.targets.isEmpty()) {
            String emptyText = I18n.tr("litematlist.message.stocking_no_targets");
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
            drawContext.drawCenteredTextWithShadow(this.textRenderer,
                    emptyText, this.width / 2, LIST_TOP + 20, 0xFFAAAAAA);
//#elseif MC == 11701 || MC == 11904
//$$            this.textRenderer.drawWithShadow(matrices, emptyText,
//$$                    this.width / 2 - this.textRenderer.getWidth(emptyText) / 2,
//$$                    LIST_TOP + 20, 0xFFAAAAAA);
//#endif
        }
    }

    @Override
//#if MC == 12110 || MC == 12111
    public boolean onMouseClicked(Click click, boolean doubled) {
        if (super.onMouseClicked(click, doubled)) return true;
        int mouseXPos = (int) click.x();
        int mouseYPos = (int) click.y();
        int buttonNr = click.button();
//#elseif MC == 12101 || MC == 12104 || MC == 12108
//$$    public boolean onMouseClicked(int mouseX, int mouseY, int button) {
//$$        if (super.onMouseClicked(mouseX, mouseY, button)) return true;
//$$        int mouseXPos = mouseX;
//$$        int mouseYPos = mouseY;
//$$        int buttonNr = button;
//#elseif MC == 11701 || MC == 11904 || MC == 12001
//$$    public boolean mouseClicked(double mouseX, double mouseY, int mouseButton) {
//$$        if (super.mouseClicked(mouseX, mouseY, mouseButton)) return true;
//$$        int mouseXPos = (int) mouseX;
//$$        int mouseYPos = (int) mouseY;
//$$        int buttonNr = mouseButton;
//#endif
        if (buttonNr != 0) return false;
        if (mouseXPos < 10 || mouseXPos > this.width - 10) return false;
        if (mouseYPos < LIST_TOP || mouseYPos > LIST_TOP + visibleRows * ROW_HEIGHT) return false;
        int row = (mouseYPos - LIST_TOP) / ROW_HEIGHT + scrollOffset;
        if (row >= 0 && row < this.targets.size()) {
            selectedIdx = row;
            return true;
        }
        return false;
    }

    @Override
//#if MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
//#elseif MC == 11701 || MC == 11904 || MC == 12001
//$$    public boolean mouseScrolled(double mouseX, double mouseY, double verticalAmount) {
//#endif
        if (!this.targets.isEmpty() && mouseX >= 8 && mouseX <= this.width - 8
                && mouseY >= LIST_TOP - 2 && mouseY <= LIST_TOP + visibleRows * ROW_HEIGHT + 2) {
            scrollOffset = Math.max(0, scrollOffset - (int) verticalAmount);
            int maxOffset = Math.max(0, this.targets.size() - visibleRows);
            scrollOffset = Math.min(scrollOffset, maxOffset);
            initGui();
            return true;
        }
//#if MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
//#elseif MC == 11701 || MC == 11904 || MC == 12001
//$$        return super.mouseScrolled(mouseX, mouseY, verticalAmount);
//#endif
    }

    @Override
//#if MC == 12110 || MC == 12111
    public boolean keyPressed(KeyInput keyInput) {
        if (keyInput.key() == 256) {
            MinecraftClient.getInstance().setScreen(parent);
            return true;
        }
        return super.keyPressed(keyInput);
//#elseif MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108
//$$    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
//$$        if (keyCode == 256) {
//$$            MinecraftClient.getInstance().setScreen(parent);
//$$            return true;
//$$        }
//$$        return super.keyPressed(keyCode, scanCode, modifiers);
//#endif
    }
}
