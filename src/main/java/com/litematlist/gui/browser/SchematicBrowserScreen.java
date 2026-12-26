package com.litematlist.gui.browser;

import com.litematlist.LitematListMod;
import com.litematlist.gui.MaterialListScreen;
import com.litematlist.gui.RenameScreen;
import com.litematlist.util.I18n;
//#if MC < 12001
//$$ import com.mojang.blaze3d.vertex.PoseStack;
//#endif

import fi.dy.masa.litematica.gui.GuiSchematicBrowserBase;
import fi.dy.masa.litematica.gui.widgets.WidgetSchematicBrowser;
import fi.dy.masa.malilib.gui.GuiBase;
import fi.dy.masa.malilib.gui.button.ButtonGeneric;
import fi.dy.masa.malilib.gui.button.IButtonActionListener;
import fi.dy.masa.malilib.gui.widgets.WidgetFileBrowserBase.DirectoryEntry;
import fi.dy.masa.malilib.gui.widgets.WidgetFileBrowserBase.DirectoryEntryType;
//#if MC >= 260102
//$$ import fi.dy.masa.malilib.render.GuiContext;
//#endif

import net.minecraft.client.Minecraft;
//#if MC >= 12001 && MC < 260102
import net.minecraft.client.gui.GuiGraphics;
//#endif
//#if MC < 12110
//$$
//#endif
//#if MC < 12108
//$$ import java.io.File;
//#elseif MC >= 260102
//$$ import net.minecraft.client.gui.GuiGraphicsExtractor;
//#endif
//#if MC >= 12110
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;

//#endif
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * 原理图文件浏览器 —— 继承 Litematica 的 GuiSchematicBrowserBase，
 * 复用 Litematica 原生文件浏览器界面（含三个方形图标按钮），
 * 并自动兼容 SchematicPreview 模组的预览注入。
 */
public class SchematicBrowserScreen extends GuiSchematicBrowserBase {

    private final GuiBase parent;
    private ButtonGeneric renameBtn;
//#if MC >= 260102
    //$$ private String renameLabel = "";
//#endif
    private final BrowserFileSelection fileSelection;
    private ButtonGeneric deleteBtn;
    private String deleteLabel = "";
    private int deleteX;
    private int deleteWidth;
//#if MC < 260102
    private String renameLabel = "";
//#else
    //$$ private int renameWidth;
//#endif
    private int renameX;
//#if MC < 260102
    private int renameWidth;
//#endif

    public SchematicBrowserScreen(GuiBase parent) {
        super(10, 20);
        this.parent = parent;
        this.title = I18n.tr("litematlist.title.schematic_browser");
//#if MC >= 12108
        this.fileSelection = new BrowserFileSelection(this::getListWidget, getDefaultDirectory());
//#else
        //$$ this.fileSelection =
                //$$ new BrowserFileSelection(this::getListWidget, getDefaultDirectory().toPath());
//#endif
    }

    @Override
    public String getBrowserContext() {
        return "litematlist_schematic_browser";
    }

    @Override
//#if MC >= 12108
    public Path getDefaultDirectory() {
        return Minecraft.getInstance().gameDirectory.toPath().resolve("schematics");
//#else
    //$$ public File getDefaultDirectory() {
        //$$ return new File(Minecraft.getInstance().gameDirectory, "schematics");
//#endif
    }

