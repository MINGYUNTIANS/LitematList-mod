//#if MC == 260102
package com.litematlist.gui;

import com.litematlist.I18n;
import com.litematlist.LitematListMod;
import fi.dy.masa.litematica.gui.GuiSchematicBrowserBase;
import fi.dy.masa.litematica.gui.widgets.WidgetSchematicBrowser;
import fi.dy.masa.malilib.gui.GuiBase;
import fi.dy.masa.malilib.gui.button.ButtonGeneric;
import fi.dy.masa.malilib.gui.button.IButtonActionListener;
import fi.dy.masa.malilib.gui.widgets.WidgetFileBrowserBase;
import fi.dy.masa.malilib.gui.widgets.WidgetFileBrowserBase.DirectoryEntry;
import fi.dy.masa.malilib.gui.widgets.WidgetFileBrowserBase.DirectoryEntryType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import fi.dy.masa.malilib.render.GuiContext;

import java.nio.file.Path;

/**
 * 原理图文件浏览器 —— 继承 Litematica 的 GuiSchematicBrowserBase，
 * 复用 Litematica 原生文件浏览器界面（含三个方形图标按钮），
 * 并自动兼容 SchematicPreview 模组的预览注入。
 */
public class SchematicBrowserScreen extends GuiSchematicBrowserBase {

    private final GuiBase parent;
    private ButtonGeneric renameBtn;
    private String renameLabel = "";
    private final BrowserFileSelection21 fileSelection;
    private ButtonGeneric deleteBtn;
    private String deleteLabel = "";
    private int deleteX;
    private int deleteWidth;
    private int renameWidth;
    private int renameX;

    public SchematicBrowserScreen(GuiBase parent) {
        super(10, 20);
        this.parent = parent;
        this.title = I18n.tr("litematlist.title.schematic_browser");
        this.fileSelection = new BrowserFileSelection21(this::getListWidget, getDefaultDirectory());
    }

    @Override
    public String getBrowserContext() {
        return "litematlist_schematic_browser";
    }

    @Override
    public Path getDefaultDirectory() {
        return Minecraft.getInstance().gameDirectory.toPath().resolve("schematics");
    }

    @Override
    public void initGui() {
        super.initGui();
        BrowserFileSelection21.fixListBottomPadding(getListWidget());

        int buttonY = this.height - 38;
        int buttonGap = 10;
        this.renameWidth = Math.max(60, Math.min(100, (this.width - 40 - buttonGap * 3) / 4));
        this.deleteWidth = this.renameWidth;
        int totalWidth = this.renameWidth * 4 + buttonGap * 3;
        int startX = Math.max(8, (this.width - totalWidth) / 2);
        int renameX = startX + this.renameWidth + buttonGap;
        this.renameX = renameX;
        this.deleteX = startX + (this.renameWidth + buttonGap) * 2;
        int backX = startX + (this.renameWidth + buttonGap) * 3;

        // 「选择此原理图」按钮
        ButtonGeneric selectBtn = new ButtonGeneric(startX, buttonY, this.renameWidth, 20, I18n.tr("litematlist.button.select_schematic"));
        selectBtn.setRenderDefaultBackground(true);
        this.addButton(selectBtn, (IButtonActionListener) (b, mb) -> selectSchematic());

        // 「重命名」：未选中文件时显示为灰色（仍可点击，点击时再校验选区）
        this.renameLabel = I18n.tr("litematlist.button.rename");
        this.renameBtn = new ButtonGeneric(renameX, buttonY, this.renameWidth, 20, "§8" + this.renameLabel);
        this.renameBtn.setRenderDefaultBackground(true);
        this.addButton(this.renameBtn, (IButtonActionListener) (b, mb) -> renameSelected());

        // 「删除」：复选框勾选或左键选中的文件，删除前弹窗确认
        this.deleteLabel = I18n.tr("litematlist.button.delete");
        this.deleteBtn = new ButtonGeneric(this.deleteX, buttonY, this.deleteWidth, 20, "§8" + this.deleteLabel);
        this.deleteBtn.setRenderDefaultBackground(true);
        this.addButton(this.deleteBtn, (IButtonActionListener) (b, mb) -> this.fileSelection.beginDelete());

        // 「返回」按钮
        ButtonGeneric backBtn = new ButtonGeneric(backX, buttonY, this.renameWidth, 20, I18n.tr("litematlist.button.back"));
        backBtn.setRenderDefaultBackground(true);
        this.addButton(backBtn, (IButtonActionListener) (b, mb) ->
                Minecraft.getInstance().setScreenAndShow(parent));
    }

