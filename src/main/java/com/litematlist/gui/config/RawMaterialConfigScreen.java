package com.litematlist.gui.config;

import com.litematlist.config.Configs;
import com.litematlist.config.RawMaterialConfig;
import com.litematlist.gui.MultiBlockPickerScreen;
//#if MC >= 12101 && MC < 12108
//$$ import com.litematlist.recipe.RecipeBookUtils;
//#endif
import com.litematlist.util.I18n;
//#if MC < 12001
//$$ import com.mojang.blaze3d.vertex.PoseStack;
//#endif

import fi.dy.masa.malilib.gui.GuiBase;
import fi.dy.masa.malilib.gui.button.ButtonGeneric;
import fi.dy.masa.malilib.gui.button.IButtonActionListener;
//#if MC >= 12111
//$$ import fi.dy.masa.malilib.render.GuiContext;
//#endif
//#if MC >= 12108
import fi.dy.masa.malilib.util.game.RecipeBookUtils;
//#endif

import net.minecraft.client.Minecraft;
//#if MC < 12001
//$$ import net.minecraft.client.gui.GuiComponent;
//#endif
//#if MC >= 12001 && MC < 260102
import net.minecraft.client.gui.GuiGraphics;
//#elseif MC == 11701
//$$ import net.minecraft.core.Registry;
//#endif
//#if MC >= 12110 && MC < 260102
import net.minecraft.client.input.KeyEvent;
//#elseif MC >= 260102
//$$ import net.minecraft.client.gui.GuiGraphicsExtractor;
//#endif
//#if MC >= 12110
import net.minecraft.client.input.MouseButtonEvent;
//#endif
//#if MC >= 11904
import net.minecraft.core.registries.BuiltInRegistries;
//#endif
//#if MC < 260200
import net.minecraft.network.chat.Component;
//#endif
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 原材料配置界面：白名单管理（物品图标网格 + 删除确认）、配方优先级排序（滑块 + 锁定 + 启用/禁用复选框）。
 */
public class RawMaterialConfigScreen extends GuiBase {

    private final GuiBase parent;
    private static final int ICON_SIZE = 18;
    private static final int ICON_GAP = 2;
    private static final int GRID_COLS = 10;
    private static final int GRID_LEFT = 20;
    private static final int LIST_TOP = 80;
    private static final int ROW_HEIGHT = 22;

    private int scrollOffset = 0;
    private int visibleRows;

    private final List<Item> whitelistItems;
    private final Set<Item> whitelistSet;

    // 配方类型排序列表（直接引用 RawMaterialConfig.recipeTypeOrder）
    private final List<RawMaterialConfig.RecipeTypeConfig> recipeOrder;
    private boolean priorityLocked = false;

    private static final int SLIDER_LEFT = 0;
    private static final int SLIDER_TOP = 80;
    private static final int SLIDER_HEIGHT = 30;
    private static final int SLIDER_GAP = 6;
    private static final int CHECKBOX_SIZE = 12;

    private Item pendingDeleteItem = null;

    private boolean showResetConfirm = false;

    public RawMaterialConfigScreen(GuiBase parent) {
        super();
        this.parent = parent;
        this.title = I18n.tr("litematlist.title.raw_material_config");
        this.whitelistSet = new LinkedHashSet<>(RawMaterialConfig.currentWhitelist);
        this.whitelistItems = new ArrayList<>(this.whitelistSet);
        sortWhitelistByRegistry();
        this.recipeOrder = RawMaterialConfig.recipeTypeOrder;
    }

    private void sortWhitelistByRegistry() {
//#if MC >= 11904
        whitelistItems.sort(Comparator.comparingInt(item -> BuiltInRegistries.ITEM.getId(item)));
//#else
        //$$ whitelistItems.sort(Comparator.comparingInt(item -> Registry.ITEM.getId(item)));
//#endif
    }

