package com.litematlist.gui;

import com.litematlist.LitematListMod;
import com.litematlist.util.I18n;
//#if MC < 12001
//$$ import com.mojang.blaze3d.vertex.PoseStack;
//#endif

import fi.dy.masa.malilib.gui.GuiBase;
import fi.dy.masa.malilib.gui.button.ButtonGeneric;
import fi.dy.masa.malilib.gui.button.IButtonActionListener;
//#if MC >= 260102
//$$ import fi.dy.masa.malilib.render.GuiContext;
//#endif

import net.minecraft.client.Minecraft;
//#if MC >= 12001 && MC < 260102
import net.minecraft.client.gui.GuiGraphics;
//#elseif MC >= 260102
//$$ import net.minecraft.client.gui.GuiGraphicsExtractor;
//#endif
import net.minecraft.client.gui.components.EditBox;
//#if MC >= 260102
//$$ import net.minecraft.client.gui.components.events.GuiEventListener;
//#endif
//#if MC >= 12110
import net.minecraft.client.input.KeyEvent;
//#endif
//#if MC >= 260102
//$$ import net.minecraft.client.input.MouseButtonEvent;
//#endif
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
//#if MC == 11701
//$$ import net.minecraft.network.chat.TextComponent;
//#endif
//#if MC < 12101
//$$
//#elseif MC >= 260102
//$$ import net.minecraft.network.chat.Style;
//#endif
//#if MC >= 12101

import java.net.URI;
//#endif
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * 重命名界面 —— 允许玩家修改 txt 材料列表条目的显示名称。
 * 使用原版输入框自身的光标/滚动逻辑，界面打开时输入框自动聚焦并把光标放到末尾。
 */
public class RenameScreen extends GuiBase {

    private final GuiBase parent;
    private final int entryIndex;
    private final String currentName;
    private final Consumer<String> onRename;
    private EditBox textField;
    private boolean duplicateName = false;
//#if MC < 260102
    private int maxNameLength = 256;
//#endif

    /** 输入框当前内容的完整预览（换行显示，避免长名称被输入框横向滚动截断） */
    private String previewText = "";

    public RenameScreen(GuiBase parent, int entryIndex, String currentName) {
        super();
        this.parent = parent;
        this.entryIndex = entryIndex;
        this.currentName = currentName;
        this.onRename = null;
        this.title = I18n.tr("litematlist.title.rename");
    }

    /** 通用重命名：确认后把新名字交给回调（备货区域使用） */
    public RenameScreen(GuiBase parent, String currentName, Consumer<String> onRename) {
        super();
        this.parent = parent;
        this.entryIndex = -1;
        this.currentName = currentName;
        this.onRename = onRename;
        this.title = I18n.tr("litematlist.title.rename");
    }

    @Override
    public void initGui() {
        super.initGui();

        // 输入框占满可用宽度；完整名称在上方换行预览，避免原版输入框的横向滚动造成“截断”
        int fieldWidth = Math.max(240, this.width - 40);
        int fieldX = this.width / 2 - fieldWidth / 2;
        int fieldY = this.height / 2 - 10;
        this.previewText = this.currentName;

//#if MC >= 11904
        this.textField = new EditBox(this.font, fieldX, fieldY, fieldWidth, 20, Component.empty());
//#else
        //$$ this.textField =
                //$$ new EditBox(this.font, fieldX, fieldY, fieldWidth, 20, TextComponent.EMPTY);
//#endif
//#if MC < 260102
        this.textField.setMaxLength(this.maxNameLength);
//#else
        //$$ this.textField.setMaxLength(256);
//#endif
        this.textField.setValue(this.currentName);
        this.textField.setResponder(text -> this.previewText = text);
//#if MC >= 12101 && MC < 260102
        this.textField.moveCursorToEnd(true);
//#elseif MC < 12101
        //$$ this.textField.moveCursorToEnd();
//#endif
//#if MC < 260102
        this.addWidget(this.textField);
        // 通过 Screen 设置焦点：1.17.1 的 ClickableWidget#setFocused 是 protected
        this.setFocused(this.textField);
//#else
        //$$ this.textField.moveCursorToEnd(false);
        //$$ this.textField.setFocused(true);
        //$$ this.addRenderableWidget(this.textField);
        //$$ // 同时设置父界面焦点，键盘/字符事件才会路由到输入框
        //$$ this.setFocused((GuiEventListener) this.textField);
//#endif

        int buttonY = this.height - 38;

        ButtonGeneric confirmBtn =
                new ButtonGeneric(
                        this.width / 2 - 85,
                        buttonY,
                        80,
                        20,
                        I18n.tr("litematlist.button.confirm"));
        confirmBtn.setRenderDefaultBackground(true);
        this.addButton(confirmBtn, (IButtonActionListener) (b, mb) -> confirmRename());

        ButtonGeneric cancelBtn =
                new ButtonGeneric(
                        this.width / 2 + 5, buttonY, 80, 20, I18n.tr("litematlist.button.cancel"));
        cancelBtn.setRenderDefaultBackground(true);
        this.addButton(
                cancelBtn,
//#if MC < 260102
                (IButtonActionListener) (b, mb) -> Minecraft.getInstance().setScreen(parent));
//#else
                //$$ (IButtonActionListener)
                        //$$ (b, mb) -> Minecraft.getInstance().setScreenAndShow(parent));
//#endif
    }

