package com.litematlist.gui.stocking;

import com.litematlist.gui.MaterialListScreen;
import com.litematlist.stocking.StockingManager;
import com.litematlist.stocking.StockingRegion;
import com.litematlist.util.I18n;
//#if MC < 12001
//$$ import com.mojang.blaze3d.vertex.PoseStack;
//#endif

import fi.dy.masa.malilib.gui.GuiBase;
import fi.dy.masa.malilib.gui.Message;
import fi.dy.masa.malilib.gui.button.ButtonGeneric;
import fi.dy.masa.malilib.gui.button.IButtonActionListener;
//#if MC >= 260102
//$$ import fi.dy.masa.malilib.render.GuiContext;
//#endif
import fi.dy.masa.malilib.util.InfoUtils;

import net.minecraft.client.Minecraft;
//#if MC >= 12001 && MC < 260102
import net.minecraft.client.gui.GuiGraphics;
//#elseif MC < 12001
//$$ import net.minecraft.client.gui.GuiComponent;
//#else
//$$ import net.minecraft.client.gui.GuiGraphicsExtractor;
//#endif
//#if MC >= 12110
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
//#endif

import java.util.ArrayList;
import java.util.List;

//#if MC < 260102
/**
 * 选择备货区域要添加到的材料列表或项目文件夹。
 * 交互与主界面的「添加至项目...」一致：选中后点确定。
 */
//#else
//$$ /**
 //$$ * 选择备货区域要添加到的材料列表或项目文件夹。
 //$$ */
//#endif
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
            if (!entry.isInProject() && (entry.isProject() || entry.filePath() != null)) {
                this.targets.add(entry);
            }
        }

        int buttonY = this.height - 38;
        ButtonGeneric confirmBtn =
                new ButtonGeneric(
                        this.width / 2 - 85, buttonY, 80, 20, I18n.tr("litematlist.button.ok"));
        confirmBtn.setRenderDefaultBackground(true);
        this.addButton(
                confirmBtn,
                (IButtonActionListener)
                        (b, mb) -> {
                            if (selectedIdx >= 0 && selectedIdx < targets.size()) {
                                MaterialListScreen.LoadedEntry target = targets.get(selectedIdx);
                                StockingManager.bind(region, target);
                                InfoUtils.showGuiOrInGameMessage(
                                        Message.MessageType.SUCCESS,
                                        I18n.tr(
                                                "litematlist.message.stocking_bound",
                                                target.name()));
                                parent.initGui();
                            }
//#if MC < 260102
                            Minecraft.getInstance().setScreen(parent);
//#else
                            //$$ Minecraft.getInstance().setScreenAndShow(parent);
//#endif
                        });

        ButtonGeneric cancelBtn =
                new ButtonGeneric(
                        this.width / 2 + 5, buttonY, 80, 20, I18n.tr("litematlist.button.cancel"));
        cancelBtn.setRenderDefaultBackground(true);
        this.addButton(
                cancelBtn,
//#if MC < 260102
                (IButtonActionListener) (b, mb) -> Minecraft.getInstance().setScreen(parent));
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
//#elseif MC >= 260102
                //$$ (IButtonActionListener)
                        //$$ (b, mb) -> Minecraft.getInstance().setScreenAndShow(parent));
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
//#elseif MC == 260400
        //$$ this.extractBackground(gfx);
//#endif

        int listBottom = LIST_TOP + visibleRows * ROW_HEIGHT;
//#if MC >= 12001 && MC < 260102
        drawContext.fill(8, LIST_TOP - 2, this.width - 8, listBottom + 2, 0x40000000);
//#elseif MC < 12001
        //$$ GuiComponent.fill(matrices, 8, LIST_TOP - 2, this.width - 8, listBottom + 2, 0x40000000);
//#else
        //$$ ctx.fill(8, LIST_TOP - 2, this.width - 8, listBottom + 2, 0x40000000);
