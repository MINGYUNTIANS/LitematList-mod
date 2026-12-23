package com.litematlist.gui;

import com.litematlist.LitematListMod;
import fi.dy.masa.litematica.gui.widgets.WidgetSchematicBrowser;
import fi.dy.masa.malilib.gui.GuiScrollBar;
import fi.dy.masa.malilib.gui.widgets.WidgetBase;
import fi.dy.masa.malilib.gui.widgets.WidgetDirectoryEntry;
import fi.dy.masa.malilib.gui.widgets.WidgetFileBrowserBase;
import fi.dy.masa.malilib.gui.widgets.WidgetListBase;
import net.minecraft.client.MinecraftClient;
//#if MC == 11701 || MC == 11904
//$$import net.minecraft.client.gui.DrawableHelper;
//$$import net.minecraft.client.util.math.MatrixStack;
//$$import com.mojang.blaze3d.systems.RenderSystem;
//#elseif MC == 12001 || MC == 12101 || MC == 12104
//$$import net.minecraft.client.gui.DrawContext;
//#elseif MC == 12108 || MC == 12110 || MC == 12111
import net.minecraft.client.gui.DrawContext;
//#endif
//#if MC == 12108 || MC == 12110 || MC == 12111
import net.minecraft.client.gl.RenderPipelines;
//#endif
//#if MC == 12104
//$$import net.minecraft.client.render.RenderLayer;
//#endif
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;

/**
 * 文件浏览器多选 / 拖拽复制与剪切 / 框选 / 删除到系统回收站支持。
 * 通过 {@code Object drawContext} 与版本分支兼容 1.17.1 ~ 1.21.11 的 GUI 绘制 API。
 */
public class BrowserFileSelection21 {

    private static final Identifier CHOOSE_TRUE;
    private static final Identifier CHOOSE_FALSE;
//#if MC == 11701
//$$    static {
//$$        CHOOSE_TRUE = new Identifier("litematlist", "textures/gui/choose_true.png");
//$$        CHOOSE_FALSE = new Identifier("litematlist", "textures/gui/choose_not.png");
//$$    }
//#else
    static {
        CHOOSE_TRUE = Identifier.of("litematlist", "textures/gui/choose_true.png");
        CHOOSE_FALSE = Identifier.of("litematlist", "textures/gui/choose_not.png");
    }
//#endif
    private static final int BOX_MAX_SIZE = 28;
    /** 复选框与列表行上下边之间的间距 */
    private static final int BOX_VERTICAL_MARGIN = 2;
    private static final int BOX_RIGHT_MARGIN = 2;
    private static final int DELETE_PANEL_WIDTH = 300;
    private static final int DELETE_PANEL_HEIGHT = 96;
    private static final long AUTO_SCROLL_INTERVAL_MS = 120L;
    /** 已勾选文件需按住超过该时长才进入拖拽/复制模式，避免普通点击误触 */
    private static final long LONG_PRESS_DRAG_MS = 600L;

    private final Supplier<WidgetSchematicBrowser> listSupplier;
    private final Path rootDirectory;
    private final Set<Path> checkedFiles = new LinkedHashSet<>();
    /** 上一次已同步的投影原生选中文件，用于把勾选迁移到新选中的文件 */
    private Path lastNativeSelection;

    private boolean rectangleSelecting;
    private double rectangleStartX;
    private double rectangleStartY;
    private double rectangleCurrentX;
    private double rectangleCurrentY;

    private boolean draggingChecked;
    private Path dragStartFile;
    /** 按下已勾选文件后等待长按判定的候选拖拽 */
    private Path pendingDragFile;
    private long pendingDragStartTime;
    private long lastAutoScrollTime;

    private boolean confirmingDelete;
    private final List<Path> pendingDelete = new ArrayList<>();

    public BrowserFileSelection21(Supplier<WidgetSchematicBrowser> listSupplier, Path rootDirectory) {
        this.listSupplier = listSupplier;
        this.rootDirectory = rootDirectory;
    }

    public void clearSelection() {
        this.checkedFiles.clear();
    }