    private void confirmRename() {
        String newName = this.textField.getValue().trim();
        if (newName.isEmpty()) return;
        if (newName.equals(currentName)) {
//#if MC < 260102
            Minecraft.getInstance().setScreen(parent);
//#else
            //$$ Minecraft.getInstance().setScreenAndShow(parent);
//#endif
            return;
        }
        if (onRename != null) {
            onRename.accept(newName);
//#if MC < 260102
            Minecraft.getInstance().setScreen(parent);
//#else
            //$$ Minecraft.getInstance().setScreenAndShow(parent);
//#endif
            return;
        }
        // 阻止重命名为保留名称（项目文件夹）：rawmaterials / project / treetable
        if ("rawmaterials".equalsIgnoreCase(newName)
                || "project".equalsIgnoreCase(newName)
                || "treetable".equalsIgnoreCase(newName)) {
//#if MC < 260102

//#endif
            if (entryIndex >= 0 && entryIndex < MaterialListScreen.getLoadedEntries().size()) {
                MaterialListScreen.LoadedEntry cur =
                        MaterialListScreen.getLoadedEntries().get(entryIndex);
                if (cur.isProject) {
                    Minecraft client = Minecraft.getInstance();
                    if (client.player != null) {
//#if MC >= 11904
                        Component msg1 = Component.literal("§cMINGYUNTIANS阻止了你创建此文件夹");
//#else
                        //$$ Component msg1 = new TextComponent("§cMINGYUNTIANS阻止了你创建此文件夹");
//#endif
                        Component link =
//#if MC >= 11904
                                Component.literal(" §b§u点击进入我的空间")
//#else
                                //$$ new TextComponent(" §b§u点击进入我的空间")
//#endif
//#if MC < 260102
                                        .withStyle(
                                                style ->
                                                        style.withClickEvent(
//#endif
//#if MC < 12108
                                                                        //$$ new ClickEvent(
                                                                                //$$ ClickEvent.Action
                                                                                        //$$ .OPEN_URL,
//#endif
//#if MC >= 12108 && MC < 260102
                                                                        new ClickEvent.OpenUrl(
//#elseif MC < 12101
                                                                                //$$ "https://space.bilibili.com/388648945"))
//#endif
//#if MC >= 12101 && MC < 260102
                                                                                URI.create(
//#endif
//#if MC >= 12108 && MC < 260102
                                                                                        "https://space.bilibili.com/388648945")))
//#elseif MC >= 12101 && MC < 12108
                                                                                                //$$ "https://space.bilibili.com/388648945")
                                                                                        //$$ .toString()))
//#endif
//#if MC < 260102
                                                                .withUnderlined(true));
                        client.player.displayClientMessage(msg1.copy().append(link), false);
//#else
                                        //$$ .copy()
                                        //$$ .setStyle(
                                                //$$ Style.EMPTY
                                                        //$$ .withClickEvent(
                                                                //$$ new ClickEvent.OpenUrl(
                                                                        //$$ URI.create(
                                                                                //$$ "https://space.bilibili.com/388648945")))
                                                        //$$ .withUnderlined(true));
                        //$$ client.player.sendSystemMessage(msg1.copy().append(link));
//#endif
                    }
                    LitematListMod.LOGGER.warn("阻止重命名项目文件夹为 'rawmaterials'");
                    return;
                }
            }
        }
        // 避免同名条目覆盖已有手动清单的数据
        for (MaterialListScreen.LoadedEntry entry : MaterialListScreen.getLoadedEntries()) {
            if (entry.name().equals(newName)) {
                duplicateName = true;
                return;
            }
        }
        duplicateName = false;
        MaterialListScreen.renameEntry(this.entryIndex, newName);
//#if MC < 260102
        Minecraft.getInstance().setScreen(parent);
    }

    @Override
//#endif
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
        //$$ Minecraft.getInstance().setScreenAndShow(parent);
    //$$ }
//$$
    //$$ @Override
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
//#if MC < 12110
        //$$ return super.keyPressed(keyCode, scanCode, modifiers);
    //$$ }
//$$
    //$$ @Override
//#endif
//#if MC >= 12110 && MC < 260102
        return super.keyPressed(keyInput);
    }

    @Override
//#elseif MC < 12001
    //$$ public void render(PoseStack matrices, int mouseX, int mouseY, float partialTicks) {
        //$$ this.renderBackground(matrices);
        //$$ super.render(matrices, mouseX, mouseY, partialTicks);