    @Override
    public void initGui() {
        super.initGui();
        this.visibleRows = (this.height - 150) / ROW_HEIGHT;

        int buttonY = this.height - 38;

        ButtonGeneric backBtn =
                new ButtonGeneric(
                        this.width / 2 - 60, buttonY, 120, 20, I18n.tr("litematlist.button.back"));
        backBtn.setRenderDefaultBackground(true);
        this.addButton(
                backBtn,
                (IButtonActionListener)
                        (b, mb) -> {
                            saveConfig();
//#if MC < 260200
                            Minecraft.getInstance().setScreen(parent);
//#else
                            //$$ Minecraft.getInstance().setScreenAndShow(parent);
//#endif
                        });

        ButtonGeneric resetBtn =
                new ButtonGeneric(20, buttonY, 60, 20, I18n.tr("litematlist.button.reset"));
        resetBtn.setRenderDefaultBackground(true);
        this.addButton(
                resetBtn,
                (IButtonActionListener)
                        (b, mb) -> {
                            showResetConfirm = true;
                        });

        String addLabel = I18n.tr("litematlist.button.add_whitelist_item");
        int addW = this.font.width(addLabel) + 16;
        ButtonGeneric addBtn = new ButtonGeneric(20, 38, addW, 20, addLabel);
        addBtn.setRenderDefaultBackground(true);
        this.addButton(
                addBtn,
                (IButtonActionListener)
                        (b, mb) -> {
                            Minecraft.getInstance()
//#if MC < 260200
                                    .setScreen(
//#else
                                    //$$ .setScreenAndShow(
//#endif
                                            new MultiBlockPickerScreen(
                                                    this,
                                                    (selected) -> {
                                                        for (Item item : selected) {
                                                            whitelistSet.add(item);
                                                        }
                                                        whitelistItems.clear();
                                                        whitelistItems.addAll(whitelistSet);
                                                        sortWhitelistByRegistry();
                                                        saveConfig();
                                                        initGui();
                                                    }));
                        });

        String lockLabel =
                priorityLocked
                        ? I18n.tr("litematlist.button.unlocked")
                        : I18n.tr("litematlist.button.locked");
        int lockW = this.font.width(lockLabel) + 16;
        int lockX = this.width - lockW - 10;
        ButtonGeneric lockBtn = new ButtonGeneric(lockX, 25, lockW, 20, lockLabel);
        lockBtn.setRenderDefaultBackground(true);
        this.addButton(
                lockBtn,
                (IButtonActionListener)
                        (b, mb) -> {
                            priorityLocked = !priorityLocked;
                            initGui();
                        });

        recipeOrder.sort(
                (a, b) -> {
                    if (a.enabled == b.enabled) return 0;
                    return a.enabled ? -1 : 1;
                });

        // 配方优先级上/下按钮（解锁时显示，仅对启用项）
        if (!priorityLocked) {
            int sliderAreaLeft = this.width - 180;
            int sliderAreaWidth = 160;
            int sliderItemHeight = SLIDER_HEIGHT;
            for (int i = 0; i < recipeOrder.size(); i++) {
                RawMaterialConfig.RecipeTypeConfig cfg = recipeOrder.get(i);
                if (!cfg.enabled) continue;
                int y = SLIDER_TOP + i * (sliderItemHeight + SLIDER_GAP);
                // 上移：仅当上一项也是启用的
                if (i > 0 && recipeOrder.get(i - 1).enabled) {
                    ButtonGeneric upBtn =
                            new ButtonGeneric(
                                    sliderAreaLeft + sliderAreaWidth - 45, y + 2, 18, 12, "▲");
                    upBtn.setRenderDefaultBackground(true);
                    final int idx = i;
                    this.addButton(
                            upBtn,
                            (IButtonActionListener)
                                    (b, mb) -> {
                                        Collections.swap(recipeOrder, idx, idx - 1);
                                        initGui();
                                    });
                }
                // 下移：仅当下一项也是启用的
                if (i < recipeOrder.size() - 1 && recipeOrder.get(i + 1).enabled) {
                    ButtonGeneric downBtn =
                            new ButtonGeneric(
                                    sliderAreaLeft + sliderAreaWidth - 24, y + 2, 18, 12, "▼");
                    downBtn.setRenderDefaultBackground(true);
                    final int idx = i;
                    this.addButton(
                            downBtn,
                            (IButtonActionListener)
                                    (b, mb) -> {
                                        Collections.swap(recipeOrder, idx, idx + 1);
                                        initGui();
                                    });
                }
            }
        }
    }

    private void saveConfig() {
        RawMaterialConfig.currentWhitelist = new HashSet<>(whitelistSet);
        // 立即写盘，避免重启客户端后白名单丢失
        Configs.saveToFile();
    }

//#if MC < 260102
    /** 配方类型对应的代表性工作方块物品（用于在名称左侧显示图标） */
    private static Item recipeTypeItem(String key) {
        return switch (key) {
            case "stonecutter" -> Items.STONECUTTER;
            case "crafting" -> Items.CRAFTING_TABLE;
            case "furnace" -> Items.FURNACE;
            case "smithing" -> Items.SMITHING_TABLE;
            default -> Items.AIR;
        };
    }

    // 阻止 MaLib 在 super.render() 中重复绘制全屏背景（背景已在本类 render 开头绘制，
//#else
    //$$ // 阻止 MaLib 在 super.extractRenderState() 中重复绘制全屏背景（背景已在本类开头绘制，
//#endif
    // 否则全屏深色背景会覆盖白名单物品图标）
    @Override
//#if MC < 12101
    //$$ protected void drawScreenBackground(int mouseX, int mouseY) {}
//$$
    //$$ @Override
//#endif
//#if MC >= 12101 && MC < 12111
    protected void drawScreenBackground(GuiGraphics drawContext, int mouseX, int mouseY) {}
//#elseif MC < 12001
    //$$ public void render(PoseStack matrices, int mouseX, int mouseY, float delta) {
//#elseif MC >= 12111 && MC < 260400
    //$$ protected void drawScreenBackground(GuiContext ctx, int mouseX, int mouseY) {}
//#endif
//#if MC >= 12101 && MC < 260400