//#endif

        int maxIdx = Math.min(this.targets.size(), scrollOffset + visibleRows);
        for (int i = scrollOffset; i < maxIdx; i++) {
            int rowY = LIST_TOP + (i - scrollOffset) * ROW_HEIGHT;
            int color =
                    (i == selectedIdx)
                            ? 0xCC3B82F6
                            : (((i - scrollOffset) % 2 == 0) ? 0x20FFFFFF : 0x10FFFFFF);
//#if MC >= 12001 && MC < 260102
            drawContext.fill(10, rowY, this.width - 10, rowY + ROW_HEIGHT, color);
        }

        super.render(drawContext, mouseX, mouseY, partialTicks);

        drawContext.drawCenteredString(
//#elseif MC < 12001
            //$$ GuiComponent.fill(matrices, 10, rowY, this.width - 10, rowY + ROW_HEIGHT, color);
        //$$ }
//$$
        //$$ super.render(matrices, mouseX, mouseY, partialTicks);
//$$
        //$$ String hint = I18n.tr("litematlist.message.select_stocking_target_hint");
        //$$ this.font.drawShadow(
                //$$ matrices, hint, this.width / 2 - this.font.width(hint) / 2, 26, 0xFFFFFFFF);
//#else
            //$$ ctx.fill(10, rowY, this.width - 10, rowY + ROW_HEIGHT, color);
        //$$ }
//$$
//#endif
//#if MC >= 260102 && MC < 260400
        //$$ super.extractRenderState(gfx, mouseX, mouseY, partialTicks);
//#elseif MC == 260400
        //$$ super.extractRenderState(gfx);
//#endif
//#if MC >= 260102
//$$
        //$$ ctx.drawCenteredString(
//#endif
//#if MC >= 12001
                this.font,
                I18n.tr("litematlist.message.select_stocking_target_hint"),
                this.width / 2,
                26,
                0xFFFFFFFF);
//#endif

        for (int i = scrollOffset; i < maxIdx; i++) {
            int rowY = LIST_TOP + (i - scrollOffset) * ROW_HEIGHT;
            MaterialListScreen.LoadedEntry target = this.targets.get(i);
            String type =
                    target.isProject()
                            ? I18n.tr("litematlist.label.project")
                            : I18n.tr("litematlist.label.material_list");
            String label = target.name() + "  [" + type + "]";
            label = this.font.plainSubstrByWidth(label, this.width - 40);
//#if MC >= 12001 && MC < 260102
            drawContext.drawString(
//#elseif MC < 12001
            //$$ this.font.drawShadow(
                    //$$ matrices, label, 14, rowY + 7, target.isProject() ? 0xFFFFE27A : 0xFFFFFFFF);
//#else
            //$$ ctx.drawString(
//#endif
//#if MC >= 12001
                    this.font, label, 14, rowY + 7, target.isProject() ? 0xFFFFE27A : 0xFFFFFFFF);
//#endif
        }

        if (this.targets.isEmpty()) {
//#if MC < 260102
            String emptyText = I18n.tr("litematlist.message.stocking_no_targets");
//#endif
//#if MC < 12001
            //$$ this.font.drawShadow(
                    //$$ matrices,
                    //$$ emptyText,
                    //$$ this.width / 2 - this.font.width(emptyText) / 2,
//#elseif MC >= 260102
            //$$ ctx.drawCenteredString(
                    //$$ this.font,
                    //$$ I18n.tr("litematlist.message.stocking_no_targets"),
                    //$$ this.width / 2,
//#endif
//#if MC >= 12001 && MC < 260102
            drawContext.drawCenteredString(
                    this.font, emptyText, this.width / 2, LIST_TOP + 20, 0xFFAAAAAA);
//#else
                    //$$ LIST_TOP + 20,
                    //$$ 0xFFAAAAAA);
//#endif
//#if MC < 260102
        }
    }

    @Override