//#endif
//#if MC >= 12001 && MC < 260102
    public void render(GuiGraphics drawContext, int mouseX, int mouseY, float partialTicks) {
//#endif
//#if MC >= 12101 && MC < 260102
        this.renderBackground(drawContext, mouseX, mouseY, partialTicks);
//#elseif MC == 12001
        //$$ this.renderBackground(drawContext);
//#endif
//#if MC >= 12001 && MC < 260102
        super.render(drawContext, mouseX, mouseY, partialTicks);
//#elseif MC >= 260102
        //$$ return super.keyPressed(event);
    //$$ }
//$$
    //$$ @Override
    //$$ public boolean onMouseClicked(MouseButtonEvent event, boolean isDrag) {
        //$$ // 显式聚焦输入框，避免界面重建后原版焦点状态不同步导致光标不显示
        //$$ if (this.textField != null
                //$$ && event.x() >= this.textField.getX()
                //$$ && event.x() <= this.textField.getX() + this.textField.getWidth()
                //$$ && event.y() >= this.textField.getY()
                //$$ && event.y() <= this.textField.getY() + this.textField.getHeight()) {
            //$$ this.setFocused((GuiEventListener) this.textField);
            //$$ this.textField.setFocused(true);
        //$$ }
        //$$ return super.onMouseClicked(event, isDrag);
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
        //$$ super.extractRenderState(gfx, mouseX, mouseY, partialTicks);
//#elseif MC == 260400
        //$$ this.extractBackground(gfx);
        //$$ super.extractRenderState(gfx);
//#endif

        // 完整名称预览：按输入框宽度换行，确保任何长度的名称都能完整看到
        if (this.textField != null) {
            List<String> previewLines = wrapText(this.previewText, this.textField.getWidth() - 4);
//#if MC >= 11904 && MC < 260102
            int previewX = this.textField.getX();
//#elseif MC == 11701
            //$$ int previewX = this.textField.x;
            //$$ int previewY = this.textField.y - 8 - previewLines.size() * 10;
//#endif
//#if MC >= 11904
            int previewY = this.textField.getY() - 8 - previewLines.size() * 10;
//#endif
            for (String line : previewLines) {
//#if MC >= 12001 && MC < 260102
                drawContext.drawString(this.font, line, previewX, previewY, 0xFFBBBBBB, false);
//#elseif MC < 12001
                //$$ this.font.draw(matrices, line, previewX, previewY, 0xFFBBBBBB);
//#else
                //$$ ctx.drawString(this.font, line, this.textField.getX(), previewY, 0xFFBBBBBB);
//#endif
                previewY += 10;
            }
        }

//#if MC < 260102
        // 输入框只注册为 selectable，需要手动渲染（含边框、文字、光标与滚动）
//#else
        //$$ // 输入框自身绘制边框、文字、光标与滚动
//#endif
        if (this.textField != null) {
//#if MC >= 12001 && MC < 260102
            this.textField.render(drawContext, mouseX, mouseY, partialTicks);
//#elseif MC < 12001
            //$$ this.textField.render(matrices, mouseX, mouseY, partialTicks);
//#elseif MC >= 260102 && MC < 260400
            //$$ this.textField.extractWidgetRenderState(gfx, mouseX, mouseY, partialTicks);
//#else
            //$$ this.textField.extractWidgetRenderState(gfx);
//#endif
        }

        if (duplicateName) {
//#if MC >= 12001 && MC < 260102
            drawContext.drawCenteredString(
//#elseif MC < 12001
            //$$ this.font.drawShadow(
                    //$$ matrices,
                    //$$ "该文件夹名称已存在",
                    //$$ this.width / 2 - this.font.width("该文件夹名称已存在") / 2,
                    //$$ this.height / 2 + 22,
                    //$$ 0xFFFF5555);
//#else
            //$$ ctx.drawCenteredString(
//#endif
//#if MC >= 12001
                    this.font, "该文件夹名称已存在", this.width / 2, this.height / 2 + 22, 0xFFFF5555);
//#endif
        }
    }

    /** 按最大像素宽度把文本拆成多行（最多 4 行，超出部分以 ... 结尾） */
    private List<String> wrapText(String text, int maxWidth) {
        List<String> lines = new ArrayList<>();
        if (text == null || text.isEmpty()) {
            lines.add("");
            return lines;
        }
        StringBuilder current = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '\n') {
                lines.add(current.toString());
                current.setLength(0);
                continue;
            }
            current.append(c);
            if (this.font.width(current.toString()) > maxWidth && current.length() > 1) {
                current.setLength(current.length() - 1);
                lines.add(current.toString());
                current.setLength(0);
                current.append(c);
            }
        }
        lines.add(current.toString());
        if (lines.size() > 4) {
            List<String> trimmed = new ArrayList<>(lines.subList(0, 4));
            trimmed.set(3, trimmed.get(3) + "...");
            return trimmed;
        }
        return lines;
    }

    @Override
    public void removed() {
        super.removed();
        if (this.textField != null) {
//#if MC >= 11904
            this.textField.setFocused(false);
//#else
            //$$ this.setFocused(null);
//#endif
        }
    }
}