    @Override
//#endif
//#if MC >= 12001 && MC < 260102
    public void render(GuiGraphics drawContext, int mouseX, int mouseY, float delta) {
//#elseif MC >= 260102 && MC < 260400
    //$$ public void extractRenderState(
//#endif
//#if MC == 260102
            //$$ GuiGraphicsExtractor drawContext, int mouseX, int mouseY, float partialTicks) {
//#elseif MC >= 260200 && MC < 260400
            //$$ GuiGraphicsExtractor drawContext, int mouseX, int mouseY, float delta) {
//#elseif MC == 260400
    //$$ protected void drawScreenBackground(GuiContext ctx) {
        //$$ int mouseX = ctx.mouseX();
        //$$ int mouseY = ctx.mouseY();
    //$$ }
//$$
    //$$ @Override
    //$$ public void extractRenderState(GuiGraphicsExtractor drawContext) {
        //$$ int mouseX = drawContext.mouseX();
        //$$ int mouseY = drawContext.mouseY();
        //$$ float delta = drawContext.partialTicks();
//#endif
//#if MC >= 260200
        //$$ GuiContext ctx = GuiContext.fromGuiGraphics(drawContext);
//#endif
        // 全屏深色背景（最先绘制，否则 MaLib 背景会覆盖白名单物品）
//#if MC >= 12001 && MC < 260200
        drawContext.fill(0, 0, this.width, this.height, 0xB0000000);
//#elseif MC < 12001
        //$$ GuiComponent.fill(matrices, 0, 0, this.width, this.height, 0xB0000000);
//#else
        //$$ ctx.fill(0, 0, this.width, this.height, 0xB0000000);
//#endif
        // 先绘制所有背景，再绘制按钮，最后绘制文字
        int sliderAreaLeft = this.width - 180;
        int sliderAreaWidth = 160;
        int sliderItemHeight = SLIDER_HEIGHT;

        // 注：排序标签移至 super.render() 之后渲染以确保最高图层

        for (int i = 0; i < recipeOrder.size(); i++) {
            int y = SLIDER_TOP + i * (sliderItemHeight + SLIDER_GAP);
            int bgColor = 0x40000000;
//#if MC >= 12001
            drawContext.fill(
//#else
            //$$ GuiComponent.fill(
                    //$$ matrices,
//#endif
                    sliderAreaLeft,
                    y,
                    sliderAreaLeft + sliderAreaWidth,
                    y + sliderItemHeight,
                    bgColor);
        }

        int startX = GRID_LEFT;
        int startY = LIST_TOP;
        int col = 0, row = 0;
        for (int i = scrollOffset; i < whitelistItems.size(); i++) {
            int x = startX + col * (ICON_SIZE + ICON_GAP);
            int y = startY + row * (ICON_SIZE + ICON_GAP + 2);
            if (y + ICON_SIZE > this.height - 50) break;
//#if MC >= 12001
            drawContext.fill(x, y, x + ICON_SIZE, y + ICON_SIZE, 0x40000000);
//#else
            //$$ GuiComponent.fill(matrices, x, y, x + ICON_SIZE, y + ICON_SIZE, 0x40000000);
//#endif
            col++;
            if (col >= GRID_COLS) {
                col = 0;
                row++;
            }
        }

//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111 || MC == 260200 || MC == 260300 || MC == 260400
        // 第2层：白名单网格物品（绘制于黑框之下，防止物品覆盖黑框）
//#else
        //$$ // GuiContext（当前层：背景/文字/物品/黑框均在此层按绘制顺序覆盖）
        //$$ GuiContext ctx = GuiContext.fromGuiGraphics(drawContext);
//#endif
//#if MC >= 260200
        //$$ col = 0;
        //$$ row = 0;
        //$$ for (int i = scrollOffset; i < whitelistItems.size(); i++) {
            //$$ Item item = whitelistItems.get(i);
            //$$ int x = startX + col * (ICON_SIZE + ICON_GAP);
            //$$ int y = startY + row * (ICON_SIZE + ICON_GAP + 2);
            //$$ if (y + ICON_SIZE > this.height - 50) break;
//$$
            //$$ ctx.renderItem(new ItemStack(item), x + 1, y + 1);
//$$
            //$$ drawContext.fill(x + ICON_SIZE - 7, y, x + ICON_SIZE, y + 7, 0x80FF0000);
            //$$ ctx.drawString(this.font, "×", x + ICON_SIZE - 6, y + 1, 0xFFFFFFFF);
//$$
            //$$ col++;
            //$$ if (col >= GRID_COLS) {
                //$$ col = 0;
                //$$ row++;
            //$$ }
        //$$ }
//$$
        //$$ // 第3层：确认对话框（黑框与文字，绘制于物品之上、按钮之下）
        //$$ if (pendingDeleteItem != null || showResetConfirm) {
            //$$ renderConfirmDialogBackground(drawContext);
        //$$ }
//$$
        //$$ if (pendingDeleteItem != null) {
            //$$ renderDeleteConfirmDialog(drawContext, mouseX, mouseY);
        //$$ }
//$$
        //$$ if (showResetConfirm) {
            //$$ renderResetConfirmDialog(drawContext, mouseX, mouseY);
        //$$ }
//$$
        //$$ // 第4层：按钮（最上层，防止黑框覆盖按钮）
//#endif
//#if MC >= 260200 && MC < 260400
        //$$ super.extractRenderState(drawContext, mouseX, mouseY, delta);
//#elseif MC == 260400
        //$$ super.extractRenderState(drawContext);
//#endif
//#if MC >= 260102
//$$
        //$$ // 第3层：文字和图标
//$$
        //$$ ctx.drawString(
                //$$ this.font,
                //$$ I18n.tr("litematlist.label.recipe_priority"),
                //$$ sliderAreaLeft,
                //$$ 20,
                //$$ 0xFFFFFFFF);
//$$
        //$$ ctx.drawString(
                //$$ this.font,
                //$$ I18n.tr("litematlist.label.recipe_priority_order"),
                //$$ sliderAreaLeft,
                //$$ SLIDER_TOP - 14,
//#endif
//#if MC == 260102
                //$$ 0xFFFFFFFF);
//#elseif MC >= 260200
                //$$ 0xFFFFFFFF,
                //$$ false);
//#endif
//#if MC >= 260102
//$$
        //$$ // 锁定状态提示（右侧配方优先级区域下方）
        //$$ if (priorityLocked) {
            //$$ ctx.drawString(
                    //$$ this.font,
                    //$$ I18n.tr("litematlist.label.priority_locked_hint"),
                    //$$ sliderAreaLeft,
                    //$$ SLIDER_TOP + recipeOrder.size() * (SLIDER_HEIGHT + SLIDER_GAP) + 4,
                    //$$ 0xAAAAAA);
        //$$ }
//$$
        //$$ // 配方优先级滑块文字 + 复选框
        //$$ for (int i = 0; i < recipeOrder.size(); i++) {
            //$$ int y = SLIDER_TOP + i * (sliderItemHeight + SLIDER_GAP);
            //$$ RawMaterialConfig.RecipeTypeConfig config = recipeOrder.get(i);
//$$
            //$$ int checkboxX = sliderAreaLeft + 4;
            //$$ int checkboxY = y + 9;
            //$$ String checkboxText = config.enabled ? "☑" : "☐";
            //$$ int checkboxColor = config.enabled ? 0xFF55FF55 : 0xFFAAAAAA;
            //$$ ctx.drawString(this.font, checkboxText, checkboxX, checkboxY, checkboxColor);
//$$
            //$$ if (!priorityLocked) {
                //$$ ctx.drawString(this.font, "≡ ", sliderAreaLeft + 18, y + 8, 0xAAAAAA);
            //$$ }
//#endif
//#if MC == 260102 || MC == 260400
            //$$ // 工作方块图标（切石机/工作台/熔炉/锻造台）
//#endif
//#if MC >= 260102
            //$$ Item recipeItem =
                    //$$ switch (config.key) {
                        //$$ case "stonecutter" -> Items.STONECUTTER;
                        //$$ case "crafting" -> Items.CRAFTING_TABLE;
                        //$$ case "furnace" -> Items.FURNACE;
                        //$$ case "smithing" -> Items.SMITHING_TABLE;
                        //$$ default -> Items.AIR;
                    //$$ };
            //$$ if (recipeItem != Items.AIR) {
//#endif
//#if MC == 260102
                //$$ drawContext.fakeItem(new ItemStack(recipeItem), sliderAreaLeft + 34, y + 7);
//#elseif MC >= 260200
                //$$ ctx.renderItem(new ItemStack(recipeItem), sliderAreaLeft + 34, y + 7);
//#endif
//#if MC >= 260102
            //$$ }
            //$$ ctx.drawString(
                    //$$ this.font, config.getDisplayName(), sliderAreaLeft + 54, y + 8, 0xFFFFFFFF);
        //$$ }
//$$
        //$$ ctx.drawString(
                //$$ this.font,
                //$$ I18n.tr("litematlist.label.whitelist_title"),
                //$$ GRID_LEFT,
                //$$ LIST_TOP - 14,
                //$$ 0xFFFFFFFF);
//#endif
//#if MC == 260102
//$$
//#endif
//#if MC < 260200
        col = 0;
        row = 0;
        for (int i = scrollOffset; i < whitelistItems.size(); i++) {
            Item item = whitelistItems.get(i);
            int x = startX + col * (ICON_SIZE + ICON_GAP);
            int y = startY + row * (ICON_SIZE + ICON_GAP + 2);
            if (y + ICON_SIZE > this.height - 50) break;

//#endif
//#if MC < 12001
            //$$ Minecraft.getInstance()
                    //$$ .getItemRenderer()
//#endif
//#if MC >= 12001 && MC < 260102
            drawContext.renderItem(new ItemStack(item), x + 1, y + 1);
//#elseif MC == 11701
                    //$$ .renderAndDecorateFakeItem(new ItemStack(item), x + 1, y + 1);
//#elseif MC == 11904
                    //$$ .renderAndDecorateFakeItem(matrices, new ItemStack(item), x + 1, y + 1);
//#endif
//#if MC < 260102

//#endif
//#if MC < 12101
            //$$ // 删除按钮（右上角红叉）——提升图层绘制在物品图标之上
//#endif
//#if MC >= 12101 && MC < 260102
            // 删除按钮（右上角红叉）——绘制于物品图标之后，按绘制顺序覆盖在最上层
//#elseif MC < 12001
            //$$ matrices.pushPose();
            //$$ matrices.translate(0.0F, 0.0F, 300.0F);
            //$$ GuiComponent.fill(matrices, x + ICON_SIZE - 7, y, x + ICON_SIZE, y + 7, 0x80FF0000);
            //$$ this.font.drawShadow(matrices, "×", x + ICON_SIZE - 6, y + 1, 0xFFFFFFFF);
            //$$ matrices.popPose();
//#elseif MC == 12001
            //$$ drawContext.pose().pushPose();
            //$$ drawContext.pose().translate(0.0F, 0.0F, 300.0F);
//#elseif MC == 260102
            //$$ drawContext.fakeItem(new ItemStack(item), x + 1, y + 1);
//$$
//#endif
//#if MC >= 12001 && MC < 260200
            drawContext.fill(x + ICON_SIZE - 7, y, x + ICON_SIZE, y + 7, 0x80FF0000);
//#endif
//#if MC >= 12001 && MC < 260102
            drawContext.drawString(this.font, "×", x + ICON_SIZE - 6, y + 1, 0xFFFFFFFF);
//#endif
//#if MC == 12001
            //$$ drawContext.pose().popPose();
//#elseif MC == 260102
            //$$ ctx.drawString(this.font, "×", x + ICON_SIZE - 6, y + 1, 0xFFFFFFFF);
//$$
            //$$ if (mouseX >= x && mouseX <= x + ICON_SIZE && mouseY >= y && mouseY <= y + ICON_SIZE) {
                //$$ String tooltip = new ItemStack(item).getHoverName().getString();
                //$$ ctx.getGuiGraphics()
                        //$$ .setTooltipForNextFrame(
                                //$$ this.font, Component.literal(tooltip), mouseX, mouseY);
            //$$ }
//#endif
//#if MC < 260200

            col++;
            if (col >= GRID_COLS) {
                col = 0;
                row++;
            }
        }

//#endif
//#if MC < 260102
        // 第3层：确认对话框（黑框与文字，绘制于物品之上、按钮之下）
//#elseif MC == 260102
        //$$ // 确认对话框背景：绘制于所有网格物品之后，防止物品覆盖黑框
//#endif
//#if MC < 260200
        if (pendingDeleteItem != null || showResetConfirm) {
//#endif
//#if MC >= 12001 && MC < 260200
            renderConfirmDialogBackground(drawContext);
//#elseif MC < 12001
            //$$ renderConfirmDialogBackground(matrices);
//#endif
//#if MC < 260200
        }

        if (pendingDeleteItem != null) {
//#endif
//#if MC >= 12001 && MC < 260102
            renderDeleteConfirmDialog(drawContext, mouseX, mouseY);
//#elseif MC < 12001
            //$$ renderDeleteConfirmDialog(matrices, mouseX, mouseY);
//#elseif MC == 260102
            //$$ renderDeleteConfirmDialog(ctx, mouseX, mouseY);
//#endif
//#if MC < 260200
        }

        if (showResetConfirm) {
//#endif
//#if MC >= 12001 && MC < 260102
            renderResetConfirmDialog(drawContext, mouseX, mouseY);
//#elseif MC < 12001
            //$$ renderResetConfirmDialog(matrices, mouseX, mouseY);
//#endif
//#if MC < 260102
        }

        // 第4层：按钮（最上层，防止黑框覆盖按钮）
//#endif
//#if MC >= 12001 && MC < 260102
        super.render(drawContext, mouseX, mouseY, delta);
//#elseif MC < 12001
        //$$ super.render(matrices, mouseX, mouseY, delta);
//#endif
//#if MC < 260102

        // 第3层：文字和图标

//#endif
//#if MC >= 12001 && MC < 260102
        drawContext.drawString(
                this.font,
//#elseif MC < 12001
        //$$ this.font.drawShadow(
                //$$ matrices,
//#endif
//#if MC < 260102
                I18n.tr("litematlist.label.recipe_priority"),
                sliderAreaLeft,
                20,
                0xFFFFFFFF);

//#endif
//#if MC >= 12001 && MC < 260102
        drawContext.drawString(
                this.font,
//#elseif MC < 12001
        //$$ this.font.draw(
                //$$ matrices,
//#endif
//#if MC < 260102
                I18n.tr("litematlist.label.recipe_priority_order"),
                sliderAreaLeft,
                SLIDER_TOP - 14,
//#endif
//#if MC >= 12001 && MC < 260102
                0xFFFFFFFF,
                false);
//#elseif MC < 12001
                //$$ 0xFFFFFFFF);
//#endif
//#if MC < 260102

        // 锁定状态提示（右侧配方优先级区域下方）
        if (priorityLocked) {
//#endif
//#if MC >= 12001 && MC < 260102
            drawContext.drawString(
                    this.font,
//#elseif MC < 12001
            //$$ this.font.drawShadow(
                    //$$ matrices,
//#endif
//#if MC < 260102
                    I18n.tr("litematlist.label.priority_locked_hint"),
                    sliderAreaLeft,
                    SLIDER_TOP + recipeOrder.size() * (SLIDER_HEIGHT + SLIDER_GAP) + 4,
                    0xAAAAAA);
        }

        // 配方优先级滑块文字 + 复选框
        for (int i = 0; i < recipeOrder.size(); i++) {
            int y = SLIDER_TOP + i * (sliderItemHeight + SLIDER_GAP);
            RawMaterialConfig.RecipeTypeConfig config = recipeOrder.get(i);

            int checkboxX = sliderAreaLeft + 4;
            int checkboxY = y + 9;
            String checkboxText = config.enabled ? "☑" : "☐";
            int checkboxColor = config.enabled ? 0xFF55FF55 : 0xFFAAAAAA;
//#endif
//#if MC >= 12001 && MC < 260102
            drawContext.drawString(this.font, checkboxText, checkboxX, checkboxY, checkboxColor);
//#elseif MC < 12001
            //$$ this.font.drawShadow(matrices, checkboxText, checkboxX, checkboxY, checkboxColor);
//#endif
//#if MC < 260102

            if (!priorityLocked) {
//#endif
//#if MC >= 12001 && MC < 260102
                drawContext.drawString(this.font, "≡ ", sliderAreaLeft + 18, y + 8, 0xAAAAAA);
//#elseif MC < 12001
                //$$ this.font.drawShadow(matrices, "≡ ", sliderAreaLeft + 18, y + 8, 0xAAAAAA);
//#endif
//#if MC < 260102
            }
            // 工作方块图标（切石机/工作台/熔炉/锻造台）
            Item recipeItem = recipeTypeItem(config.key);
            if (recipeItem != Items.AIR) {
//#endif
//#if MC < 12001
                //$$ Minecraft.getInstance()
                        //$$ .getItemRenderer()
                        //$$ .renderAndDecorateFakeItem(
//#endif
//#if MC == 11701
                                //$$ new ItemStack(recipeItem), sliderAreaLeft + 34, y + 7);
//#elseif MC == 11904
                                //$$ matrices, new ItemStack(recipeItem), sliderAreaLeft + 34, y + 7);
//#endif
//#if MC >= 12001 && MC < 260102
                drawContext.renderItem(new ItemStack(recipeItem), sliderAreaLeft + 34, y + 7);
            }
            drawContext.drawString(
                    this.font, config.getDisplayName(), sliderAreaLeft + 54, y + 8, 0xFFFFFFFF);
        }

        drawContext.drawString(
                this.font,
//#elseif MC < 12001
            //$$ }
            //$$ this.font.drawShadow(
                    //$$ matrices, config.getDisplayName(), sliderAreaLeft + 54, y + 8, 0xFFFFFFFF);
        //$$ }
//$$
        //$$ this.font.drawShadow(
                //$$ matrices,
//#endif
//#if MC < 260102
                I18n.tr("litematlist.label.whitelist_title"),
                GRID_LEFT,
                LIST_TOP - 14,
                0xFFFFFFFF);
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111 || MC == 260200 || MC == 260300 || MC == 260400

        col = 0;
        row = 0;
        for (int i = scrollOffset; i < whitelistItems.size(); i++) {
            Item item = whitelistItems.get(i);
            int x = startX + col * (ICON_SIZE + ICON_GAP);
            int y = startY + row * (ICON_SIZE + ICON_GAP + 2);
            if (y + ICON_SIZE > this.height - 50) break;
            if (mouseX >= x && mouseX <= x + ICON_SIZE && mouseY >= y && mouseY <= y + ICON_SIZE) {
//#endif
//#if MC < 12104
                //$$ String tooltip = item.getDescription().getString();
//#endif
//#if MC >= 12104 && MC < 260102
                String tooltip = item.getName().getString();
//#elseif MC < 12001
                //$$ this.renderTooltip(matrices, Component.nullToEmpty(tooltip), mouseX, mouseY);
//#endif
//#if MC >= 12108 && MC < 260102
                drawContext.setTooltipForNextFrame(
//#elseif MC >= 12001 && MC < 12108
                //$$ drawContext.renderTooltip(
//#endif
//#if MC >= 12001 && MC < 260102
                        this.font, Component.nullToEmpty(tooltip), mouseX, mouseY);
//#elseif MC >= 260200
                //$$ String tooltip = new ItemStack(item).getHoverName().getString();
//$$
                //$$ int tooltipW = this.font.width(tooltip) + 8;
                //$$ int tooltipX = mouseX + 12;
                //$$ int tooltipY = mouseY - 12;
                //$$ if (tooltipX + tooltipW > this.width) tooltipX = this.width - tooltipW - 4;
                //$$ if (tooltipY < 4) tooltipY = mouseY + 16;
                //$$ ctx.fill(tooltipX, tooltipY, tooltipX + tooltipW, tooltipY + 16, 0xCC000000);
                //$$ ctx.fill(
                        //$$ tooltipX + 1,
                        //$$ tooltipY + 1,
                        //$$ tooltipX + tooltipW - 1,
                        //$$ tooltipY + 15,
                        //$$ 0xCC333333);
                //$$ ctx.drawString(this.font, tooltip, tooltipX + 4, tooltipY + 4, 0xFFFFFFFF);
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111 || MC == 260200 || MC == 260300 || MC == 260400
            }
            col++;
            if (col >= GRID_COLS) {
                col = 0;
                row++;
            }
        }
//#endif
//#if MC < 260102
    }

//#endif
//#if MC >= 12001 && MC < 260102
    private void renderConfirmDialogBackground(GuiGraphics drawContext) {
//#elseif MC < 12001
    //$$ private void renderConfirmDialogBackground(PoseStack matrices) {
//#elseif MC == 260102
            //$$ renderResetConfirmDialog(ctx, mouseX, mouseY);
        //$$ }
//$$
        //$$ // 按钮层（最高层，防止黑框覆盖按钮）
        //$$ ctx.nextStratum();
        //$$ super.extractRenderState(drawContext, mouseX, mouseY, partialTicks);
//#endif
//#if MC >= 260102
    //$$ }
//$$
    //$$ private void renderConfirmDialogBackground(GuiGraphicsExtractor drawContext) {
//#endif
        int dialogW = 240;
        int dialogH = 80;
        int dialogX = (this.width - dialogW) / 2;
        int dialogY = (this.height - dialogH) / 2;
//#if MC >= 12001
        drawContext.fill(dialogX, dialogY, dialogX + dialogW, dialogY + dialogH, 0xE0000000);
        drawContext.fill(dialogX, dialogY, dialogX + dialogW, dialogY + 1, 0xFFFFFFFF);
        drawContext.fill(
                dialogX, dialogY + dialogH - 1, dialogX + dialogW, dialogY + dialogH, 0xFFFFFFFF);
        drawContext.fill(dialogX, dialogY, dialogX + 1, dialogY + dialogH, 0xFFFFFFFF);
        drawContext.fill(
                dialogX + dialogW - 1, dialogY, dialogX + dialogW, dialogY + dialogH, 0xFFFFFFFF);
    }

//#else
        //$$ GuiComponent.fill(
                //$$ matrices, dialogX, dialogY, dialogX + dialogW, dialogY + dialogH, 0xE0000000);
        //$$ GuiComponent.fill(matrices, dialogX, dialogY, dialogX + dialogW, dialogY + 1, 0xFFFFFFFF);
        //$$ GuiComponent.fill(
                //$$ matrices,
                //$$ dialogX,
                //$$ dialogY + dialogH - 1,
                //$$ dialogX + dialogW,
                //$$ dialogY + dialogH,
                //$$ 0xFFFFFFFF);
        //$$ GuiComponent.fill(matrices, dialogX, dialogY, dialogX + 1, dialogY + dialogH, 0xFFFFFFFF);
        //$$ GuiComponent.fill(
                //$$ matrices,
                //$$ dialogX + dialogW - 1,
                //$$ dialogY,
                //$$ dialogX + dialogW,
                //$$ dialogY + dialogH,
                //$$ 0xFFFFFFFF);
    //$$ }
//$$
    //$$ private void renderDeleteConfirmDialog(PoseStack matrices, int mouseX, int mouseY) {
//#endif
//#if MC >= 12001 && MC < 260102
    private void renderDeleteConfirmDialog(GuiGraphics drawContext, int mouseX, int mouseY) {
//#elseif MC == 260102
    //$$ private void renderDeleteConfirmDialog(GuiContext ctx, int mouseX, int mouseY) {
//#elseif MC >= 260200
    //$$ private void renderDeleteConfirmDialog(
            //$$ GuiGraphicsExtractor drawContext, int mouseX, int mouseY) {
        //$$ GuiContext ctx = GuiContext.fromGuiGraphics(drawContext);
//#endif
        int dialogW = 240;
        int dialogH = 80;
        int dialogX = (this.width - dialogW) / 2;
        int dialogY = (this.height - dialogH) / 2;

        String msg =
                I18n.tr(
                        "litematlist.confirm.delete_whitelist",
//#if MC < 12104
                        //$$ pendingDeleteItem.getDescription().getString());
//#endif
//#if MC >= 12104 && MC < 260102
                        pendingDeleteItem.getName().getString());
//#elseif MC < 12001
        //$$ this.font.drawShadow(
                //$$ matrices, msg, this.width / 2 - this.font.width(msg) / 2, dialogY + 15, 0xFFFFFFFF);
//#endif
//#if MC >= 12001 && MC < 260102
        drawContext.drawCenteredString(this.font, msg, this.width / 2, dialogY + 15, 0xFFFFFFFF);
//#elseif MC >= 260102
                        //$$ new ItemStack(pendingDeleteItem).getHoverName().getString());
        //$$ ctx.drawCenteredString(this.font, msg, this.width / 2, dialogY + 15, 0xFFFFFFFF);
//#endif

        ButtonGeneric confirmBtn =
                new ButtonGeneric(
                        dialogX + 30, dialogY + 45, 80, 20, I18n.tr("litematlist.button.confirm"));
        confirmBtn.setRenderDefaultBackground(true);
        this.addButton(
                confirmBtn,
                (IButtonActionListener)
                        (b, mb) -> {
                            whitelistSet.remove(pendingDeleteItem);
                            whitelistItems.clear();
                            whitelistItems.addAll(whitelistSet);
                            sortWhitelistByRegistry();
                            saveConfig();
                            pendingDeleteItem = null;
                            initGui();
                        });

        ButtonGeneric cancelBtn =
                new ButtonGeneric(
                        dialogX + 130, dialogY + 45, 80, 20, I18n.tr("litematlist.button.cancel"));
        cancelBtn.setRenderDefaultBackground(true);
        this.addButton(
                cancelBtn,
                (IButtonActionListener)
                        (b, mb) -> {
                            pendingDeleteItem = null;
                            initGui();
                        });
    }

//#if MC >= 12001 && MC < 260102
    private void renderResetConfirmDialog(GuiGraphics drawContext, int mouseX, int mouseY) {
//#elseif MC < 12001
    //$$ private void renderResetConfirmDialog(PoseStack matrices, int mouseX, int mouseY) {
//#elseif MC == 260102
    //$$ private void renderResetConfirmDialog(GuiContext ctx, int mouseX, int mouseY) {
//#else
    //$$ private void renderResetConfirmDialog(
            //$$ GuiGraphicsExtractor drawContext, int mouseX, int mouseY) {
        //$$ GuiContext ctx = GuiContext.fromGuiGraphics(drawContext);
//#endif
        int dialogW = 240;
        int dialogH = 80;
        int dialogX = (this.width - dialogW) / 2;
        int dialogY = (this.height - dialogH) / 2;

//#if MC >= 12001 && MC < 260102
        drawContext.drawCenteredString(
//#elseif MC < 12001
        //$$ this.font.drawShadow(
                //$$ matrices,
//#else
        //$$ ctx.drawCenteredString(
//#endif
//#if MC >= 12001
                this.font,
//#endif
                I18n.tr("litematlist.confirm.reset_whitelist"),
//#if MC >= 12001
                this.width / 2,
//#else
                //$$ this.width / 2
                        //$$ - this.font.width(I18n.tr("litematlist.confirm.reset_whitelist")) / 2,
//#endif
                dialogY + 15,
                0xFFFFFFFF);

        ButtonGeneric confirmBtn =
                new ButtonGeneric(
                        dialogX + 30, dialogY + 45, 80, 20, I18n.tr("litematlist.button.confirm"));
        confirmBtn.setRenderDefaultBackground(true);
        this.addButton(
                confirmBtn,
                (IButtonActionListener)
                        (b, mb) -> {
                            whitelistSet.clear();
                            whitelistSet.addAll(RawMaterialConfig.DEFAULT_WHITELIST);
                            whitelistItems.clear();
                            whitelistItems.addAll(whitelistSet);
                            sortWhitelistByRegistry();
                            saveConfig();

                            recipeOrder.clear();
                            recipeOrder.add(
                                    new RawMaterialConfig.RecipeTypeConfig(
//#if MC >= 12101
                                            "stonecutter", true, RecipeBookUtils.Type.STONECUTTER));
//#else
                                            //$$ "stonecutter", true, "stonecutter"));
//#endif
                            recipeOrder.add(
                                    new RawMaterialConfig.RecipeTypeConfig(
                                            "crafting",
                                            true,
//#if MC >= 12101
                                            RecipeBookUtils.Type.SHAPED,
                                            RecipeBookUtils.Type.SHAPELESS));
//#else
                                            //$$ "crafting_shaped",
                                            //$$ "crafting_shapeless"));
//#endif
                            recipeOrder.add(
                                    new RawMaterialConfig.RecipeTypeConfig(
//#if MC >= 12101
                                            "furnace", true, RecipeBookUtils.Type.FURNACE));
//#else
                                            //$$ "furnace", true, "smelting"));
//#endif
                            recipeOrder.add(
                                    new RawMaterialConfig.RecipeTypeConfig(
//#if MC >= 12101
                                            "smithing", true, RecipeBookUtils.Type.SMITHING));
//#else
                                            //$$ "smithing", true, "smithing_transform"));
//#endif
                            priorityLocked = false;
                            showResetConfirm = false;
                            initGui();
                        });

        ButtonGeneric cancelBtn =
                new ButtonGeneric(
                        dialogX + 130, dialogY + 45, 80, 20, I18n.tr("litematlist.button.cancel"));
        cancelBtn.setRenderDefaultBackground(true);
        this.addButton(
                cancelBtn,
                (IButtonActionListener)
                        (b, mb) -> {
                            showResetConfirm = false;
                            initGui();
                        });
    }