    @Override
    public void initGui() {
        super.initGui();
        BrowserFileSelection.fixListBottomPadding(getListWidget());

        int buttonY = this.height - 38;
        int buttonGap = 10;
        this.renameWidth = Math.max(60, Math.min(100, (this.width - 40 - buttonGap * 3) / 4));
        this.deleteWidth = this.renameWidth;
        int totalWidth = this.renameWidth * 4 + buttonGap * 3;
        int startX = Math.max(8, (this.width - totalWidth) / 2);
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111 || MC == 260300 || MC == 260400
        this.renameX = startX + this.renameWidth + buttonGap;
//#else
        //$$ int renameX = startX + this.renameWidth + buttonGap;
        //$$ this.renameX = renameX;
//#endif
        this.deleteX = startX + (this.renameWidth + buttonGap) * 2;
        int backX = startX + (this.renameWidth + buttonGap) * 3;

        ButtonGeneric selectBtn =
                new ButtonGeneric(
                        startX,
                        buttonY,
                        this.renameWidth,
                        20,
                        I18n.tr("litematlist.button.select_schematic"));
        selectBtn.setRenderDefaultBackground(true);
        this.addButton(selectBtn, (IButtonActionListener) (b, mb) -> selectSchematic());

        // 「重命名」：未选中文件时显示为灰色（仍可点击，点击时再校验选区）
        this.renameLabel = I18n.tr("litematlist.button.rename");
        this.renameBtn =
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111 || MC == 260300 || MC == 260400
                new ButtonGeneric(
                        this.renameX, buttonY, this.renameWidth, 20, "§8" + this.renameLabel);
//#else
                //$$ new ButtonGeneric(renameX, buttonY, this.renameWidth, 20, "§8" + this.renameLabel);
//#endif
        this.renameBtn.setRenderDefaultBackground(true);
        this.addButton(this.renameBtn, (IButtonActionListener) (b, mb) -> renameSelected());

        // 「删除」：复选框勾选或左键选中的文件，删除前弹窗确认
        this.deleteLabel = I18n.tr("litematlist.button.delete");
        this.deleteBtn =
                new ButtonGeneric(
                        this.deleteX, buttonY, this.deleteWidth, 20, "§8" + this.deleteLabel);
        this.deleteBtn.setRenderDefaultBackground(true);
        this.addButton(
                this.deleteBtn,
                (IButtonActionListener) (b, mb) -> this.fileSelection.beginDelete());

        ButtonGeneric backBtn =
                new ButtonGeneric(
                        backX, buttonY, this.renameWidth, 20, I18n.tr("litematlist.button.back"));
        backBtn.setRenderDefaultBackground(true);
        this.addButton(
                backBtn,
//#if MC < 260102
                (IButtonActionListener) (b, mb) -> Minecraft.getInstance().setScreen(parent));
//#else
                //$$ (IButtonActionListener)
                        //$$ (b, mb) -> Minecraft.getInstance().setScreenAndShow(parent));
//#endif
    }

    private DirectoryEntry getSelectedFileEntry() {
        WidgetSchematicBrowser widget = getListWidget();
        if (widget == null) return null;
        DirectoryEntry entry = widget.getLastSelectedEntry();
        if (entry == null || entry.getType() != DirectoryEntryType.FILE) return null;
        return entry;
    }

