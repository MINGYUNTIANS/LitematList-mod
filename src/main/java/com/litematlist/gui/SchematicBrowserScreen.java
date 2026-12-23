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
import net.minecraft.client.MinecraftClient;
//#if MC == 12111
//$$import net.minecraft.client.input.KeyInput;
//#endif
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
import net.minecraft.client.gui.DrawContext;
//#endif
//#if MC == 12110 || MC == 12111
import net.minecraft.client.gui.Click;
//#endif
//#if MC == 12110
import net.minecraft.client.input.KeyInput;
//#endif

//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12108 || MC == 12110 || MC == 12111
import java.nio.file.Path;
//#elseif MC == 12101 || MC == 12104
//$$import java.io.File;
//#endif
//#if MC == 11701 || MC == 11904
//$$import net.minecraft.client.util.math.MatrixStack;
//#endif

/**
 * 原理图文件浏览器 —— 继承 Litematica 的 GuiSchematicBrowserBase，
 * 复用 Litematica 原生文件浏览器界面（含三个方形图标按钮），
 * 并自动兼容 SchematicPreview 模组的预览注入。
 */
public class SchematicBrowserScreen extends GuiSchematicBrowserBase {

    private final GuiBase parent;
    private ButtonGeneric renameBtn;
    private final BrowserFileSelection21 fileSelection;
    private ButtonGeneric deleteBtn;
    private String deleteLabel = "";
    private int deleteX;
    private int deleteWidth;
    private String renameLabel = "";
    private int renameX;
    private int renameWidth;

    public SchematicBrowserScreen(GuiBase parent) {
        super(10, 20);
        this.parent = parent;
        this.title = I18n.tr("litematlist.title.schematic_browser");
//#if MC == 12108 || MC == 12110 || MC == 12111
        this.fileSelection = new BrowserFileSelection21(this::getListWidget, getDefaultDirectory());
//#else
//$$        this.fileSelection = new BrowserFileSelection21(this::getListWidget, getDefaultDirectory().toPath());
//#endif
    }

    @Override
    public String getBrowserContext() {
        return "litematlist_schematic_browser";
    }

