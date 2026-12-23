//#if MC == 260102
package com.litematlist.gui;

import com.litematlist.I18n;
import com.litematlist.stocking.StockingManager;
import com.litematlist.stocking.StockingRegion;
import fi.dy.masa.malilib.gui.GuiBase;
import fi.dy.masa.malilib.gui.Message;
import fi.dy.masa.malilib.gui.button.ButtonGeneric;
import fi.dy.masa.malilib.gui.button.IButtonActionListener;
import fi.dy.masa.malilib.render.GuiContext;
import fi.dy.masa.malilib.util.InfoUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * 选择备货区域要添加到的材料列表或项目文件夹。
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
            Minecraft.getInstance().setScreenAndShow(parent);
        });

        ButtonGeneric cancelBtn = new ButtonGeneric(this.width / 2 + 5, buttonY, 80, 20,
                I18n.tr("litematlist.button.cancel"));
        cancelBtn.setRenderDefaultBackground(true);
        this.addButton(cancelBtn, (IButtonActionListener) (b, mb) ->
                Minecraft.getInstance().setScreenAndShow(parent));
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor gfx, int mouseX, int mouseY, float partialTicks) {
        GuiContext ctx = GuiContext.fromGuiGraphics(gfx);
        this.extractBackground(gfx, mouseX, mouseY, partialTicks);

        int listBottom = LIST_TOP + visibleRows * ROW_HEIGHT;
        ctx.fill(8, LIST_TOP - 2, this.width - 8, listBottom + 2, 0x40000000);

        int maxIdx = Math.min(this.targets.size(), scrollOffset + visibleRows);
        for (int i = scrollOffset; i < maxIdx; i++) {
            int rowY = LIST_TOP + (i - scrollOffset) * ROW_HEIGHT;
            int color = (i == selectedIdx) ? 0xCC3B82F6
                    : (((i - scrollOffset) % 2 == 0) ? 0x20FFFFFF : 0x10FFFFFF);
            ctx.fill(10, rowY, this.width - 10, rowY + ROW_HEIGHT, color);
        }

        super.extractRenderState(gfx, mouseX, mouseY, partialTicks);

        ctx.drawCenteredString(this.font,
                I18n.tr("litematlist.message.select_stocking_target_hint"),
                this.width / 2, 26, 0xFFFFFFFF);

        for (int i = scrollOffset; i < maxIdx; i++) {
            int rowY = LIST_TOP + (i - scrollOffset) * ROW_HEIGHT;
            MaterialListScreen.LoadedEntry target = this.targets.get(i);
            String type = target.isProject() ? I18n.tr("litematlist.label.project")
                    : I18n.tr("litematlist.label.material_list");
            String label = target.name() + "  [" + type + "]";
            label = this.font.plainSubstrByWidth(label, this.width - 40);
            ctx.drawString(this.font, label, 14, rowY + 7,
                    target.isProject() ? 0xFFFFE27A : 0xFFFFFFFF);
        }

        if (this.targets.isEmpty()) {
            ctx.drawCenteredString(this.font,
                    I18n.tr("litematlist.message.stocking_no_targets"),
                    this.width / 2, LIST_TOP + 20, 0xFFAAAAAA);
        }
    }

    @Override
    public boolean onMouseClicked(MouseButtonEvent event, boolean doubled) {
        if (super.onMouseClicked(event, doubled)) return true;
        if (event.button() != 0) return false;
        int mouseX = (int) event.x();
        int mouseY = (int) event.y();
        if (mouseX < 10 || mouseX > this.width - 10) return false;
        if (mouseY < LIST_TOP || mouseY > LIST_TOP + visibleRows * ROW_HEIGHT) return false;
        int row = (mouseY - LIST_TOP) / ROW_HEIGHT + scrollOffset;
        if (row >= 0 && row < this.targets.size()) {
            selectedIdx = row;
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (!this.targets.isEmpty() && mouseX >= 8 && mouseX <= this.width - 8
                && mouseY >= LIST_TOP - 2 && mouseY <= LIST_TOP + visibleRows * ROW_HEIGHT + 2) {
            scrollOffset = Math.max(0, scrollOffset - (int) verticalAmount);
            int maxOffset = Math.max(0, this.targets.size() - visibleRows);
            scrollOffset = Math.min(scrollOffset, maxOffset);
            initGui();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == 256) {
            Minecraft.getInstance().setScreenAndShow(parent);
            return true;
        }
        return super.keyPressed(event);
    }
}
//#elseif MC == 260200
package com.litematlist.gui;

