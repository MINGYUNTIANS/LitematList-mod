//#if MC == 260102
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
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/**
 * 重命名界面 —— 允许玩家修改 txt 材料列表条目的显示名称。
 * 使用原版输入框自身的光标/滚动逻辑，界面打开时输入框自动聚焦并把光标放到末尾。
 */
public class RenameScreen extends GuiBase {

    private final GuiBase parent;
    private final int entryIndex;
    private final String currentName;
    private final java.util.function.Consumer<String> onRename;
    private EditBox textField;
    private boolean duplicateName = false;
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
    public RenameScreen(GuiBase parent, String currentName, java.util.function.Consumer<String> onRename) {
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

        this.textField = new EditBox(this.font, fieldX, fieldY, fieldWidth, 20, Component.empty());
        this.textField.setMaxLength(256);
        this.textField.setValue(this.currentName);
        this.textField.setResponder(text -> this.previewText = text);
        this.textField.moveCursorToEnd(false);
        this.textField.setFocused(true);
        this.addRenderableWidget(this.textField);
        // 同时设置父界面焦点，键盘/字符事件才会路由到输入框
        this.setFocused((net.minecraft.client.gui.components.events.GuiEventListener) this.textField);

        int buttonY = this.height - 38;

        ButtonGeneric confirmBtn = new ButtonGeneric(this.width / 2 - 85, buttonY, 80, 20,
                I18n.tr("litematlist.button.confirm"));
        confirmBtn.setRenderDefaultBackground(true);
        this.addButton(confirmBtn, (IButtonActionListener) (b, mb) -> confirmRename());

        ButtonGeneric cancelBtn = new ButtonGeneric(this.width / 2 + 5, buttonY, 80, 20,
                I18n.tr("litematlist.button.cancel"));
        cancelBtn.setRenderDefaultBackground(true);
        this.addButton(cancelBtn, (IButtonActionListener) (b, mb) ->
                Minecraft.getInstance().setScreenAndShow(parent));
    }