    public void render(Object drawContext, int mouseX, int mouseY) {
        syncNativeSelection();
        List<WidgetDirectoryEntry> widgets = visibleEntryWidgets();
        if (!this.draggingChecked && this.pendingDragFile != null
                && System.currentTimeMillis() - this.pendingDragStartTime >= LONG_PRESS_DRAG_MS) {
            this.draggingChecked = true;
            this.dragStartFile = this.pendingDragFile;
            this.pendingDragFile = null;
        }
        if (this.draggingChecked) {
            autoScrollDuringDrag(mouseY, widgets);
        }
        for (WidgetDirectoryEntry widget : widgets) {
            WidgetFileBrowserBase.DirectoryEntry entry = widget.getDirectoryEntry();
            if (entry.getType() != WidgetFileBrowserBase.DirectoryEntryType.FILE) {
                continue;
            }
            boolean checked = this.checkedFiles.contains(fullPath(entry));
            int boxSize = boxSize(widget);
            drawTexture(drawContext, checked ? CHOOSE_TRUE : CHOOSE_FALSE,
                    boxX(widget), boxY(widget), boxSize, boxSize);
        }

        if (this.rectangleSelecting) {
            this.rectangleCurrentX = mouseX;
            this.rectangleCurrentY = mouseY;
            int x1 = (int) Math.min(rectangleStartX, rectangleCurrentX);
            int y1 = (int) Math.min(rectangleStartY, rectangleCurrentY);
            int x2 = (int) Math.max(rectangleStartX, rectangleCurrentX);
            int y2 = (int) Math.max(rectangleStartY, rectangleCurrentY);
            fill(drawContext, x1, y1, x2, y2, 0x40FFFFFF);
            fill(drawContext, x1, y1, x2, y1 + 1, 0x90FFFFFF);
            fill(drawContext, x1, y2 - 1, x2, y2, 0x90FFFFFF);
            fill(drawContext, x1, y1, x1 + 1, y2, 0x90FFFFFF);
            fill(drawContext, x2 - 1, y1, x2, y2, 0x90FFFFFF);
        }

        if (this.draggingChecked && !this.checkedFiles.isEmpty()) {
            // 实时读取 Shift：拖拽途中按下/松开都能立即切换剪切与复制
            String text = (shiftDown() ? "剪切 " : "复制 ") + this.checkedFiles.size() + " 个文件";
            int width = textWidth(text) + 8;
            fill(drawContext, mouseX + 10, mouseY + 10, mouseX + 10 + width, mouseY + 22, 0xF0000000);
            text(drawContext, text, mouseX + 14, mouseY + 13, 0xFFFFFFFF, false);
        }

        if (this.confirmingDelete) {
            renderDeleteConfirm(drawContext, mouseX, mouseY);
        }
    }

    public boolean onMouseClicked(double mouseX, double mouseY, int button) {
        if (this.confirmingDelete) {
            handleDeleteConfirmClick(mouseX, mouseY);
            return true;
        }
        this.pendingDragFile = null;
        WidgetSchematicBrowser list = this.listSupplier.get();
        if (list == null) {
            return false;
        }
        if (ctrlDown() && altDown() && button == 0
                && list.isMouseOver((int) mouseX, (int) mouseY)) {
            this.rectangleSelecting = true;
            this.rectangleStartX = mouseX;
            this.rectangleStartY = mouseY;
            this.rectangleCurrentX = mouseX;
            this.rectangleCurrentY = mouseY;
            return true;
        }
        if (button != 0) {
            return false;
        }
        for (WidgetDirectoryEntry widget : visibleEntryWidgets()) {
            WidgetFileBrowserBase.DirectoryEntry entry = widget.getDirectoryEntry();
            if (entry.getType() != WidgetFileBrowserBase.DirectoryEntryType.FILE) {
                continue;
            }
            int boxSize = boxSize(widget);
            int boxX = boxX(widget);
            int boxY = boxY(widget);
            if (mouseX >= boxX && mouseX < boxX + boxSize
                    && mouseY >= boxY && mouseY < boxY + boxSize) {
                Path path = fullPath(entry);
                if (!this.checkedFiles.remove(path)) {
                    this.checkedFiles.add(path);
                }
                return true;
            }
        }
        for (WidgetDirectoryEntry widget : visibleEntryWidgets()) {
            WidgetFileBrowserBase.DirectoryEntry entry = widget.getDirectoryEntry();
            if (entry.getType() == WidgetFileBrowserBase.DirectoryEntryType.FILE
                    && this.checkedFiles.contains(fullPath(entry))
                    && widget.isMouseOver((int) mouseX, (int) mouseY)) {
                this.pendingDragFile = fullPath(entry);
                this.pendingDragStartTime = System.currentTimeMillis();
                return false;
            }
        }
        return false;
    }