    /** 当前选中的原理图文件 */
    private DirectoryEntry getSelectedFileEntry() {
        WidgetSchematicBrowser widget = getListWidget();
        if (widget == null) return null;
        DirectoryEntry entry = widget.getLastSelectedEntry();
        if (entry == null || entry.getType() != DirectoryEntryType.FILE) return null;
        return entry;
    }

    /** 重命名选中的原理图文件（保留扩展名） */
    private void renameSelected() {
        DirectoryEntry entry = getSelectedFileEntry();
        if (entry == null) return;
        Path oldPath = entry.getFullPath();
        String oldFileName = oldPath.getFileName().toString();
        int dot = oldFileName.lastIndexOf('.');
        String oldBaseName = dot > 0 ? oldFileName.substring(0, dot) : oldFileName;
        Minecraft.getInstance().setScreenAndShow(new RenameScreen(this, oldBaseName, newName -> {
            String finalName = buildRenamedFileName(oldFileName, newName);
            try {
                java.nio.file.Files.move(oldPath, oldPath.resolveSibling(finalName));
                MaterialListScreen.onLocalFileRenamed(oldPath, oldPath.resolveSibling(finalName));
                LitematListMod.LOGGER.info("[SchematicBrowserScreen] 已重命名: {} -> {}", oldPath, finalName);
            } catch (Exception e) {
                LitematListMod.LOGGER.warn("[SchematicBrowserScreen] 重命名失败: {} -> {}", oldPath, finalName, e);
            }
        }));
    }

    /** 保留原扩展名，并替换 Windows 非法文件名字符 */
    private static String buildRenamedFileName(String oldFileName, String newName) {
        String cleaned = newName.trim().replaceAll("[\\\\/:*?\"<>|]", "_");
        int dot = oldFileName.lastIndexOf('.');
        String ext = dot > 0 ? oldFileName.substring(dot) : "";
        if (!ext.isEmpty() && !cleaned.toLowerCase().endsWith(ext.toLowerCase())) {
            cleaned += ext;
        }
        return cleaned;
    }

    private void updateRenameButtonState() {
        if (this.renameBtn == null) return;
        boolean available = getSelectedFileEntry() != null;
        this.renameBtn.setEnabled(available);
        this.renameBtn.setDisplayString(available ? this.renameLabel : "§8" + this.renameLabel);
    }

    private boolean isRenameButtonHovered(int mouseX, int mouseY) {
        int y = this.height - 38;
        return mouseX >= this.renameX && mouseX <= this.renameX + this.renameWidth
                && mouseY >= y && mouseY <= y + 20;
    }

    private boolean isDeleteButtonHovered(int mouseX, int mouseY) {
        int y = this.height - 38;
        return mouseX >= this.deleteX && mouseX <= this.deleteX + this.deleteWidth
                && mouseY >= y && mouseY <= y + 20;
    }

    private void updateDeleteButtonState() {
        if (this.deleteBtn == null) return;
        boolean available = this.fileSelection.hasSelectedFiles();
        this.deleteBtn.setEnabled(available);
        this.deleteBtn.setDisplayString(available ? this.deleteLabel : "§8" + this.deleteLabel);
    }