    @Override
//#if MC >= 12110 && MC < 260102
    public boolean onMouseClicked(MouseButtonEvent click, boolean isDrag) {
        if (super.onMouseClicked(click, isDrag)) return true;

        int mouseX = (int) click.x();
        int mouseY = (int) click.y();
//#elseif MC < 12101
    //$$ public boolean onMouseClicked(int mouseX, int mouseY, int mouseButton) {
        //$$ if (super.onMouseClicked(mouseX, mouseY, mouseButton)) return true;
//#elseif MC >= 12101 && MC < 12110
    //$$ public boolean onMouseClicked(int mouseX, int mouseY, int button) {
        //$$ if (super.onMouseClicked(mouseX, mouseY, button)) return true;
//#else
    //$$ public boolean onMouseClicked(MouseButtonEvent event, boolean isDrag) {
        //$$ if (super.onMouseClicked(event, isDrag)) return true;
//$$
        //$$ int mouseX = (int) event.x();
        //$$ int mouseY = (int) event.y();
//#endif

        if (pendingDeleteItem != null || showResetConfirm) {
            return true;
        }

//#if MC >= 12110 && MC < 260102
        if (click.button() == 0) {
//#elseif MC < 12101
        //$$ if (mouseButton == 0) {
//#elseif MC >= 12101 && MC < 12110
        //$$ if (button == 0) {
//#elseif MC >= 260102 && MC < 260300
        //$$ if (event.button() == 0) {
//#else
        //$$ if (event.button() == 1) { // 26.3 SDL：左键=1
//#endif

            int sliderAreaLeft = this.width - 180;
            int sliderItemHeight = SLIDER_HEIGHT;
            for (int i = 0; i < recipeOrder.size(); i++) {
                int y = SLIDER_TOP + i * (sliderItemHeight + SLIDER_GAP);
                int checkboxX = sliderAreaLeft + 4;
                int checkboxY = y + 9;
                if (mouseX >= checkboxX
                        && mouseX <= checkboxX + 12
                        && mouseY >= checkboxY
                        && mouseY <= checkboxY + 12) {
                    recipeOrder.get(i).enabled = !recipeOrder.get(i).enabled;

                    recipeOrder.sort(
                            (a, b) -> {
                                if (a.enabled == b.enabled) return 0;
                                return a.enabled ? -1 : 1;
                            });
                    initGui();
                    return true;
                }
            }

            int startX = GRID_LEFT;
            int startY = LIST_TOP;
            int col = 0, row = 0;

            for (int i = scrollOffset; i < whitelistItems.size(); i++) {
                int x = startX + col * (ICON_SIZE + ICON_GAP);
                int y = startY + row * (ICON_SIZE + ICON_GAP + 2);

                if (y + ICON_SIZE > this.height - 50) break;

                if (mouseX >= x + ICON_SIZE - 7
                        && mouseX <= x + ICON_SIZE
                        && mouseY >= y
                        && mouseY <= y + 7) {
                    if (Configs.Generic.WHITELIST_DELETE_CONFIRM.getBooleanValue()) {
                        pendingDeleteItem = whitelistItems.get(i);
                        initGui();
                    } else {
                        whitelistSet.remove(whitelistItems.get(i));
                        whitelistItems.clear();
                        whitelistItems.addAll(whitelistSet);
                        sortWhitelistByRegistry();
                        saveConfig();
                        initGui();
                    }
                    return true;
                }

                col++;
                if (col >= GRID_COLS) {
                    col = 0;
                    row++;
                }
            }
        }
        return false;
    }