    private void confirmRename() {
        String newName = this.textField.getValue().trim();
        if (newName.isEmpty()) return;
        if (newName.equals(currentName)) { Minecraft.getInstance().setScreenAndShow(parent); return; }
        if (onRename != null) {
            onRename.accept(newName);
            Minecraft.getInstance().setScreenAndShow(parent);
            return;
        }
        // 阻止重命名为保留名称（项目文件夹）：rawmaterials / project / treetable
        if ("rawmaterials".equalsIgnoreCase(newName) || "project".equalsIgnoreCase(newName) || "treetable".equalsIgnoreCase(newName)) {
            if (entryIndex >= 0 && entryIndex < MaterialListScreen.getLoadedEntries().size()) {
                MaterialListScreen.LoadedEntry cur = MaterialListScreen.getLoadedEntries().get(entryIndex);
                if (cur.isProject) {
                    Minecraft client = Minecraft.getInstance();
                    if (client.player != null) {
                        Component msg1 = Component.literal("§cMINGYUNTIANS阻止了你创建此文件夹");
                        Component link = Component.literal(" §b§u点击进入我的空间")
                                .copy().setStyle(net.minecraft.network.chat.Style.EMPTY
                                        .withClickEvent(new net.minecraft.network.chat.ClickEvent.OpenUrl(java.net.URI.create("https://space.bilibili.com/388648945")))
                                        .withUnderlined(true));
                        client.player.sendSystemMessage(msg1.copy().append(link));
                    }
                    com.litematlist.LitematListMod.LOGGER.warn("阻止重命名项目文件夹为 'rawmaterials'");
                    return;
                }
            }
        }
        // 检测同名项目文件夹
        for (MaterialListScreen.LoadedEntry entry : MaterialListScreen.getLoadedEntries()) {
            if (entry.isProject && entry.name().equals(newName)) {
                duplicateName = true;
                return;
            }
        }
        duplicateName = false;
        MaterialListScreen.renameEntry(this.entryIndex, newName);
        Minecraft.getInstance().setScreenAndShow(parent);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == 256) { // ESC：返回上一级菜单
            Minecraft.getInstance().setScreenAndShow(parent);
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean onMouseClicked(MouseButtonEvent event, boolean isDrag) {
        // 显式聚焦输入框，避免界面重建后原版焦点状态不同步导致光标不显示
        if (this.textField != null && event.x() >= this.textField.getX()
                && event.x() <= this.textField.getX() + this.textField.getWidth()
                && event.y() >= this.textField.getY()
                && event.y() <= this.textField.getY() + this.textField.getHeight()) {
            this.setFocused((net.minecraft.client.gui.components.events.GuiEventListener) this.textField);
            this.textField.setFocused(true);
        }
        return super.onMouseClicked(event, isDrag);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor gfx, int mouseX, int mouseY, float partialTicks) {
        GuiContext ctx = GuiContext.fromGuiGraphics(gfx);
        this.extractBackground(gfx, mouseX, mouseY, partialTicks);
        super.extractRenderState(gfx, mouseX, mouseY, partialTicks);

        // 完整名称预览：按输入框宽度换行，确保任何长度的名称都能完整看到
        if (this.textField != null) {
            java.util.List<String> previewLines = wrapText(this.previewText, this.textField.getWidth() - 4);
            int previewY = this.textField.getY() - 8 - previewLines.size() * 10;
            for (String line : previewLines) {
                ctx.drawString(this.font, line, this.textField.getX(), previewY, 0xFFBBBBBB);
                previewY += 10;
            }
        }

        // 输入框自身绘制边框、文字、光标与滚动
        if (this.textField != null) {
            this.textField.extractWidgetRenderState(gfx, mouseX, mouseY, partialTicks);
        }

        // 重名提示
        if (duplicateName) {
            ctx.drawCenteredString(this.font, "该文件夹名称已存在",
                    this.width / 2, this.height / 2 + 22, 0xFFFF5555);
        }
    }

    /** 按最大像素宽度把文本拆成多行（最多 4 行，超出部分以 ... 结尾） */
    private java.util.List<String> wrapText(String text, int maxWidth) {
        java.util.List<String> lines = new java.util.ArrayList<>();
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
            java.util.List<String> trimmed = new java.util.ArrayList<>(lines.subList(0, 4));
            trimmed.set(3, trimmed.get(3) + "...");
            return trimmed;
        }
        return lines;
    }

    @Override
    public void removed() {
        super.removed();
        if (this.textField != null) {
            this.textField.setFocused(false);
        }
    }
}
//#elseif MC == 260200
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
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/**
 * 重命名界面 —— 允许玩家修改 txt 材料列表条目的显示名称。
 * 使用原版输入框自身的光标/滚动逻辑，界面打开时输入框自动聚焦并把光标放到末尾。
 */
public class RenameScreen extends GuiBase {

    private final GuiBase parent;
    private final int entryIndex;
    private final String currentName;
    private final java.util.function.Consumer<String> onRename;
    private EditBox textField;
    private boolean duplicateName = false;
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
    public RenameScreen(GuiBase parent, String currentName, java.util.function.Consumer<String> onRename) {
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

        this.textField = new EditBox(this.font, fieldX, fieldY, fieldWidth, 20, Component.empty());
        this.textField.setMaxLength(256);
        this.textField.setValue(this.currentName);
        this.textField.setResponder(text -> this.previewText = text);
        this.textField.moveCursorToEnd(false);
        this.textField.setFocused(true);
        this.addRenderableWidget(this.textField);
        // 同时设置父界面焦点，键盘/字符事件才会路由到输入框
        this.setFocused((net.minecraft.client.gui.components.events.GuiEventListener) this.textField);

        int buttonY = this.height - 38;

        ButtonGeneric confirmBtn = new ButtonGeneric(this.width / 2 - 85, buttonY, 80, 20,
                I18n.tr("litematlist.button.confirm"));
        confirmBtn.setRenderDefaultBackground(true);
        this.addButton(confirmBtn, (IButtonActionListener) (b, mb) -> confirmRename());

        ButtonGeneric cancelBtn = new ButtonGeneric(this.width / 2 + 5, buttonY, 80, 20,
                I18n.tr("litematlist.button.cancel"));
        cancelBtn.setRenderDefaultBackground(true);
        this.addButton(cancelBtn, (IButtonActionListener) (b, mb) ->
                Minecraft.getInstance().setScreenAndShow(parent));
    }