    @Override
    public boolean onMouseClicked(MouseButtonEvent event, boolean isDrag) {
        if (this.fileSelection.onMouseClicked(event.x(), event.y(), event.button())) {
            return true;
        }
        if (event.button() == 0 && isDeleteButtonHovered((int) event.x(), (int) event.y())
                && this.fileSelection.hasSelectedFiles()) {
            this.fileSelection.beginDelete();
            return true;
        }
        if (event.button() == 0 && isRenameButtonHovered((int) event.x(), (int) event.y())
                && getSelectedFileEntry() != null) {
            renameSelected();
            return true;
        }
        return super.onMouseClicked(event, isDrag);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (this.fileSelection.onMouseReleased(event.x(), event.y(), event.button())) {
            return true;
        }
        return super.mouseReleased(event);
    }

    private void selectSchematic() {
        WidgetSchematicBrowser widget = getListWidget();
        if (widget == null) return;

        DirectoryEntry entry = widget.getLastSelectedEntry();
        if (entry != null && entry.getType() == DirectoryEntryType.FILE) {
            String name = entry.getDisplayName();
            // 去掉 .litematic 后缀
            if (name.endsWith(".litematic")) {
                name = name.substring(0, name.length() - ".litematic".length());
            }
            Path path = entry.getFullPath();
            MaterialListScreen.addEntry(name, path);
            LitematListMod.LOGGER.info("已添加原理图: {} ({})", name, path);
            Minecraft.getInstance().setScreenAndShow(new MaterialListScreen());
        }
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (this.fileSelection.onKeyPressed(event.key())) {
            return true;
        }
        if (event.key() == 256) { // ESC
            // 优先让文件浏览器处理：搜索框开启时 ESC 先关闭搜索，而非退出本界面
            WidgetSchematicBrowser widget = getListWidget();
            if (widget != null && widget.onKeyTyped(event)) {
                return true;
            }
            // 搜索框未消费 ESC → 返回上一级菜单
            Minecraft.getInstance().setScreenAndShow(parent);
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor gfx, int mouseX, int mouseY, float partialTicks) {
        GuiContext ctx = GuiContext.fromGuiGraphics(gfx);
        this.extractBackground(gfx, mouseX, mouseY, partialTicks);
        try {
            super.extractRenderState(gfx, mouseX, mouseY, partialTicks);
        } catch (Exception e) {
            LitematListMod.LOGGER.warn("[SchematicBrowserScreen] SchematicPreview 渲染预览时出错，已跳过: {}", e.getMessage());
        }
        // 选中文件后才允许重命名
        updateRenameButtonState();
        updateDeleteButtonState();
        this.fileSelection.render(ctx, mouseX, mouseY);
    }
}
//#elseif MC == 260200
package com.litematlist.gui;

import com.litematlist.I18n;
import com.litematlist.LitematListMod;
import fi.dy.masa.litematica.gui.GuiSchematicBrowserBase;
import fi.dy.masa.litematica.gui.widgets.WidgetSchematicBrowser;
import fi.dy.masa.malilib.gui.GuiBase;
import fi.dy.masa.malilib.gui.button.ButtonGeneric;
import fi.dy.masa.malilib.gui.button.IButtonActionListener;
import fi.dy.masa.malilib.gui.widgets.WidgetFileBrowserBase;
import fi.dy.masa.malilib.gui.widgets.WidgetFileBrowserBase.DirectoryEntry;
import fi.dy.masa.malilib.gui.widgets.WidgetFileBrowserBase.DirectoryEntryType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import fi.dy.masa.malilib.render.GuiContext;

import java.nio.file.Path;

/**
 * 原理图文件浏览器 —— 继承 Litematica 的 GuiSchematicBrowserBase，
 * 复用 Litematica 原生文件浏览器界面（含三个方形图标按钮），
 * 并自动兼容 SchematicPreview 模组的预览注入。
 */
public class SchematicBrowserScreen extends GuiSchematicBrowserBase {