    public boolean onMouseReleased(double mouseX, double mouseY, int button) {
        if (this.confirmingDelete) {
            return true;
        }
        if (this.rectangleSelecting) {
            this.rectangleSelecting = false;
            int x1 = (int) Math.min(rectangleStartX, mouseX);
            int y1 = (int) Math.min(rectangleStartY, mouseY);
            int x2 = (int) Math.max(rectangleStartX, mouseX);
            int y2 = (int) Math.max(rectangleStartY, mouseY);
            if (x2 - x1 >= 3 || y2 - y1 >= 3) {
                for (WidgetDirectoryEntry widget : visibleEntryWidgets()) {
                    WidgetFileBrowserBase.DirectoryEntry entry = widget.getDirectoryEntry();
                    if (entry.getType() == WidgetFileBrowserBase.DirectoryEntryType.FILE
                            && intersects(x1, y1, x2, y2, widget.getX(), widget.getY(),
                            widget.getWidth(), widget.getHeight())) {
                        this.checkedFiles.add(fullPath(entry));
                    }
                }
                return true;
            }
            return true;
        }
        if (this.draggingChecked) {
            this.draggingChecked = false;
            // 以松开鼠标这一瞬间的 Shift 状态为准，松开后立即恢复复制
            boolean cut = shiftDown();
            Path targetDir = findDropDirectory(mouseX, mouseY);
            if (targetDir != null && this.dragStartFile != null) {
                transferCheckedFiles(targetDir, cut);
                return true;
            }
        }
        // 未达到长按阈值：按普通点击处理，不进入复制/剪切
        if (this.pendingDragFile != null) {
            this.pendingDragFile = null;
            return false;
        }
        return false;
    }

    /** 复选框尺寸随行高收缩，保证图标上下与行边缘留出间距 */
    private static int boxSize(WidgetDirectoryEntry widget) {
        return Math.max(8, Math.min(BOX_MAX_SIZE, widget.getHeight() - BOX_VERTICAL_MARGIN * 2));
    }

    private static int boxX(WidgetDirectoryEntry widget) {
        return widget.getX() + widget.getWidth() - boxSize(widget) - BOX_RIGHT_MARGIN;
    }

    private static int boxY(WidgetDirectoryEntry widget) {
        return widget.getY() + (widget.getHeight() - boxSize(widget)) / 2;
    }

    /** 拖拽到列表可视范围上方/下方时自动滚动，便于把文件拖到屏幕外的目录 */
    private void autoScrollDuringDrag(int mouseY, List<WidgetDirectoryEntry> widgets) {
        if (widgets.isEmpty()) {
            return;
        }
        WidgetSchematicBrowser list = this.listSupplier.get();
        if (list == null) {
            return;
        }
        int top = Integer.MAX_VALUE;
        int bottom = Integer.MIN_VALUE;
        for (WidgetDirectoryEntry widget : widgets) {
            top = Math.min(top, widget.getY());
            bottom = Math.max(bottom, widget.getY() + widget.getHeight());
        }
        int direction = mouseY < top ? -1 : (mouseY > bottom ? 1 : 0);
        if (direction == 0) {
            return;
        }
        long now = System.currentTimeMillis();
        if (now - this.lastAutoScrollTime < AUTO_SCROLL_INTERVAL_MS) {
            return;
        }
        GuiScrollBar scrollBar = list.getScrollbar();
        int before = scrollBar.getValue();
        scrollBar.offsetValue(direction);
        if (scrollBar.getValue() != before) {
            this.lastAutoScrollTime = now;
        }
    }