    @Override
//#if MC >= 12101
    public boolean mouseScrolled(
            double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
//#else
    //$$ public boolean mouseScrolled(double mouseX, double mouseY, double amount) {
//#endif
        if (mouseX >= GRID_LEFT
                && mouseX <= this.width - 200
                && mouseY >= LIST_TOP
                && mouseY <= this.height - 50) {
            int itemsPerRow = GRID_COLS;
            int totalRows = (int) Math.ceil((double) whitelistItems.size() / itemsPerRow);
//#if MC >= 12101
            scrollOffset = Math.max(0, scrollOffset - (int) verticalAmount * itemsPerRow);
//#else
            //$$ scrollOffset = Math.max(0, scrollOffset - (int) amount * itemsPerRow);
//#endif
            scrollOffset =
                    Math.min(scrollOffset, Math.max(0, totalRows - visibleRows) * itemsPerRow);
            initGui();
            return true;
        }
//#if MC >= 12101
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
//#else
        //$$ return super.mouseScrolled(mouseX, mouseY, amount);
//#endif
//#if MC < 260102
    }

    @Override
//#endif
//#if MC >= 12110 && MC < 260102
    public boolean keyPressed(KeyEvent keyInput) {
        if (keyInput.key() == 256) { // ESC：保存配置并返回上一级（原材料界面）
//#elseif MC < 12110
    //$$ public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        //$$ if (keyCode == 256) { // ESC：保存配置并返回上一级（原材料界面）
//#endif
//#if MC < 260102
            saveConfig();
            Minecraft.getInstance().setScreen(parent);
            return true;
        }
//#endif
//#if MC >= 12110 && MC < 260102
        return super.keyPressed(keyInput);
//#elseif MC < 12110
        //$$ return super.keyPressed(keyCode, scanCode, modifiers);
//#endif
    }
}