    private final GuiBase parent;
    private ButtonGeneric renameBtn;
    private String renameLabel = "";
    private final BrowserFileSelection21 fileSelection;
    private ButtonGeneric deleteBtn;
    private String deleteLabel = "";
    private int deleteX;
    private int deleteWidth;
    private int renameWidth;
    private int renameX;

    public SchematicBrowserScreen(GuiBase parent) {
        super(10, 20);
        this.parent = parent;
        this.title = I18n.tr("litematlist.title.schematic_browser");
        this.fileSelection = new BrowserFileSelection21(this::getListWidget, getDefaultDirectory());
    }

    @Override
    public String getBrowserContext() {
        return "litematlist_schematic_browser";
    }

    @Override
    public Path getDefaultDirectory() {
        return Minecraft.getInstance().gameDirectory.toPath().resolve("schematics");
    }

    @Override
    public void initGui() {
        super.initGui();
        BrowserFileSelection21.fixListBottomPadding(getListWidget());

        int buttonY = this.height - 38;
        int buttonGap = 10;
        this.renameWidth = Math.max(60, Math.min(100, (this.width - 40 - buttonGap * 3) / 4));
        this.deleteWidth = this.renameWidth;
        int totalWidth = this.renameWidth * 4 + buttonGap * 3;
        int startX = Math.max(8, (this.width - totalWidth) / 2);
        int renameX = startX + this.renameWidth + buttonGap;
        this.renameX = renameX;
        this.deleteX = startX + (this.renameWidth + buttonGap) * 2;
        int backX = startX + (this.renameWidth + buttonGap) * 3;

        // 「选择此原理图」按钮
        ButtonGeneric selectBtn = new ButtonGeneric(startX, buttonY, this.renameWidth, 20, I18n.tr("litematlist.button.select_schematic"));
        selectBtn.setRenderDefaultBackground(true);
        this.addButton(selectBtn, (IButtonActionListener) (b, mb) -> selectSchematic());

        // 「重命名」：未选中文件时显示为灰色（仍可点击，点击时再校验选区）
        this.renameLabel = I18n.tr("litematlist.button.rename");
        this.renameBtn = new ButtonGeneric(renameX, buttonY, this.renameWidth, 20, "§8" + this.renameLabel);
        this.renameBtn.setRenderDefaultBackground(true);
        this.addButton(this.renameBtn, (IButtonActionListener) (b, mb) -> renameSelected());

        // 「删除」：复选框勾选或左键选中的文件，删除前弹窗确认
        this.deleteLabel = I18n.tr("litematlist.button.delete");
        this.deleteBtn = new ButtonGeneric(this.deleteX, buttonY, this.deleteWidth, 20, "§8" + this.deleteLabel);
        this.deleteBtn.setRenderDefaultBackground(true);
        this.addButton(this.deleteBtn, (IButtonActionListener) (b, mb) -> this.fileSelection.beginDelete());

        // 「返回」按钮
        ButtonGeneric backBtn = new ButtonGeneric(backX, buttonY, this.renameWidth, 20, I18n.tr("litematlist.button.back"));
        backBtn.setRenderDefaultBackground(true);
        this.addButton(backBtn, (IButtonActionListener) (b, mb) ->
                Minecraft.getInstance().setScreenAndShow(parent));
    }

    /** 当前选中的原理图文件 */
    private DirectoryEntry getSelectedFileEntry() {
        WidgetSchematicBrowser widget = getListWidget();
        if (widget == null) return null;
        DirectoryEntry entry = widget.getLastSelectedEntry();
        if (entry == null || entry.getType() != DirectoryEntryType.FILE) return null;
        return entry;
    }