    private void confirmRename() {
        String newName = this.textField.getValue().trim();
        if (newName.isEmpty()) return;
        if (newName.equals(currentName)) { Minecraft.getInstance().setScreenAndShow(parent); return; }
        if (onRename != null) {
            onRename.accept(newName);
            Minecraft.getInstance().setScreenAndShow(parent);
            return;
        }
        // 阻止重命名为保留名称（项目文件夹）：rawmaterials / project / treetable
        if ("rawmaterials".equalsIgnoreCase(newName) || "project".equalsIgnoreCase(newName) || "treetable".equalsIgnoreCase(newName)) {
            if (entryIndex >= 0 && entryIndex < MaterialListScreen.getLoadedEntries().size()) {
                MaterialListScreen.LoadedEntry cur = MaterialListScreen.getLoadedEntries().get(entryIndex);
                if (cur.isProject) {
                    Minecraft client = Minecraft.getInstance();
                    if (client.player != null) {
                        Component msg1 = Component.literal("§cMINGYUNTIANS阻止了你创建此文件夹");
                        Component link = Component.literal(" §b§u点击进入我的空间")
                                .copy().setStyle(net.minecraft.network.chat.Style.EMPTY
                                        .withClickEvent(new net.minecraft.network.chat.ClickEvent.OpenUrl(java.net.URI.create("https://space.bilibili.com/388648945")))
                                        .withUnderlined(true));
                        client.player.sendSystemMessage(msg1.copy().append(link));
                    }
                    com.litematlist.LitematListMod.LOGGER.warn("阻止重命名项目文件夹为 'rawmaterials'");
                    return;
                }
            }
        }
        // 检测同名项目文件夹
        for (MaterialListScreen.LoadedEntry entry : MaterialListScreen.getLoadedEntries()) {
            if (entry.isProject && entry.name().equals(newName)) {
                duplicateName = true;
                return;
            }
        }
        duplicateName = false;
        MaterialListScreen.renameEntry(this.entryIndex, newName);
        Minecraft.getInstance().setScreenAndShow(parent);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == 256) { // ESC：返回上一级菜单
            Minecraft.getInstance().setScreenAndShow(parent);
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean onMouseClicked(MouseButtonEvent event, boolean isDrag) {
        // 显式聚焦输入框，避免界面重建后原版焦点状态不同步导致光标不显示
        if (this.textField != null && event.x() >= this.textField.getX()
                && event.x() <= this.textField.getX() + this.textField.getWidth()
                && event.y() >= this.textField.getY()
                && event.y() <= this.textField.getY() + this.textField.getHeight()) {
            this.setFocused((net.minecraft.client.gui.components.events.GuiEventListener) this.textField);
            this.textField.setFocused(true);
        }
        return super.onMouseClicked(event, isDrag);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor gfx, int mouseX, int mouseY, float partialTicks) {
        GuiContext ctx = GuiContext.fromGuiGraphics(gfx);
        this.extractBackground(gfx, mouseX, mouseY, partialTicks);
        super.extractRenderState(gfx, mouseX, mouseY, partialTicks);

        // 完整名称预览：按输入框宽度换行，确保任何长度的名称都能完整看到
        if (this.textField != null) {
            java.util.List<String> previewLines = wrapText(this.previewText, this.textField.getWidth() - 4);
            int previewY = this.textField.getY() - 8 - previewLines.size() * 10;
            for (String line : previewLines) {
                ctx.drawString(this.font, line, this.textField.getX(), previewY, 0xFFBBBBBB);
                previewY += 10;
            }
        }

        // 输入框自身绘制边框、文字、光标与滚动
        if (this.textField != null) {
            this.textField.extractWidgetRenderState(gfx, mouseX, mouseY, partialTicks);
        }

        // 重名提示
        if (duplicateName) {
            ctx.drawCenteredString(this.font, "该文件夹名称已存在",
                    this.width / 2, this.height / 2 + 22, 0xFFFF5555);
        }
    }

    /** 按最大像素宽度把文本拆成多行（最多 4 行，超出部分以 ... 结尾） */
    private java.util.List<String> wrapText(String text, int maxWidth) {
        java.util.List<String> lines = new java.util.ArrayList<>();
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
            java.util.List<String> trimmed = new java.util.ArrayList<>(lines.subList(0, 4));
            trimmed.set(3, trimmed.get(3) + "...");
            return trimmed;
        }
        return lines;
    }