//#endif
//#if MC >= 12110 && MC < 260102
    public boolean onMouseClicked(MouseButtonEvent click, boolean doubled) {
        if (super.onMouseClicked(click, doubled)) return true;
        int mouseXPos = (int) click.x();
        int mouseYPos = (int) click.y();
        int buttonNr = click.button();
//#elseif MC < 12101
    //$$ public boolean mouseClicked(double mouseX, double mouseY, int mouseButton) {
        //$$ if (super.mouseClicked(mouseX, mouseY, mouseButton)) return true;
        //$$ int mouseXPos = (int) mouseX;
        //$$ int mouseYPos = (int) mouseY;
        //$$ int buttonNr = mouseButton;
//#elseif MC >= 12101 && MC < 12110
    //$$ public boolean onMouseClicked(int mouseX, int mouseY, int button) {
        //$$ if (super.onMouseClicked(mouseX, mouseY, button)) return true;
        //$$ int mouseXPos = mouseX;
        //$$ int mouseYPos = mouseY;
        //$$ int buttonNr = button;
//#endif
//#if MC < 260102
        if (buttonNr != 0) return false;
        if (mouseXPos < 10 || mouseXPos > this.width - 10) return false;
        if (mouseYPos < LIST_TOP || mouseYPos > LIST_TOP + visibleRows * ROW_HEIGHT) return false;
        int row = (mouseYPos - LIST_TOP) / ROW_HEIGHT + scrollOffset;
//#else
        //$$ }
    //$$ }
//$$
    //$$ @Override
    //$$ public boolean onMouseClicked(MouseButtonEvent event, boolean doubled) {
        //$$ if (super.onMouseClicked(event, doubled)) return true;
//#endif
//#if MC >= 260102 && MC < 260300
        //$$ if (event.button() != 0) return false;
//#elseif MC >= 260300
        //$$ if (event.button() != 1) return false; // 26.3 SDL：左键=1
//#endif
//#if MC >= 260102
        //$$ int mouseX = (int) event.x();
        //$$ int mouseY = (int) event.y();
        //$$ if (mouseX < 10 || mouseX > this.width - 10) return false;
        //$$ if (mouseY < LIST_TOP || mouseY > LIST_TOP + visibleRows * ROW_HEIGHT) return false;
        //$$ int row = (mouseY - LIST_TOP) / ROW_HEIGHT + scrollOffset;
//#endif
        if (row >= 0 && row < this.targets.size()) {
            selectedIdx = row;
            return true;
        }
        return false;
    }

    @Override
//#if MC >= 12101
    public boolean mouseScrolled(
            double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
//#else
    //$$ public boolean mouseScrolled(double mouseX, double mouseY, double verticalAmount) {
//#endif
        if (!this.targets.isEmpty()
                && mouseX >= 8
                && mouseX <= this.width - 8
                && mouseY >= LIST_TOP - 2
                && mouseY <= LIST_TOP + visibleRows * ROW_HEIGHT + 2) {
            scrollOffset = Math.max(0, scrollOffset - (int) verticalAmount);
            int maxOffset = Math.max(0, this.targets.size() - visibleRows);
            scrollOffset = Math.min(scrollOffset, maxOffset);
            initGui();
            return true;
        }
//#if MC >= 12101
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
//#else
        //$$ return super.mouseScrolled(mouseX, mouseY, verticalAmount);
//#endif
    }

    @Override
//#if MC >= 12110 && MC < 260102
    public boolean keyPressed(KeyEvent keyInput) {
        if (keyInput.key() == 256) {
//#elseif MC < 12110
    //$$ public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        //$$ if (keyCode == 256) {
//#endif
//#if MC < 260102
            Minecraft.getInstance().setScreen(parent);
//#else
    //$$ public boolean keyPressed(KeyEvent event) {
//#endif
//#if MC >= 260102 && MC < 260300
        //$$ if (event.key() == 256) {
//#elseif MC >= 260300
        //$$ if (event.key() == 41) { // ESC（26.3 SDL scancode）：返回上一级菜单
//#endif
//#if MC >= 260102
            //$$ Minecraft.getInstance().setScreenAndShow(parent);
//#endif
            return true;
        }
//#if MC >= 12110 && MC < 260102
        return super.keyPressed(keyInput);
//#elseif MC < 12110
        //$$ return super.keyPressed(keyCode, scanCode, modifiers);
//#else
        //$$ return super.keyPressed(event);
//#endif
    }
}