    /** 重命名选中的原理图文件（保留扩展名） */
    private void renameSelected() {
        DirectoryEntry entry = getSelectedFileEntry();
        if (entry == null) return;
        Path oldPath = entry.getFullPath();
        String oldFileName = oldPath.getFileName().toString();
        int dot = oldFileName.lastIndexOf('.');
        String oldBaseName = dot > 0 ? oldFileName.substring(0, dot) : oldFileName;
        Minecraft.getInstance().setScreenAndShow(new RenameScreen(this, oldBaseName, newName -> {
            String finalName = buildRenamedFileName(oldFileName, newName);
            try {
                java.nio.file.Files.move(oldPath, oldPath.resolveSibling(finalName));
                MaterialListScreen.onLocalFileRenamed(oldPath, oldPath.resolveSibling(finalName));
                LitematListMod.LOGGER.info("[SchematicBrowserScreen] 已重命名: {} -> {}", oldPath, finalName);
            } catch (Exception e) {
                LitematListMod.LOGGER.warn("[SchematicBrowserScreen] 重命名失败: {} -> {}", oldPath, finalName, e);
            }
        }));
    }

    /** 保留原扩展名，并替换 Windows 非法文件名字符 */
    private static String buildRenamedFileName(String oldFileName, String newName) {
        String cleaned = newName.trim().replaceAll("[\\\\/:*?\"<>|]", "_");
        int dot = oldFileName.lastIndexOf('.');
        String ext = dot > 0 ? oldFileName.substring(dot) : "";
        if (!ext.isEmpty() && !cleaned.toLowerCase().endsWith(ext.toLowerCase())) {
            cleaned += ext;
        }
        return cleaned;
    }

    private void updateRenameButtonState() {
        if (this.renameBtn == null) return;
        boolean available = getSelectedFileEntry() != null;
        this.renameBtn.setEnabled(available);
        this.renameBtn.setDisplayString(available ? this.renameLabel : "§8" + this.renameLabel);
    }

    private boolean isRenameButtonHovered(int mouseX, int mouseY) {
        int y = this.height - 38;
        return mouseX >= this.renameX && mouseX <= this.renameX + this.renameWidth
                && mouseY >= y && mouseY <= y + 20;
    }

    private boolean isDeleteButtonHovered(int mouseX, int mouseY) {
        int y = this.height - 38;
        return mouseX >= this.deleteX && mouseX <= this.deleteX + this.deleteWidth
                && mouseY >= y && mouseY <= y + 20;
    }

    private void updateDeleteButtonState() {
        if (this.deleteBtn == null) return;
        boolean available = this.fileSelection.hasSelectedFiles();
        this.deleteBtn.setEnabled(available);
        this.deleteBtn.setDisplayString(available ? this.deleteLabel : "§8" + this.deleteLabel);
    }

    @Override
    public boolean onMouseClicked(MouseButtonEvent event, boolean isDrag) {
        if (this.fileSelection.onMouseClicked(event.x(), event.y(), event.button())) {
            return true;
        }
        if (event.button() == 0 && isDeleteButtonHovered((int) event.x(), (int) event.y())
                && this.fileSelection.hasSelectedFiles()) {
            this.fileSelection.beginDelete();
            return true;
        }
        if (event.button() == 0 && isRenameButtonHovered((int) event.x(), (int) event.y())
                && getSelectedFileEntry() != null) {
            renameSelected();
            return true;
        }
        return super.onMouseClicked(event, isDrag);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (this.fileSelection.onMouseReleased(event.x(), event.y(), event.button())) {
            return true;
        }
        return super.mouseReleased(event);
    }