    @Override
    public void removed() {
        super.removed();
        if (this.textField != null) {
            this.textField.setFocused(false);
        }
    }
}
//#else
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
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/**
 * 重命名界面 —— 允许玩家修改 txt 材料列表条目的显示名称。
 * 使用原版输入框自身的光标/滚动逻辑，界面打开时输入框自动聚焦并把光标放到末尾。
 */
public class RenameScreen extends GuiBase {

    private final GuiBase parent;
    private final int entryIndex;
    private final String currentName;
    private final java.util.function.Consumer<String> onRename;
    private EditBox textField;
    private boolean duplicateName = false;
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
    public RenameScreen(GuiBase parent, String currentName, java.util.function.Consumer<String> onRename) {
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

        this.textField = new EditBox(this.font, fieldX, fieldY, fieldWidth, 20, Component.empty());
        this.textField.setMaxLength(256);
        this.textField.setValue(this.currentName);
        this.textField.setResponder(text -> this.previewText = text);
        this.textField.moveCursorToEnd(false);
        this.textField.setFocused(true);
        this.addRenderableWidget(this.textField);
        // 同时设置父界面焦点，键盘/字符事件才会路由到输入框
        this.setFocused((net.minecraft.client.gui.components.events.GuiEventListener) this.textField);

        int buttonY = this.height - 38;

        ButtonGeneric confirmBtn = new ButtonGeneric(this.width / 2 - 85, buttonY, 80, 20,
                I18n.tr("litematlist.button.confirm"));
        confirmBtn.setRenderDefaultBackground(true);
        this.addButton(confirmBtn, (IButtonActionListener) (b, mb) -> confirmRename());

        ButtonGeneric cancelBtn = new ButtonGeneric(this.width / 2 + 5, buttonY, 80, 20,
                I18n.tr("litematlist.button.cancel"));
        cancelBtn.setRenderDefaultBackground(true);
        this.addButton(cancelBtn, (IButtonActionListener) (b, mb) ->
                Minecraft.getInstance().setScreenAndShow(parent));
    }