    private void renameSelected() {
        DirectoryEntry entry = getSelectedFileEntry();
        if (entry == null) return;
//#if MC >= 12108
        Path oldPath = entry.getFullPath();
//#else
        //$$ Path oldPath = entry.getFullPath().toPath();
//#endif
        String oldFileName = oldPath.getFileName().toString();
        int dot = oldFileName.lastIndexOf('.');
        String oldBaseName = dot > 0 ? oldFileName.substring(0, dot) : oldFileName;
        Minecraft.getInstance()
//#if MC < 260102
                .setScreen(
//#else
                //$$ .setScreenAndShow(
//#endif
                        new RenameScreen(
                                this,
                                oldBaseName,
                                newName -> {
                                    String finalName = buildRenamedFileName(oldFileName, newName);
                                    try {
                                        Files.move(oldPath, oldPath.resolveSibling(finalName));
                                        MaterialListScreen.onLocalFileRenamed(
                                                oldPath, oldPath.resolveSibling(finalName));

                                    } catch (Exception e) {
                                        LitematListMod.LOGGER.warn(
                                                "[SchematicBrowserScreen] 重命名失败: {} -> {}",
                                                oldPath,
                                                finalName,
                                                e);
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

//#if MC < 260102
    /** 更新重命名按钮外观：无选区时灰色文本，但保持可点击 */
//#endif
    private void updateRenameButtonState() {
        if (this.renameBtn == null) return;
        boolean available = getSelectedFileEntry() != null;
        this.renameBtn.setEnabled(available);
        this.renameBtn.setDisplayString(available ? this.renameLabel : "§8" + this.renameLabel);
    }

    private boolean isRenameButtonHovered(int mouseX, int mouseY) {
        int y = this.height - 38;
        return mouseX >= this.renameX
                && mouseX <= this.renameX + this.renameWidth
                && mouseY >= y
                && mouseY <= y + 20;
    }

    private boolean isDeleteButtonHovered(int mouseX, int mouseY) {
        int y = this.height - 38;
        return mouseX >= this.deleteX
                && mouseX <= this.deleteX + this.deleteWidth
                && mouseY >= y
                && mouseY <= y + 20;
    }

    private void updateDeleteButtonState() {
        if (this.deleteBtn == null) return;
        boolean available = this.fileSelection.hasSelectedFiles();
        this.deleteBtn.setEnabled(available);
        this.deleteBtn.setDisplayString(available ? this.deleteLabel : "§8" + this.deleteLabel);
    }

    @Override
//#if MC >= 12110 && MC < 260102
    public boolean onMouseClicked(MouseButtonEvent click, boolean doubleClick) {
        if (this.fileSelection.onMouseClicked(click.x(), click.y(), click.button())) {
//#elseif MC < 12110
    //$$ public boolean onMouseClicked(int mouseX, int mouseY, int mouseButton) {
        //$$ if (this.fileSelection.onMouseClicked(mouseX, mouseY, mouseButton)) {
//#else
    //$$ public boolean onMouseClicked(MouseButtonEvent event, boolean isDrag) {
//#endif
//#if MC >= 260102 && MC < 260300
        //$$ if (this.fileSelection.onMouseClicked(event.x(), event.y(), event.button())) {
//#elseif MC >= 260300
        //$$ int normalizedButton = event.button() == 1 ? 0 : event.button();
        //$$ if (this.fileSelection.onMouseClicked(event.x(), event.y(), normalizedButton)) {
//#endif
            return true;
        }
//#if MC >= 12110 && MC < 260102
        if (click.input() == 0
                && isDeleteButtonHovered((int) click.x(), (int) click.y())
//#elseif MC < 12110
        //$$ if (mouseButton == 0
                //$$ && isDeleteButtonHovered(mouseX, mouseY)
//#elseif MC >= 260102 && MC < 260300
        //$$ if (event.button() == 0
//#else
        //$$ if (event.button() == 1
//#endif
//#if MC >= 260102
                //$$ && isDeleteButtonHovered((int) event.x(), (int) event.y())
//#endif
                && this.fileSelection.hasSelectedFiles()) {
            this.fileSelection.beginDelete();
            return true;
        }
//#if MC >= 12110 && MC < 260102
        if (click.input() == 0
                && isRenameButtonHovered((int) click.x(), (int) click.y())
//#elseif MC < 12110
        //$$ if (mouseButton == 0
                //$$ && isRenameButtonHovered(mouseX, mouseY)
//#elseif MC >= 260102 && MC < 260300
        //$$ if (event.button() == 0
//#else
        //$$ if (event.button() == 1
//#endif
//#if MC >= 260102
                //$$ && isRenameButtonHovered((int) event.x(), (int) event.y())
//#endif
                && getSelectedFileEntry() != null) {
            renameSelected();
            return true;
        }
//#if MC >= 12110 && MC < 260102
        return super.onMouseClicked(click, doubleClick);
//#elseif MC < 12110
        //$$ return super.onMouseClicked(mouseX, mouseY, mouseButton);
//#else
        //$$ return super.onMouseClicked(event, isDrag);
    //$$ }
//$$
    //$$ @Override
    //$$ public boolean mouseReleased(MouseButtonEvent event) {
//#endif
//#if MC >= 260102 && MC < 260300
        //$$ if (this.fileSelection.onMouseReleased(event.x(), event.y(), event.button())) {
//#elseif MC >= 260300
        //$$ int normalizedButton = event.button() == 1 ? 0 : event.button();
        //$$ if (this.fileSelection.onMouseReleased(event.x(), event.y(), normalizedButton)) {
//#endif
//#if MC >= 260102
            //$$ return true;
        //$$ }
        //$$ return super.mouseReleased(event);
//#endif
    }

    private void selectSchematic() {
        WidgetSchematicBrowser widget = getListWidget();
        if (widget == null) return;

        DirectoryEntry entry = widget.getLastSelectedEntry();
        if (entry != null && entry.getType() == DirectoryEntryType.FILE) {
            String name = entry.getDisplayName();
//#if MC < 260102
            // 去掉原理图扩展名（.litematic / .schematic / .schem / .nbt）
            String lowerName = name.toLowerCase();
            for (String ext : new String[] {".litematic", ".schematic", ".schem", ".nbt"}) {
                if (lowerName.endsWith(ext)) {
                    name = name.substring(0, name.length() - ext.length());
                    break;
                }
            }
//#endif
//#if MC < 12108
            //$$ File pathFile = entry.getFullPath();
            //$$ MaterialListScreen.addEntry(name, pathFile.toPath());
//#elseif MC >= 260102
            //$$ // 去掉 .litematic 后缀
            //$$ if (name.endsWith(".litematic")) {
                //$$ name = name.substring(0, name.length() - ".litematic".length());
            //$$ }
//#endif
//#if MC >= 12108
            Path path = entry.getFullPath();
            MaterialListScreen.addEntry(name, path);
//#endif

//#if MC < 260102
            Minecraft.getInstance().setScreen(new MaterialListScreen());
        }
    }

    @Override
//#endif
//#if MC >= 12110 && MC < 260102
    public boolean keyPressed(KeyEvent keyInput) {
        if (this.fileSelection.onKeyPressed(keyInput.key())) {
//#elseif MC < 12110
    //$$ public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        //$$ if (this.fileSelection.onKeyPressed(keyCode)) {
//#else
            //$$ Minecraft.getInstance().setScreenAndShow(new MaterialListScreen());
        //$$ }
    //$$ }
//$$
    //$$ @Override
    //$$ public boolean keyPressed(KeyEvent event) {
//#endif
//#if MC >= 260102 && MC < 260300
        //$$ if (this.fileSelection.onKeyPressed(event.key())) {
//#elseif MC >= 260300
        //$$ int normalizedKey = event.key() == 41 ? 256 : event.key();
        //$$ if (this.fileSelection.onKeyPressed(normalizedKey)) {
//#endif
            return true;
        }
//#if MC >= 12110 && MC < 260102
        if (keyInput.key() == 256) {
//#elseif MC < 12110
        //$$ if (keyCode == 256) {
//#elseif MC >= 260102 && MC < 260300
        //$$ if (event.key() == 256) {
//#else
        //$$ if (event.key() == 41) { // ESC（26.3 SDL scancode）
//#endif
            // 优先让文件浏览器处理：搜索框开启时 ESC 先关闭搜索，而非退出本界面
            WidgetSchematicBrowser widget = getListWidget();
//#if MC >= 12110 && MC < 260102
            if (widget != null && widget.onKeyTyped(keyInput)) {
//#elseif MC < 12110
            //$$ if (widget != null && widget.onKeyTyped(keyCode, scanCode, modifiers)) {
//#else
            //$$ if (widget != null && widget.onKeyTyped(event)) {
//#endif
                return true;
            }
            // 搜索框未消费 ESC → 返回上一级菜单
//#if MC < 260102
            Minecraft.getInstance().setScreen(parent);
//#else
            //$$ Minecraft.getInstance().setScreenAndShow(parent);
//#endif
            return true;
        }
//#if MC >= 12110 && MC < 260102
        return super.keyPressed(keyInput);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent click) {
        if (this.fileSelection.onMouseReleased(click.x(), click.y(), click.button())) {
//#elseif MC < 12110
        //$$ return super.keyPressed(keyCode, scanCode, modifiers);
    //$$ }
//$$
    //$$ @Override
    //$$ public boolean mouseReleased(double mouseX, double mouseY, int mouseButton) {
        //$$ if (this.fileSelection.onMouseReleased(mouseX, mouseY, mouseButton)) {
//#endif
//#if MC < 260102
            return true;
        }
//#endif
//#if MC < 12110
        //$$ return super.mouseReleased(mouseX, mouseY, mouseButton);
    //$$ }
//$$
    //$$ @Override
//#endif
//#if MC >= 12110 && MC < 260102
        return super.mouseReleased(click);
    }

    @Override
//#elseif MC < 12001
    //$$ public void render(PoseStack matrices, int mouseX, int mouseY, float partialTicks) {
        //$$ this.renderBackground(matrices);
//#endif
//#if MC >= 12001 && MC < 260102
    public void render(GuiGraphics drawContext, int mouseX, int mouseY, float partialTicks) {
//#endif
//#if MC >= 12101 && MC < 260102
        this.renderBackground(drawContext, mouseX, mouseY, partialTicks);
//#elseif MC == 12001
        //$$ this.renderBackground(drawContext);
//#elseif MC >= 260102
        //$$ return super.keyPressed(event);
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
        try {
//#if MC >= 12001 && MC < 260102
            super.render(drawContext, mouseX, mouseY, partialTicks);
//#elseif MC < 12001
            //$$ super.render(matrices, mouseX, mouseY, partialTicks);
//#elseif MC >= 260102 && MC < 260400
            //$$ super.extractRenderState(gfx, mouseX, mouseY, partialTicks);
//#else
            //$$ super.extractRenderState(gfx);
//#endif
        } catch (Exception e) {
            LitematListMod.LOGGER.warn(
                    "[SchematicBrowserScreen] SchematicPreview 渲染预览时出错，已跳过: {}", e.getMessage());
        }

        updateRenameButtonState();
        updateDeleteButtonState();
//#if MC >= 12001 && MC < 260102
        this.fileSelection.render(drawContext, mouseX, mouseY);
//#elseif MC < 12001
        //$$ this.fileSelection.render(matrices, mouseX, mouseY);
//#else
        //$$ this.fileSelection.render(ctx, mouseX, mouseY);
//#endif
    }
}