    private void selectSchematic() {
        WidgetSchematicBrowser widget = getListWidget();
        if (widget == null) return;

        DirectoryEntry entry = widget.getLastSelectedEntry();
        if (entry != null && entry.getType() == DirectoryEntryType.FILE) {
            String name = entry.getDisplayName();
            // 去掉 .litematic 后缀
            if (name.endsWith(".litematic")) {
                name = name.substring(0, name.length() - ".litematic".length());
            }
            Path path = entry.getFullPath();
            MaterialListScreen.addEntry(name, path);
            LitematListMod.LOGGER.info("已添加原理图: {} ({})", name, path);
            Minecraft.getInstance().setScreenAndShow(new MaterialListScreen());
        }
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (this.fileSelection.onKeyPressed(event.key())) {
            return true;
        }
        if (event.key() == 256) { // ESC
            // 优先让文件浏览器处理：搜索框开启时 ESC 先关闭搜索，而非退出本界面
            WidgetSchematicBrowser widget = getListWidget();
            if (widget != null && widget.onKeyTyped(event)) {
                return true;
            }
            // 搜索框未消费 ESC → 返回上一级菜单
            Minecraft.getInstance().setScreenAndShow(parent);
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor gfx, int mouseX, int mouseY, float partialTicks) {
        GuiContext ctx = GuiContext.fromGuiGraphics(gfx);
        this.extractBackground(gfx, mouseX, mouseY, partialTicks);
        try {
            super.extractRenderState(gfx, mouseX, mouseY, partialTicks);
        } catch (Exception e) {
            LitematListMod.LOGGER.warn("[SchematicBrowserScreen] SchematicPreview 渲染预览时出错，已跳过: {}", e.getMessage());
        }
        // 选中文件后才允许重命名
        updateRenameButtonState();
        updateDeleteButtonState();
        this.fileSelection.render(ctx, mouseX, mouseY);
    }
}
//#else
package com.litematlist.gui;

import com.litematlist.I18n;
import com.litematlist.LitematListMod;
import fi.dy.masa.litematica.gui.GuiSchematicBrowserBase;
import fi.dy.masa.litematica.gui.widgets.WidgetSchematicBrowser;
import fi.dy.masa.malilib.gui.GuiBase;
import fi.dy.masa.malilib.gui.button.ButtonGeneric;
import fi.dy.masa.malilib.gui.button.IButtonActionListener;
import fi.dy.masa.malilib.gui.widgets.WidgetFileBrowserBase;
import fi.dy.masa.malilib.gui.widgets.WidgetFileBrowserBase.DirectoryEntry;
import fi.dy.masa.malilib.gui.widgets.WidgetFileBrowserBase.DirectoryEntryType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import fi.dy.masa.malilib.render.GuiContext;

import java.nio.file.Path;

/**
 * 原理图文件浏览器 —— 继承 Litematica 的 GuiSchematicBrowserBase，
 * 复用 Litematica 原生文件浏览器界面（含三个方形图标按钮），
 * 并自动兼容 SchematicPreview 模组的预览注入。
 */
public class SchematicBrowserScreen extends GuiSchematicBrowserBase {

    private final GuiBase parent;
    private ButtonGeneric renameBtn;
    private String renameLabel = "";
    private final BrowserFileSelection21 fileSelection;
    private ButtonGeneric deleteBtn;
    private String deleteLabel = "";
    private int deleteX;
    private int deleteWidth;
    private int renameWidth;
    private int renameX;

    public SchematicBrowserScreen(GuiBase parent) {
        super(10, 20);
        this.parent = parent;
        this.title = I18n.tr("litematlist.title.schematic_browser");
        this.fileSelection = new BrowserFileSelection21(this::getListWidget, getDefaultDirectory());
    }

    @Override
    public String getBrowserContext() {
        return "litematlist_schematic_browser";
    }

    @Override
    public Path getDefaultDirectory() {
        return Minecraft.getInstance().gameDirectory.toPath().resolve("schematics");
    }