    /** 是否有可删除的文件（复选框勾选 + 投影原生左键选中） */
    public boolean hasSelectedFiles() {
        if (!this.checkedFiles.isEmpty()) {
            return true;
        }
        WidgetSchematicBrowser list = this.listSupplier.get();
        if (list == null) {
            return false;
        }
        for (WidgetFileBrowserBase.DirectoryEntry entry : list.getSelectedEntries()) {
            if (entry.getType() == WidgetFileBrowserBase.DirectoryEntryType.FILE) {
                return true;
            }
        }
        WidgetFileBrowserBase.DirectoryEntry last = list.getLastSelectedEntry();
        return last != null && last.getType() == WidgetFileBrowserBase.DirectoryEntryType.FILE;
    }

    /** 打开删除确认弹窗，返回是否真的存在待删除文件 */
    public boolean beginDelete() {
        List<Path> targets = collectDeleteTargets();
        if (targets.isEmpty()) {
            return false;
        }
        this.pendingDelete.clear();
        this.pendingDelete.addAll(targets);
        this.confirmingDelete = true;
        return true;
    }

    public boolean onKeyPressed(int key) {
        if (!this.confirmingDelete) {
            return false;
        }
        if (key == 256) { // ESC 取消
            this.confirmingDelete = false;
            this.pendingDelete.clear();
        }
        return true;
    }

    private List<Path> collectDeleteTargets() {
        Set<Path> targets = new LinkedHashSet<>();
        for (Path path : this.checkedFiles) {
            if (Files.isRegularFile(path)) {
                targets.add(path);
            }
        }
        WidgetSchematicBrowser list = this.listSupplier.get();
        if (list != null) {
            for (WidgetFileBrowserBase.DirectoryEntry entry : list.getSelectedEntries()) {
                if (entry.getType() == WidgetFileBrowserBase.DirectoryEntryType.FILE) {
                    targets.add(fullPath(entry));
                }
            }
            WidgetFileBrowserBase.DirectoryEntry last = list.getLastSelectedEntry();
            if (last != null && last.getType() == WidgetFileBrowserBase.DirectoryEntryType.FILE) {
                targets.add(fullPath(last));
            }
        }
        return new ArrayList<>(targets);
    }

    private void renderDeleteConfirm(Object drawContext, int mouseX, int mouseY) {
        MinecraftClient client = MinecraftClient.getInstance();
        int screenWidth = client.getWindow().getScaledWidth();
        int screenHeight = client.getWindow().getScaledHeight();
        fill(drawContext, 0, 0, screenWidth, screenHeight, 0x99000000);
        int left = (screenWidth - DELETE_PANEL_WIDTH) / 2;
        int top = (screenHeight - DELETE_PANEL_HEIGHT) / 2;
        fill(drawContext, left, top, left + DELETE_PANEL_WIDTH, top + DELETE_PANEL_HEIGHT, 0xFF202020);
        fill(drawContext, left, top, left + DELETE_PANEL_WIDTH, top + 1, 0xFF55FFFF);
        String message = com.litematlist.I18n.tr(
                "litematlist.delete.confirm_message", this.pendingDelete.size());
        text(drawContext, message,
                left + (DELETE_PANEL_WIDTH - textWidth(message)) / 2,
                top + 26, 0xFFFFFFFF, false);

        int[] layout = deleteButtonLayout(screenWidth, screenHeight);
        drawButton(drawContext, layout[0], layout[2], layout[3], 20,
                com.litematlist.I18n.tr("litematlist.button.cancel"),
                isInside(mouseX, mouseY, layout[0], layout[2], layout[3], 20));
        drawButton(drawContext, layout[1], layout[2], layout[4], 20,
                com.litematlist.I18n.tr("litematlist.button.delete"),
                isInside(mouseX, mouseY, layout[1], layout[2], layout[4], 20));
    }