import com.litematlist.I18n;
import com.litematlist.stocking.StockingManager;
import com.litematlist.stocking.StockingRegion;
import fi.dy.masa.malilib.gui.GuiBase;
import fi.dy.masa.malilib.gui.Message;
import fi.dy.masa.malilib.gui.button.ButtonGeneric;
import fi.dy.masa.malilib.gui.button.IButtonActionListener;
import fi.dy.masa.malilib.render.GuiContext;
import fi.dy.masa.malilib.util.InfoUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * 选择备货区域要添加到的材料列表或项目文件夹。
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
            Minecraft.getInstance().setScreenAndShow(parent);
        });

        ButtonGeneric cancelBtn = new ButtonGeneric(this.width / 2 + 5, buttonY, 80, 20,
                I18n.tr("litematlist.button.cancel"));
        cancelBtn.setRenderDefaultBackground(true);
        this.addButton(cancelBtn, (IButtonActionListener) (b, mb) ->
                Minecraft.getInstance().setScreenAndShow(parent));
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor gfx, int mouseX, int mouseY, float partialTicks) {
        GuiContext ctx = GuiContext.fromGuiGraphics(gfx);
        this.extractBackground(gfx, mouseX, mouseY, partialTicks);

        int listBottom = LIST_TOP + visibleRows * ROW_HEIGHT;
        ctx.fill(8, LIST_TOP - 2, this.width - 8, listBottom + 2, 0x40000000);

        int maxIdx = Math.min(this.targets.size(), scrollOffset + visibleRows);
        for (int i = scrollOffset; i < maxIdx; i++) {
            int rowY = LIST_TOP + (i - scrollOffset) * ROW_HEIGHT;
            int color = (i == selectedIdx) ? 0xCC3B82F6
                    : (((i - scrollOffset) % 2 == 0) ? 0x20FFFFFF : 0x10FFFFFF);
            ctx.fill(10, rowY, this.width - 10, rowY + ROW_HEIGHT, color);
        }

        super.extractRenderState(gfx, mouseX, mouseY, partialTicks);

        ctx.drawCenteredString(this.font,
                I18n.tr("litematlist.message.select_stocking_target_hint"),
                this.width / 2, 26, 0xFFFFFFFF);

        for (int i = scrollOffset; i < maxIdx; i++) {
            int rowY = LIST_TOP + (i - scrollOffset) * ROW_HEIGHT;
            MaterialListScreen.LoadedEntry target = this.targets.get(i);
            String type = target.isProject() ? I18n.tr("litematlist.label.project")
                    : I18n.tr("litematlist.label.material_list");
            String label = target.name() + "  [" + type + "]";
            label = this.font.plainSubstrByWidth(label, this.width - 40);
            ctx.drawString(this.font, label, 14, rowY + 7,
                    target.isProject() ? 0xFFFFE27A : 0xFFFFFFFF);
        }

        if (this.targets.isEmpty()) {
            ctx.drawCenteredString(this.font,
                    I18n.tr("litematlist.message.stocking_no_targets"),
                    this.width / 2, LIST_TOP + 20, 0xFFAAAAAA);
        }
    }

    @Override
    public boolean onMouseClicked(MouseButtonEvent event, boolean doubled) {
        if (super.onMouseClicked(event, doubled)) return true;
        if (event.button() != 0) return false;
        int mouseX = (int) event.x();
        int mouseY = (int) event.y();
        if (mouseX < 10 || mouseX > this.width - 10) return false;
        if (mouseY < LIST_TOP || mouseY > LIST_TOP + visibleRows * ROW_HEIGHT) return false;
        int row = (mouseY - LIST_TOP) / ROW_HEIGHT + scrollOffset;
        if (row >= 0 && row < this.targets.size()) {
            selectedIdx = row;
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (!this.targets.isEmpty() && mouseX >= 8 && mouseX <= this.width - 8
                && mouseY >= LIST_TOP - 2 && mouseY <= LIST_TOP + visibleRows * ROW_HEIGHT + 2) {
            scrollOffset = Math.max(0, scrollOffset - (int) verticalAmount);
            int maxOffset = Math.max(0, this.targets.size() - visibleRows);
            scrollOffset = Math.min(scrollOffset, maxOffset);
            initGui();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == 256) {
            Minecraft.getInstance().setScreenAndShow(parent);
            return true;
        }
        return super.keyPressed(event);
    }
}
//#else
package com.litematlist.gui;