    @Override
    public void initGui() {
        super.initGui();
        BrowserFileSelection21.fixListBottomPadding(getListWidget());

        int buttonY = this.height - 38;
        int buttonGap = 10;
        this.renameWidth = Math.max(60, Math.min(100, (this.width - 40 - buttonGap * 3) / 4));
        this.deleteWidth = this.renameWidth;
        int totalWidth = this.renameWidth * 4 + buttonGap * 3;
        int startX = Math.max(8, (this.width - totalWidth) / 2);
        this.renameX = startX + this.renameWidth + buttonGap;
        this.deleteX = startX + (this.renameWidth + buttonGap) * 2;
        int backX = startX + (this.renameWidth + buttonGap) * 3;

        // 「选择此原理图」按钮
        ButtonGeneric selectBtn = new ButtonGeneric(startX, buttonY, this.renameWidth, 20, I18n.tr("litematlist.button.select_schematic"));
        selectBtn.setRenderDefaultBackground(true);
        this.addButton(selectBtn, (IButtonActionListener) (b, mb) -> selectSchematic());

        // 「重命名」：未选中文件时显示为灰色（仍可点击，点击时再校验选区）
        this.renameLabel = I18n.tr("litematlist.button.rename");
        this.renameBtn = new ButtonGeneric(this.renameX, buttonY, this.renameWidth, 20, "§8" + this.renameLabel);
        this.renameBtn.setRenderDefaultBackground(true);
        this.addButton(this.renameBtn, (IButtonActionListener) (b, mb) -> renameSelected());

        // 「删除」：复选框勾选或左键选中的文件，删除前弹窗确认
        this.deleteLabel = I18n.tr("litematlist.button.delete");
        this.deleteBtn = new ButtonGeneric(this.deleteX, buttonY, this.deleteWidth, 20, "§8" + this.deleteLabel);
        this.deleteBtn.setRenderDefaultBackground(true);
        this.addButton(this.deleteBtn, (IButtonActionListener) (b, mb) -> this.fileSelection.beginDelete());

        // 「返回」按钮
        ButtonGeneric backBtn = new ButtonGeneric(backX, buttonY, this.renameWidth, 20, I18n.tr("litematlist.button.back"));
        backBtn.setRenderDefaultBackground(true);
        this.addButton(backBtn, (IButtonActionListener) (b, mb) ->
                Minecraft.getInstance().setScreenAndShow(parent));
    }

    /** 当前选中的原理图文件 */
    private DirectoryEntry getSelectedFileEntry() {
        WidgetSchematicBrowser widget = getListWidget();
        if (widget == null) return null;
        DirectoryEntry entry = widget.getLastSelectedEntry();
        if (entry == null || entry.getType() != DirectoryEntryType.FILE) return null;
        return entry;
    }

    /** 重命名选中的原理图文件（保留扩展名） */
    private void renameSelected() {
        DirectoryEntry entry = getSelectedFileEntry();
        if (entry == null) return;
        Path oldPath = entry.getFullPath();
        String oldFileName = oldPath.getFileName().toString();
        int dot = oldFileName.lastIndexOf('.');
        String oldBaseName = dot > 0 ? oldFileName.substring(0, dot) : oldFileName;
        Minecraft.getInstance().setScreenAndShow(new RenameScreen(this, oldBaseName, newName -> {
            String finalName = buildRenamedFileName(oldFileName, newName);
            try {
                java.nio.file.Files.move(oldPath, oldPath.resolveSibling(finalName));
                MaterialListScreen.onLocalFileRenamed(oldPath, oldPath.resolveSibling(finalName));
                LitematListMod.LOGGER.info("[SchematicBrowserScreen] 已重命名: {} -> {}", oldPath, finalName);
            } catch (Exception e) {
                LitematListMod.LOGGER.warn("[SchematicBrowserScreen] 重命名失败: {} -> {}", oldPath, finalName, e);
            }
        }));
    }

    /** 保留原扩展名，并替换 Windows 非法文件名字符 */
    private static String buildRenamedFileName(String oldFileName, String newName) {
        String cleaned = newName.trim().replaceAll("[\\\\/:*?\"<>|]", "_");
        int dot = oldFileName.lastIndexOf('.');
        String ext = dot > 0 ? oldFileName.substring(dot) : "";
        if (!ext.isEmpty() && !cleaned.toLowerCase().endsWith(ext.toLowerCase())) {
            cleaned += ext;
        }
        return cleaned;
    }