    private void handleDeleteConfirmClick(double mouseX, double mouseY) {
        MinecraftClient client = MinecraftClient.getInstance();
        int screenWidth = client.getWindow().getScaledWidth();
        int screenHeight = client.getWindow().getScaledHeight();
        int[] layout = deleteButtonLayout(screenWidth, screenHeight);
        if (isInside((int) mouseX, (int) mouseY, layout[0], layout[2], layout[3], 20)) {
            this.confirmingDelete = false;
            this.pendingDelete.clear();
            return;
        }
        if (isInside((int) mouseX, (int) mouseY, layout[1], layout[2], layout[4], 20)) {
            confirmDelete();
        }
    }

    /** 返回 {取消按钮X, 删除按钮X, 按钮Y, 取消宽度, 删除宽度} */
    private static int[] deleteButtonLayout(int screenWidth, int screenHeight) {
        String cancel = com.litematlist.I18n.tr("litematlist.button.cancel");
        String delete = com.litematlist.I18n.tr("litematlist.button.delete");
        int cancelWidth = textWidth(cancel) + 20;
        int deleteWidth = textWidth(delete) + 20;
        int gap = 12;
        int totalWidth = cancelWidth + gap + deleteWidth;
        int startX = (screenWidth - totalWidth) / 2;
        int left = (screenWidth - DELETE_PANEL_WIDTH) / 2;
        int top = (screenHeight - DELETE_PANEL_HEIGHT) / 2;
        int buttonY = top + DELETE_PANEL_HEIGHT - 30;
        if (startX < left + 8) {
            startX = left + 8;
        }
        return new int[]{startX, startX + cancelWidth + gap, buttonY, cancelWidth, deleteWidth};
    }

    private void confirmDelete() {
        List<Path> targets = new ArrayList<>(this.pendingDelete);
        int deleted = recycleFiles(targets);
        LitematListMod.LOGGER.info("[BrowserFileSelection] 回收站删除完成：成功 {}/{}",
                deleted, targets.size());
        this.confirmingDelete = false;
        this.pendingDelete.clear();
        this.checkedFiles.clear();
        this.lastNativeSelection = null;
        WidgetSchematicBrowser list = this.listSupplier.get();
        if (list != null) {
            list.refreshEntries();
        }
    }

    /** Windows 使用 PowerShell 调用 Microsoft.VisualBasic 移入回收站；其他系统回退到 Desktop */
    private static int recycleFiles(List<Path> paths) {
        if (paths.isEmpty()) {
            return 0;
        }
        if (isWindows()) {
            runPowerShellRecycle(paths);
        } else {
            for (Path path : paths) {
                try {
                    java.awt.Desktop desktop = java.awt.Desktop.getDesktop();
                    if (desktop.isSupported(java.awt.Desktop.Action.MOVE_TO_TRASH)) {
                        desktop.moveToTrash(path.toFile());
                    }
                } catch (Exception e) {
                    LitematListMod.LOGGER.warn("[BrowserFileSelection] 移入回收站失败: {}", path, e);
                }
            }
        }
        int deleted = 0;
        for (Path path : paths) {
            if (!Files.exists(path)) {
                deleted++;
            } else {
                LitematListMod.LOGGER.warn("[BrowserFileSelection] 删除失败，文件仍存在: {}", path);
            }
        }
        return deleted;
    }

    private static boolean isWindows() {
        return System.getProperty("os.name", "").toLowerCase(java.util.Locale.ROOT).contains("win");
    }

    private static void runPowerShellRecycle(List<Path> paths) {
        try {
            StringBuilder script = new StringBuilder("Add-Type -AssemblyName Microsoft.VisualBasic;");
            for (Path path : paths) {
                String escaped = path.toAbsolutePath().toString().replace("'", "''");
                script.append("try{[Microsoft.VisualBasic.FileIO.FileSystem]::DeleteFile('")
                        .append(escaped)
                        .append("','OnlyErrorDialogs','SendToRecycleBin')}catch{};");
            }
            Process process = new ProcessBuilder("powershell.exe", "-NoProfile", "-NonInteractive",
                    "-WindowStyle", "Hidden", "-Command", script.toString())
                    .redirectErrorStream(true)
                    .start();
            boolean finished = process.waitFor(20, java.util.concurrent.TimeUnit.SECONDS);
            if (!finished) {
                process.destroyForcibly();
                LitematListMod.LOGGER.warn("[BrowserFileSelection] 回收站命令执行超时");
                return;
            }
            byte[] output = process.getInputStream().readAllBytes();
            if (output.length > 0) {
                LitematListMod.LOGGER.warn("[BrowserFileSelection] 回收站命令输出: {}",
                        new String(output, java.nio.charset.StandardCharsets.UTF_8).trim());
            }
        } catch (Exception e) {
            LitematListMod.LOGGER.warn("[BrowserFileSelection] 调用系统回收站失败", e);
        }
    }