import com.litematlist.I18n;
import com.litematlist.stocking.StockingManager;
import com.litematlist.stocking.StockingRegion;
import fi.dy.masa.malilib.gui.GuiBase;
import fi.dy.masa.malilib.gui.Message;
import fi.dy.masa.malilib.gui.button.ButtonGeneric;
import fi.dy.masa.malilib.gui.button.IButtonActionListener;
import fi.dy.masa.malilib.render.GuiContext;
import fi.dy.masa.malilib.util.InfoUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * 选择备货区域要添加到的材料列表或项目文件夹。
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
            Minecraft.getInstance().setScreenAndShow(parent);
        });

        ButtonGeneric cancelBtn = new ButtonGeneric(this.width / 2 + 5, buttonY, 80, 20,
                I18n.tr("litematlist.button.cancel"));
        cancelBtn.setRenderDefaultBackground(true);
        this.addButton(cancelBtn, (IButtonActionListener) (b, mb) ->
                Minecraft.getInstance().setScreenAndShow(parent));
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

        int listBottom = LIST_TOP + visibleRows * ROW_HEIGHT;
        ctx.fill(8, LIST_TOP - 2, this.width - 8, listBottom + 2, 0x40000000);

        int maxIdx = Math.min(this.targets.size(), scrollOffset + visibleRows);
        for (int i = scrollOffset; i < maxIdx; i++) {
            int rowY = LIST_TOP + (i - scrollOffset) * ROW_HEIGHT;
            int color = (i == selectedIdx) ? 0xCC3B82F6
                    : (((i - scrollOffset) % 2 == 0) ? 0x20FFFFFF : 0x10FFFFFF);
            ctx.fill(10, rowY, this.width - 10, rowY + ROW_HEIGHT, color);
        }

//#if MC == 260400
        super.extractRenderState(gfx);
//#else
        super.extractRenderState(gfx, mouseX, mouseY, partialTicks);
//#endif

        ctx.drawCenteredString(this.font,
                I18n.tr("litematlist.message.select_stocking_target_hint"),
                this.width / 2, 26, 0xFFFFFFFF);

        for (int i = scrollOffset; i < maxIdx; i++) {
            int rowY = LIST_TOP + (i - scrollOffset) * ROW_HEIGHT;
            MaterialListScreen.LoadedEntry target = this.targets.get(i);
            String type = target.isProject() ? I18n.tr("litematlist.label.project")
                    : I18n.tr("litematlist.label.material_list");
            String label = target.name() + "  [" + type + "]";
            label = this.font.plainSubstrByWidth(label, this.width - 40);
            ctx.drawString(this.font, label, 14, rowY + 7,
                    target.isProject() ? 0xFFFFE27A : 0xFFFFFFFF);
        }

        if (this.targets.isEmpty()) {
            ctx.drawCenteredString(this.font,
                    I18n.tr("litematlist.message.stocking_no_targets"),
                    this.width / 2, LIST_TOP + 20, 0xFFAAAAAA);
        }
    }

    @Override
    public boolean onMouseClicked(MouseButtonEvent event, boolean doubled) {
        if (super.onMouseClicked(event, doubled)) return true;
        if (event.button() != 1) return false; // 26.3 SDL：左键=1
        int mouseX = (int) event.x();
        int mouseY = (int) event.y();
        if (mouseX < 10 || mouseX > this.width - 10) return false;
        if (mouseY < LIST_TOP || mouseY > LIST_TOP + visibleRows * ROW_HEIGHT) return false;
        int row = (mouseY - LIST_TOP) / ROW_HEIGHT + scrollOffset;
        if (row >= 0 && row < this.targets.size()) {
            selectedIdx = row;
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (!this.targets.isEmpty() && mouseX >= 8 && mouseX <= this.width - 8
                && mouseY >= LIST_TOP - 2 && mouseY <= LIST_TOP + visibleRows * ROW_HEIGHT + 2) {
            scrollOffset = Math.max(0, scrollOffset - (int) verticalAmount);
            int maxOffset = Math.max(0, this.targets.size() - visibleRows);
            scrollOffset = Math.min(scrollOffset, maxOffset);
            initGui();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == 41) { // ESC（26.3 SDL scancode）：返回上一级菜单
            Minecraft.getInstance().setScreenAndShow(parent);
            return true;
        }
        return super.keyPressed(event);
    }
}
//#endif