    private void updateRenameButtonState() {
        if (this.renameBtn == null) return;
        boolean available = getSelectedFileEntry() != null;
        this.renameBtn.setEnabled(available);
        this.renameBtn.setDisplayString(available ? this.renameLabel : "§8" + this.renameLabel);
    }

    private boolean isRenameButtonHovered(int mouseX, int mouseY) {
        int y = this.height - 38;
        return mouseX >= this.renameX && mouseX <= this.renameX + this.renameWidth
                && mouseY >= y && mouseY <= y + 20;
    }

    private boolean isDeleteButtonHovered(int mouseX, int mouseY) {
        int y = this.height - 38;
        return mouseX >= this.deleteX && mouseX <= this.deleteX + this.deleteWidth
                && mouseY >= y && mouseY <= y + 20;
    }

    private void updateDeleteButtonState() {
        if (this.deleteBtn == null) return;
        boolean available = this.fileSelection.hasSelectedFiles();
        this.deleteBtn.setEnabled(available);
        this.deleteBtn.setDisplayString(available ? this.deleteLabel : "§8" + this.deleteLabel);
    }

    @Override
    public boolean onMouseClicked(MouseButtonEvent event, boolean isDrag) {
        int normalizedButton = event.button() == 1 ? 0 : event.button();
        if (this.fileSelection.onMouseClicked(event.x(), event.y(), normalizedButton)) {
            return true;
        }
        if (event.button() == 1 && isDeleteButtonHovered((int) event.x(), (int) event.y())
                && this.fileSelection.hasSelectedFiles()) {
            this.fileSelection.beginDelete();
            return true;
        }
        if (event.button() == 1 && isRenameButtonHovered((int) event.x(), (int) event.y())
                && getSelectedFileEntry() != null) {
            renameSelected();
            return true;
        }
        return super.onMouseClicked(event, isDrag);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        int normalizedButton = event.button() == 1 ? 0 : event.button();
        if (this.fileSelection.onMouseReleased(event.x(), event.y(), normalizedButton)) {
            return true;
        }
        return super.mouseReleased(event);
    }

    private void selectSchematic() {
        WidgetSchematicBrowser widget = getListWidget();
        if (widget == null) return;

        DirectoryEntry entry = widget.getLastSelectedEntry();
        if (entry != null && entry.getType() == DirectoryEntryType.FILE) {
            String name = entry.getDisplayName();
            // 去掉 .litematic 后缀
            if (name.endsWith(".litematic")) {
                name = name.substring(0, name.length() - ".litematic".length());
            }
            Path path = entry.getFullPath();
            MaterialListScreen.addEntry(name, path);
            LitematListMod.LOGGER.info("已添加原理图: {} ({})", name, path);
            Minecraft.getInstance().setScreenAndShow(new MaterialListScreen());
        }
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        int normalizedKey = event.key() == 41 ? 256 : event.key();
        if (this.fileSelection.onKeyPressed(normalizedKey)) {
            return true;
        }
        if (event.key() == 41) { // ESC（26.3 SDL scancode）
            // 优先让文件浏览器处理：搜索框开启时 ESC 先关闭搜索，而非退出本界面
            WidgetSchematicBrowser widget = getListWidget();
            if (widget != null && widget.onKeyTyped(event)) {
                return true;
            }
            // 搜索框未消费 ESC → 返回上一级菜单
            Minecraft.getInstance().setScreenAndShow(parent);
            return true;
        }
        return super.keyPressed(event);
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
        try {
//#if MC == 260400
            super.extractRenderState(gfx);
//#else
            super.extractRenderState(gfx, mouseX, mouseY, partialTicks);
//#endif
        } catch (Exception e) {
            LitematListMod.LOGGER.warn("[SchematicBrowserScreen] SchematicPreview 渲染预览时出错，已跳过: {}", e.getMessage());
        }
        // 选中文件后才允许重命名
        updateRenameButtonState();
        updateDeleteButtonState();
        this.fileSelection.render(ctx, mouseX, mouseY);
    }
}
//#endif