    private void confirmRename() {
        String newName = this.textField.getValue().trim();
        if (newName.isEmpty()) return;
        if (newName.equals(currentName)) { Minecraft.getInstance().setScreenAndShow(parent); return; }
        if (onRename != null) {
            onRename.accept(newName);
            Minecraft.getInstance().setScreenAndShow(parent);
            return;
        }
        // 阻止重命名为保留名称（项目文件夹）：rawmaterials / project / treetable
        if ("rawmaterials".equalsIgnoreCase(newName) || "project".equalsIgnoreCase(newName) || "treetable".equalsIgnoreCase(newName)) {
            if (entryIndex >= 0 && entryIndex < MaterialListScreen.getLoadedEntries().size()) {
                MaterialListScreen.LoadedEntry cur = MaterialListScreen.getLoadedEntries().get(entryIndex);
                if (cur.isProject) {
                    Minecraft client = Minecraft.getInstance();
                    if (client.player != null) {
                        Component msg1 = Component.literal("§cMINGYUNTIANS阻止了你创建此文件夹");
                        Component link = Component.literal(" §b§u点击进入我的空间")
                                .copy().setStyle(net.minecraft.network.chat.Style.EMPTY
                                        .withClickEvent(new net.minecraft.network.chat.ClickEvent.OpenUrl(java.net.URI.create("https://space.bilibili.com/388648945")))
                                        .withUnderlined(true));
                        client.player.sendSystemMessage(msg1.copy().append(link));
                    }
                    com.litematlist.LitematListMod.LOGGER.warn("阻止重命名项目文件夹为 'rawmaterials'");
                    return;
                }
            }
        }
        // 检测同名项目文件夹
        for (MaterialListScreen.LoadedEntry entry : MaterialListScreen.getLoadedEntries()) {
            if (entry.isProject && entry.name().equals(newName)) {
                duplicateName = true;
                return;
            }
        }
        duplicateName = false;
        MaterialListScreen.renameEntry(this.entryIndex, newName);
        Minecraft.getInstance().setScreenAndShow(parent);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == 41) { // ESC（26.3 SDL scancode）：返回上一级菜单
            Minecraft.getInstance().setScreenAndShow(parent);
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean onMouseClicked(MouseButtonEvent event, boolean isDrag) {
        // 显式聚焦输入框，避免界面重建后原版焦点状态不同步导致光标不显示
        if (this.textField != null && event.x() >= this.textField.getX()
                && event.x() <= this.textField.getX() + this.textField.getWidth()
                && event.y() >= this.textField.getY()
                && event.y() <= this.textField.getY() + this.textField.getHeight()) {
            this.setFocused((net.minecraft.client.gui.components.events.GuiEventListener) this.textField);
            this.textField.setFocused(true);
        }
        return super.onMouseClicked(event, isDrag);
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
        super.extractRenderState(gfx);
//#else
        this.extractBackground(gfx, mouseX, mouseY, partialTicks);
        super.extractRenderState(gfx, mouseX, mouseY, partialTicks);
//#endif

        // 完整名称预览：按输入框宽度换行，确保任何长度的名称都能完整看到
        if (this.textField != null) {
            java.util.List<String> previewLines = wrapText(this.previewText, this.textField.getWidth() - 4);
            int previewY = this.textField.getY() - 8 - previewLines.size() * 10;
            for (String line : previewLines) {
                ctx.drawString(this.font, line, this.textField.getX(), previewY, 0xFFBBBBBB);
                previewY += 10;
            }
        }

        // 输入框自身绘制边框、文字、光标与滚动
        if (this.textField != null) {
//#if MC == 260400
            this.textField.extractWidgetRenderState(gfx);
//#else
            this.textField.extractWidgetRenderState(gfx, mouseX, mouseY, partialTicks);
//#endif
        }

        // 重名提示
        if (duplicateName) {
            ctx.drawCenteredString(this.font, "该文件夹名称已存在",
                    this.width / 2, this.height / 2 + 22, 0xFFFF5555);
        }
    }

    /** 按最大像素宽度把文本拆成多行（最多 4 行，超出部分以 ... 结尾） */
    private java.util.List<String> wrapText(String text, int maxWidth) {
        java.util.List<String> lines = new java.util.ArrayList<>();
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
            java.util.List<String> trimmed = new java.util.ArrayList<>(lines.subList(0, 4));
            trimmed.set(3, trimmed.get(3) + "...");
            return trimmed;
        }
        return lines;
    }

    @Override
    public void removed() {
        super.removed();
        if (this.textField != null) {
            this.textField.setFocused(false);
        }
    }
}
//#endif