    @Override
//#if MC == 12108 || MC == 12110 || MC == 12111
    public Path getDefaultDirectory() {
//#elseif MC == 11701 || MC == 11904 || MC == 12001
//$$    public java.io.File getDefaultDirectory() {
//#elseif MC == 12101 || MC == 12104
//$$    public File getDefaultDirectory() {
//#endif
//#if MC == 12108 || MC == 12110 || MC == 12111
        return MinecraftClient.getInstance().runDirectory.toPath().resolve("schematics");
//#elseif MC == 11701 || MC == 11904 || MC == 12001
//$$        return new java.io.File(MinecraftClient.getInstance().runDirectory, "schematics");
//#elseif MC == 12101 || MC == 12104
//$$        return new File(MinecraftClient.getInstance().runDirectory, "schematics");
//#endif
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
                MinecraftClient.getInstance().setScreen(parent));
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
//#if MC == 12108 || MC == 12110 || MC == 12111
        Path oldPath = entry.getFullPath();
//#elseif MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104
//$$        java.nio.file.Path oldPath = entry.getFullPath().toPath();
//#endif
        String oldFileName = oldPath.getFileName().toString();
        int dot = oldFileName.lastIndexOf('.');
        String oldBaseName = dot > 0 ? oldFileName.substring(0, dot) : oldFileName;
        MinecraftClient.getInstance().setScreen(new RenameScreen(this, oldBaseName, newName -> {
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

    /** 更新重命名按钮外观：无选区时灰色文本，但保持可点击 */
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
//#if MC == 12110 || MC == 12111
    public boolean onMouseClicked(Click click, boolean doubleClick) {
        if (this.fileSelection.onMouseClicked(click.x(), click.y(), click.button())) {
            return true;
        }
        if (click.getKeycode() == 0 && isDeleteButtonHovered((int) click.x(), (int) click.y())
                && this.fileSelection.hasSelectedFiles()) {
            this.fileSelection.beginDelete();
            return true;
        }
        if (click.getKeycode() == 0 && isRenameButtonHovered((int) click.x(), (int) click.y())
                && getSelectedFileEntry() != null) {
            renameSelected();
            return true;
        }
        return super.onMouseClicked(click, doubleClick);
    }
//#elseif MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108
//$$    public boolean onMouseClicked(int mouseX, int mouseY, int mouseButton) {
//$$        if (this.fileSelection.onMouseClicked(mouseX, mouseY, mouseButton)) {
//$$            return true;
//$$        }
//$$        if (mouseButton == 0 && isDeleteButtonHovered(mouseX, mouseY)
//$$                && this.fileSelection.hasSelectedFiles()) {
//$$            this.fileSelection.beginDelete();
//$$            return true;
//$$        }
//$$        if (mouseButton == 0 && isRenameButtonHovered(mouseX, mouseY)
//$$                && getSelectedFileEntry() != null) {
//$$            renameSelected();
//$$            return true;
//$$        }
//$$        return super.onMouseClicked(mouseX, mouseY, mouseButton);
//$$    }
//#endif

    private void selectSchematic() {
        WidgetSchematicBrowser widget = getListWidget();
        if (widget == null) return;

        DirectoryEntry entry = widget.getLastSelectedEntry();
        if (entry != null && entry.getType() == DirectoryEntryType.FILE) {
            String name = entry.getDisplayName();
            // 去掉原理图扩展名（.litematic / .schematic / .schem / .nbt）
            String lowerName = name.toLowerCase();
            for (String ext : new String[]{".litematic", ".schematic", ".schem", ".nbt"}) {
                if (lowerName.endsWith(ext)) {
                    name = name.substring(0, name.length() - ext.length());
                    break;
                }
            }
//#if MC == 12108 || MC == 12110 || MC == 12111
            Path path = entry.getFullPath();
//#elseif MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104
//$$            java.io.File pathFile = entry.getFullPath();
//#endif
//#if MC == 12108 || MC == 12110 || MC == 12111
            MaterialListScreen.addEntry(name, path);
//#elseif MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104
//$$            MaterialListScreen.addEntry(name, pathFile.toPath());
//#endif
//#if MC == 12108 || MC == 12110 || MC == 12111
            LitematListMod.LOGGER.info("已添加原理图: {} ({})", name, path);
//#elseif MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104
//$$            LitematListMod.LOGGER.info("已添加原理图: {} ({})", name, pathFile);
//#endif
            MinecraftClient.getInstance().setScreen(new MaterialListScreen());
        }
    }

    @Override
//#if MC == 12110 || MC == 12111
    public boolean keyPressed(KeyInput keyInput) {
//#elseif MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108
//$$    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
//#endif
        if (this.fileSelection.onKeyPressed(
//#if MC == 12110 || MC == 12111
                keyInput.key()
//#else
//$$                keyCode
//#endif
        )) {
            return true;
        }
//#if MC == 12110 || MC == 12111
        if (keyInput.key() == 256) { // ESC
//#elseif MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108
//$$        if (keyCode == 256) { // ESC
//#endif
            // 优先让文件浏览器处理：搜索框开启时 ESC 先关闭搜索，而非退出本界面
            WidgetSchematicBrowser widget = getListWidget();
//#if MC == 12110 || MC == 12111
            if (widget != null && widget.onKeyTyped(keyInput)) {
//#elseif MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108
//$$            if (widget != null && widget.onKeyTyped(keyCode, scanCode, modifiers)) {
//#endif
                return true;
            }
            // 搜索框未消费 ESC → 返回上一级菜单
            MinecraftClient.getInstance().setScreen(parent);
            return true;
        }
//#if MC == 12110 || MC == 12111
        return super.keyPressed(keyInput);
//#elseif MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108
//$$        return super.keyPressed(keyCode, scanCode, modifiers);
//#endif
    }

//#if MC == 12110 || MC == 12111
    @Override
    public boolean mouseReleased(Click click) {
        if (this.fileSelection.onMouseReleased(click.x(), click.y(), click.button())) {
            return true;
        }
        return super.mouseReleased(click);
    }
//#elseif MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108
//$$    @Override
//$$    public boolean mouseReleased(double mouseX, double mouseY, int mouseButton) {
//$$        if (this.fileSelection.onMouseReleased(mouseX, mouseY, mouseButton)) {
//$$            return true;
//$$        }
//$$        return super.mouseReleased(mouseX, mouseY, mouseButton);
//$$    }
//#endif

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
        try {
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
            super.render(drawContext, mouseX, mouseY, partialTicks);
//#elseif MC == 11701 || MC == 11904
//$$            super.render(matrices, mouseX, mouseY, partialTicks);
//#endif
        } catch (Exception e) {
            LitematListMod.LOGGER.warn("[SchematicBrowserScreen] SchematicPreview 渲染预览时出错，已跳过: {}", e.getMessage());
        }
        // 选中文件后才允许重命名
        updateRenameButtonState();
        updateDeleteButtonState();
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
        this.fileSelection.render(drawContext, mouseX, mouseY);
//#elseif MC == 11701 || MC == 11904
//$$        this.fileSelection.render(matrices, mouseX, mouseY);
//#endif
    }
}
//#if MC == 11701 || MC == 11904 || MC == 12001
//$$
//#endif