    private void drawButton(Object drawContext, int x, int y, int width, int height,
                            String label, boolean hovered) {
        fill(drawContext, x, y, x + width, y + height, hovered ? 0xFF8B8B8B : 0xFF6E6E6E);
        fill(drawContext, x, y, x + width, y + 1, 0xFF000000);
        fill(drawContext, x, y + height - 1, x + width, y + height, 0xFF000000);
        fill(drawContext, x, y, x + 1, y + height, 0xFF000000);
        fill(drawContext, x + width - 1, y, x + width, y + height, 0xFF000000);
        text(drawContext, label, x + (width - textWidth(label)) / 2, y + (height - 8) / 2,
                0xFFFFFFFF, true);
    }

    private static boolean isInside(int mouseX, int mouseY, int x, int y, int width, int height) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }

    /** 投影列表原生选中变化时，把复选框迁移到新选中的文件上 */
    private void syncNativeSelection() {
        WidgetSchematicBrowser list = this.listSupplier.get();
        WidgetFileBrowserBase.DirectoryEntry selected = list == null ? null : list.getLastSelectedEntry();
        Path selectedPath = selected != null
                && selected.getType() == WidgetFileBrowserBase.DirectoryEntryType.FILE
                ? fullPath(selected) : null;
        if (selectedPath == null) {
            this.lastNativeSelection = null;
            return;
        }
        if (!selectedPath.equals(this.lastNativeSelection)) {
            this.lastNativeSelection = selectedPath;
            this.checkedFiles.clear();
            this.checkedFiles.add(selectedPath);
        }
    }

    private void transferCheckedFiles(Path targetDir, boolean cut) {
        try {
            Files.createDirectories(targetDir);
            List<Path> sources = new ArrayList<>(this.checkedFiles);
            for (Path source : sources) {
                if (source.getParent() != null && source.getParent().equals(targetDir)) {
                    continue;
                }
                Path destination = uniqueDestination(targetDir, source.getFileName().toString());
                if (cut) {
                    Files.move(source, destination);
                    MaterialListScreen.onLocalFileRenamed(source, destination);
                } else {
                    Files.copy(source, destination);
                }
                LitematListMod.LOGGER.info("[BrowserFileSelection] {} {} -> {}",
                        cut ? "剪切" : "复制", source, destination);
            }
            this.checkedFiles.clear();
            // 刷新后按投影新的选中状态重新同步复选框
            this.lastNativeSelection = null;
            WidgetSchematicBrowser list = this.listSupplier.get();
            if (list != null) {
                list.refreshEntries();
            }
        } catch (Exception e) {
            LitematListMod.LOGGER.warn("[BrowserFileSelection] 文件复制/剪切失败", e);
        }
    }

    private static Path uniqueDestination(Path dir, String fileName) throws Exception {
        Path destination = dir.resolve(fileName);
        if (!Files.exists(destination)) {
            return destination;
        }
        int dot = fileName.lastIndexOf('.');
        String base = dot > 0 ? fileName.substring(0, dot) : fileName;
        String extension = dot > 0 ? fileName.substring(dot) : "";
        int index = 1;
        while (Files.exists(destination)) {
            destination = dir.resolve(base + "_" + index++ + extension);
        }
        return destination;
    }

    private Path findDropDirectory(double mouseX, double mouseY) {
        WidgetSchematicBrowser list = this.listSupplier.get();
        if (list == null) {
            return null;
        }
        for (WidgetDirectoryEntry widget : visibleEntryWidgets()) {
            WidgetFileBrowserBase.DirectoryEntry entry = widget.getDirectoryEntry();
            if (entry.getType() == WidgetFileBrowserBase.DirectoryEntryType.DIRECTORY
                    && widget.isMouseOver((int) mouseX, (int) mouseY)) {
                return fullPath(entry);
            }
        }
        Object navigation = readField(list, WidgetFileBrowserBase.class, "directoryNavigationWidget");
        if (navigation instanceof WidgetBase nav && nav.isMouseOver((int) mouseX, (int) mouseY)) {
            if (mouseX < nav.getX() + 20) {
                return this.rootDirectory;
            }
//#if MC == 12108 || MC == 12110 || MC == 12111
            return list.getCurrentDirectory().getParent();
//#else
//$$            java.io.File current = list.getCurrentDirectory();
//$$            java.io.File parent = current == null ? null : current.getParentFile();
//$$            return parent == null ? null : parent.toPath();
//#endif
        }
        return null;
    }

    private List<WidgetDirectoryEntry> visibleEntryWidgets() {
        WidgetSchematicBrowser list = this.listSupplier.get();
        List<WidgetDirectoryEntry> result = new ArrayList<>();
        if (list == null) {
            return result;
        }
        Object raw = readField(list, WidgetListBase.class, "listWidgets");
        if (raw instanceof List<?> widgets) {
            for (Object widget : widgets) {
                if (widget instanceof WidgetDirectoryEntry entryWidget) {
                    result.add(entryWidget);
                }
            }
        }
        return result;
    }

    /**
     * 修正 malilib 列表最后一行被底部边框遮挡的问题：
     * 行布局使用 browserPaddingY=4，而绘制区域底部预留 8px，导致最后一行被裁掉。
     * 将行布局的上下留白改为 8px，并把列表高度缩短 4px 保留边框间距。
     */
    public static void fixListBottomPadding(WidgetSchematicBrowser list) {
        if (list == null) {
            return;
        }
        try {
            Field paddingField = WidgetListBase.class.getDeclaredField("browserPaddingY");
            paddingField.setAccessible(true);
            if (paddingField.getInt(list) == 8) {
                return; // 已调整过，避免重复缩短高度
            }
            Field widthField = WidgetListBase.class.getDeclaredField("totalWidth");
            widthField.setAccessible(true);
            Field heightField = WidgetListBase.class.getDeclaredField("browserHeight");
            heightField.setAccessible(true);
            Field posYField = WidgetListBase.class.getDeclaredField("posY");
            posYField.setAccessible(true);
            int width = widthField.getInt(list);
            int height = heightField.getInt(list);
            int posY = posYField.getInt(list);
            list.setSize(width, Math.max(1, height - 4));
            paddingField.setInt(list, 8);
            Field startField = WidgetListBase.class.getDeclaredField("browserEntriesStartY");
            startField.setAccessible(true);
            startField.setInt(list, posY + 8);
            list.refreshEntries();
        } catch (Exception e) {
            LitematListMod.LOGGER.warn("[BrowserFileSelection] 调整列表底部留白失败", e);
        }
    }

    private static Object readField(Object object, Class<?> owner, String name) {
        try {
            Field field = owner.getDeclaredField(name);
            field.setAccessible(true);
            return field.get(object);
        } catch (Exception e) {
            return null;
        }
    }

    private static boolean intersects(int x1, int y1, int x2, int y2,
                                      int rx, int ry, int rw, int rh) {
        return x1 < rx + rw && x2 > rx && y1 < ry + rh && y2 > ry;
    }

    private static boolean ctrlDown() {
        MinecraftClient mc = MinecraftClient.getInstance();
//#if MC == 12110 || MC == 12111
        return InputUtil.isKeyPressed(mc.getWindow(), GLFW.GLFW_KEY_LEFT_CONTROL)
                || InputUtil.isKeyPressed(mc.getWindow(), GLFW.GLFW_KEY_RIGHT_CONTROL);
//#else
//$$        return InputUtil.isKeyPressed(mc.getWindow().getHandle(), GLFW.GLFW_KEY_LEFT_CONTROL)
//$$                || InputUtil.isKeyPressed(mc.getWindow().getHandle(), GLFW.GLFW_KEY_RIGHT_CONTROL);
//#endif
    }

    private static boolean altDown() {
        MinecraftClient mc = MinecraftClient.getInstance();
//#if MC == 12110 || MC == 12111
        return InputUtil.isKeyPressed(mc.getWindow(), GLFW.GLFW_KEY_LEFT_ALT)
                || InputUtil.isKeyPressed(mc.getWindow(), GLFW.GLFW_KEY_RIGHT_ALT);
//#else
//$$        return InputUtil.isKeyPressed(mc.getWindow().getHandle(), GLFW.GLFW_KEY_LEFT_ALT)
//$$                || InputUtil.isKeyPressed(mc.getWindow().getHandle(), GLFW.GLFW_KEY_RIGHT_ALT);
//#endif
    }

    private static boolean shiftDown() {
        MinecraftClient mc = MinecraftClient.getInstance();
//#if MC == 12110 || MC == 12111
        return InputUtil.isKeyPressed(mc.getWindow(), GLFW.GLFW_KEY_LEFT_SHIFT)
                || InputUtil.isKeyPressed(mc.getWindow(), GLFW.GLFW_KEY_RIGHT_SHIFT);
//#else
//$$        return InputUtil.isKeyPressed(mc.getWindow().getHandle(), GLFW.GLFW_KEY_LEFT_SHIFT)
//$$                || InputUtil.isKeyPressed(mc.getWindow().getHandle(), GLFW.GLFW_KEY_RIGHT_SHIFT);
//#endif
    }

    private static Path fullPath(WidgetFileBrowserBase.DirectoryEntry entry) {
//#if MC == 12108 || MC == 12110 || MC == 12111
        return entry.getFullPath();
//#else
//$$        return entry.getFullPath().toPath();
//#endif
    }

    // ==================== 跨版本绘制 ====================

    private static int textWidth(String value) {
        return MinecraftClient.getInstance().textRenderer.getWidth(value);
    }

    private static void fill(Object drawContext, int x1, int y1, int x2, int y2, int color) {
        if (x1 == x2 || y1 == y2) {
            return;
        }
//#if MC == 11701 || MC == 11904
//$$        DrawableHelper.fill((MatrixStack) drawContext, x1, y1, x2, y2, color);
//#else
        ((DrawContext) drawContext).fill(x1, y1, x2, y2, color);
//#endif
    }

    private static void text(Object drawContext, String value, int x, int y, int color, boolean shadow) {
        MinecraftClient client = MinecraftClient.getInstance();
//#if MC == 11701 || MC == 11904
//$$        if (shadow) {
//$$            client.textRenderer.drawWithShadow((MatrixStack) drawContext, value, x, y, color);
//$$        } else {
//$$            client.textRenderer.draw((MatrixStack) drawContext, value, x, y, color);
//$$        }
//#else
        ((DrawContext) drawContext).drawText(client.textRenderer, value, x, y, color, shadow);
//#endif
    }

    private static void drawTexture(Object drawContext, Identifier texture,
                                    int x, int y, int width, int height) {
//#if MC == 12108 || MC == 12110 || MC == 12111
        ((DrawContext) drawContext).drawTexture(RenderPipelines.GUI_TEXTURED, texture,
                x, y, 0.0F, 0.0F, width, height, width, height);
//#elseif MC == 12104
//$$        ((DrawContext) drawContext).drawTexture(RenderLayer::getGuiTextured, texture,
//$$                x, y, 0.0F, 0.0F, width, height, width, height);
//#elseif MC == 12001 || MC == 12101
//$$        ((DrawContext) drawContext).drawTexture(texture,
//$$                x, y, 0.0F, 0.0F, width, height, width, height);
//#elseif MC == 11701 || MC == 11904
//$$        RenderSystem.setShaderTexture(0, texture);
//$$        DrawableHelper.drawTexture((MatrixStack) drawContext, x, y, 0.0F, 0.0F,
//$$                width, height, width, height);
//#endif
    }
}
