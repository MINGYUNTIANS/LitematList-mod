//#if MC == 260102
package com.litematlist.gui;

import com.litematlist.LitematListMod;
import fi.dy.masa.litematica.gui.widgets.WidgetSchematicBrowser;
import fi.dy.masa.malilib.gui.GuiScrollBar;
import fi.dy.masa.malilib.gui.widgets.WidgetBase;
import fi.dy.masa.malilib.gui.widgets.WidgetDirectoryEntry;
import fi.dy.masa.malilib.gui.widgets.WidgetFileBrowserBase;
import fi.dy.masa.malilib.gui.widgets.WidgetListBase;
import fi.dy.masa.malilib.render.GuiContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.gui.BlitRenderState;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.resources.Identifier;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.textures.GpuSampler;
import com.mojang.blaze3d.textures.GpuTextureView;
import org.apache.commons.lang3.tuple.Pair;
import org.joml.Matrix3x2f;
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
 * 26.x 文件浏览器多选 / 拖拽复制与剪切 / 框选 / 删除到系统回收站支持。
 */
public class BrowserFileSelection21 {

    private static final Identifier CHOOSE_TRUE =
            Identifier.fromNamespaceAndPath("litematlist", "textures/gui/choose_true.png");
    private static final Identifier CHOOSE_FALSE =
            Identifier.fromNamespaceAndPath("litematlist", "textures/gui/choose_not.png");
    private static final int BOX_MAX_SIZE = 28;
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

    public void render(GuiContext ctx, int mouseX, int mouseY) {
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
            boolean checked = this.checkedFiles.contains(entry.getFullPath());
            int boxSize = boxSize(widget);
            drawTexture(ctx, checked ? CHOOSE_TRUE : CHOOSE_FALSE,
                    boxX(widget), boxY(widget), boxSize, boxSize);
        }

        if (this.rectangleSelecting) {
            this.rectangleCurrentX = mouseX;
            this.rectangleCurrentY = mouseY;
            int x1 = (int) Math.min(rectangleStartX, rectangleCurrentX);
            int y1 = (int) Math.min(rectangleStartY, rectangleCurrentY);
            int x2 = (int) Math.max(rectangleStartX, rectangleCurrentX);
            int y2 = (int) Math.max(rectangleStartY, rectangleCurrentY);
            ctx.fill(x1, y1, x2, y2, 0x40FFFFFF);
            ctx.fill(x1, y1, x2, y1 + 1, 0x90FFFFFF);
            ctx.fill(x1, y2 - 1, x2, y2, 0x90FFFFFF);
            ctx.fill(x1, y1, x1 + 1, y2, 0x90FFFFFF);
            ctx.fill(x2 - 1, y1, x2, y2, 0x90FFFFFF);
        }

        if (this.draggingChecked && !this.checkedFiles.isEmpty()) {
            String text = (shiftDown() ? "剪切 " : "复制 ") + this.checkedFiles.size() + " 个文件";
            int width = textWidth(text) + 8;
            ctx.fill(mouseX + 10, mouseY + 10, mouseX + 10 + width, mouseY + 22, 0xF0000000);
            ctx.drawString(Minecraft.getInstance().font, text, mouseX + 14, mouseY + 13, 0xFFFFFFFF);
        }

        if (this.confirmingDelete) {
            renderDeleteConfirm(ctx, mouseX, mouseY);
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
                Path path = entry.getFullPath();
                if (!this.checkedFiles.remove(path)) {
                    this.checkedFiles.add(path);
                }
                return true;
            }
        }
        for (WidgetDirectoryEntry widget : visibleEntryWidgets()) {
            WidgetFileBrowserBase.DirectoryEntry entry = widget.getDirectoryEntry();
            if (entry.getType() == WidgetFileBrowserBase.DirectoryEntryType.FILE
                    && this.checkedFiles.contains(entry.getFullPath())
                    && widget.isMouseOver((int) mouseX, (int) mouseY)) {
                this.pendingDragFile = entry.getFullPath();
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
                        this.checkedFiles.add(entry.getFullPath());
                    }
                }
                return true;
            }
            return true;
        }
        if (this.draggingChecked) {
            this.draggingChecked = false;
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

    private static int boxSize(WidgetDirectoryEntry widget) {
        return Math.max(8, Math.min(BOX_MAX_SIZE, widget.getHeight() - BOX_VERTICAL_MARGIN * 2));
    }

    private static int boxX(WidgetDirectoryEntry widget) {
        return widget.getX() + widget.getWidth() - boxSize(widget) - BOX_RIGHT_MARGIN;
    }

    private static int boxY(WidgetDirectoryEntry widget) {
        return widget.getY() + (widget.getHeight() - boxSize(widget)) / 2;
    }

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
        if (key == 256) {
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
                    targets.add(entry.getFullPath());
                }
            }
            WidgetFileBrowserBase.DirectoryEntry last = list.getLastSelectedEntry();
            if (last != null && last.getType() == WidgetFileBrowserBase.DirectoryEntryType.FILE) {
                targets.add(last.getFullPath());
            }
        }
        return new ArrayList<>(targets);
    }

    private void renderDeleteConfirm(GuiContext ctx, int mouseX, int mouseY) {
        Minecraft client = Minecraft.getInstance();
        int screenWidth = client.getWindow().getGuiScaledWidth();
        int screenHeight = client.getWindow().getGuiScaledHeight();
        ctx.fill(0, 0, screenWidth, screenHeight, 0x99000000);
        int left = (screenWidth - DELETE_PANEL_WIDTH) / 2;
        int top = (screenHeight - DELETE_PANEL_HEIGHT) / 2;
        ctx.fill(left, top, left + DELETE_PANEL_WIDTH, top + DELETE_PANEL_HEIGHT, 0xFF202020);
        ctx.fill(left, top, left + DELETE_PANEL_WIDTH, top + 1, 0xFF55FFFF);
        String message = com.litematlist.I18n.tr(
                "litematlist.delete.confirm_message", this.pendingDelete.size());
        ctx.drawString(client.font, message,
                left + (DELETE_PANEL_WIDTH - textWidth(message)) / 2,
                top + 26, 0xFFFFFFFF);

        int[] layout = deleteButtonLayout(screenWidth, screenHeight);
        drawButton(ctx, layout[0], layout[2], layout[3], 20,
                com.litematlist.I18n.tr("litematlist.button.cancel"),
                isInside(mouseX, mouseY, layout[0], layout[2], layout[3], 20));
        drawButton(ctx, layout[1], layout[2], layout[4], 20,
                com.litematlist.I18n.tr("litematlist.button.delete"),
                isInside(mouseX, mouseY, layout[1], layout[2], layout[4], 20));
    }

    private void handleDeleteConfirmClick(double mouseX, double mouseY) {
        Minecraft client = Minecraft.getInstance();
        int screenWidth = client.getWindow().getGuiScaledWidth();
        int screenHeight = client.getWindow().getGuiScaledHeight();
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

    private void drawButton(GuiContext ctx, int x, int y, int width, int height,
                            String label, boolean hovered) {
        ctx.fill(x, y, x + width, y + height, hovered ? 0xFF8B8B8B : 0xFF6E6E6E);
        ctx.fill(x, y, x + width, y + 1, 0xFF000000);
        ctx.fill(x, y + height - 1, x + width, y + height, 0xFF000000);
        ctx.fill(x, y, x + 1, y + height, 0xFF000000);
        ctx.fill(x + width - 1, y, x + width, y + height, 0xFF000000);
        ctx.drawCenteredString(Minecraft.getInstance().font, label, x + width / 2,
                y + (height - 8) / 2, 0xFFFFFFFF);
    }

    private static boolean isInside(int mouseX, int mouseY, int x, int y, int width, int height) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }

    private void syncNativeSelection() {
        WidgetSchematicBrowser list = this.listSupplier.get();
        WidgetFileBrowserBase.DirectoryEntry selected = list == null ? null : list.getLastSelectedEntry();
        Path selectedPath = selected != null
                && selected.getType() == WidgetFileBrowserBase.DirectoryEntryType.FILE
                ? selected.getFullPath() : null;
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
                return entry.getFullPath();
            }
        }
        Object navigation = readField(list, WidgetFileBrowserBase.class, "directoryNavigationWidget");
        if (navigation instanceof WidgetBase nav && nav.isMouseOver((int) mouseX, (int) mouseY)) {
            if (mouseX < nav.getX() + 20) {
                return this.rootDirectory;
            }
            return list.getCurrentDirectory().getParent();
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
     * 修正 malilib 列表最后一行被底部边框遮挡的问题。
     */
    public static void fixListBottomPadding(WidgetSchematicBrowser list) {
        if (list == null) {
            return;
        }
        try {
            Field paddingField = WidgetListBase.class.getDeclaredField("browserPaddingY");
            paddingField.setAccessible(true);
            if (paddingField.getInt(list) == 8) {
                return;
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
        return InputConstants.isKeyDown(Minecraft.getInstance().getWindow(), GLFW.GLFW_KEY_LEFT_CONTROL)
                || InputConstants.isKeyDown(Minecraft.getInstance().getWindow(), GLFW.GLFW_KEY_RIGHT_CONTROL);
    }

    private static boolean altDown() {
        return InputConstants.isKeyDown(Minecraft.getInstance().getWindow(), GLFW.GLFW_KEY_LEFT_ALT)
                || InputConstants.isKeyDown(Minecraft.getInstance().getWindow(), GLFW.GLFW_KEY_RIGHT_ALT);
    }

    private static boolean shiftDown() {
        return InputConstants.isKeyDown(Minecraft.getInstance().getWindow(), GLFW.GLFW_KEY_LEFT_SHIFT)
                || InputConstants.isKeyDown(Minecraft.getInstance().getWindow(), GLFW.GLFW_KEY_RIGHT_SHIFT);
    }

    private static int textWidth(String value) {
        return Minecraft.getInstance().font.width(value);
    }

    private static void drawTexture(GuiContext ctx, Identifier texture,
                                    int x, int y, int width, int height) {
        Pair<GpuTextureView, GpuSampler> pair = ctx.bindTexture(texture);
        if (pair == null) {
            return;
        }
        TextureSetup texSetup = TextureSetup.singleTexture(pair.getLeft(), pair.getRight());
        BlitRenderState blit = new BlitRenderState(
                RenderPipelines.GUI_TEXTURED,
                texSetup,
                new Matrix3x2f(),
                x, y, x + width, y + height,
                0.0f, 1.0f, 0.0f, 1.0f,
                0xFFFFFFFF,
                null
        );
        ctx.addSimpleElementToCurrentLayer(blit);
    }
}
//#elseif MC == 260200
package com.litematlist.gui;

import com.litematlist.LitematListMod;
import fi.dy.masa.litematica.gui.widgets.WidgetSchematicBrowser;
import fi.dy.masa.malilib.gui.GuiScrollBar;
import fi.dy.masa.malilib.gui.widgets.WidgetBase;
import fi.dy.masa.malilib.gui.widgets.WidgetDirectoryEntry;
import fi.dy.masa.malilib.gui.widgets.WidgetFileBrowserBase;
import fi.dy.masa.malilib.gui.widgets.WidgetListBase;
import fi.dy.masa.malilib.render.GuiContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.gui.BlitRenderState;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.resources.Identifier;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.textures.GpuSampler;
import com.mojang.blaze3d.textures.GpuTextureView;
import org.apache.commons.lang3.tuple.Pair;
import org.joml.Matrix3x2f;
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
 * 26.x 文件浏览器多选 / 拖拽复制与剪切 / 框选 / 删除到系统回收站支持。
 */
public class BrowserFileSelection21 {

    private static final Identifier CHOOSE_TRUE =
            Identifier.fromNamespaceAndPath("litematlist", "textures/gui/choose_true.png");
    private static final Identifier CHOOSE_FALSE =
            Identifier.fromNamespaceAndPath("litematlist", "textures/gui/choose_not.png");
    private static final int BOX_MAX_SIZE = 28;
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

    public void render(GuiContext ctx, int mouseX, int mouseY) {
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
            boolean checked = this.checkedFiles.contains(entry.getFullPath());
            int boxSize = boxSize(widget);
            drawTexture(ctx, checked ? CHOOSE_TRUE : CHOOSE_FALSE,
                    boxX(widget), boxY(widget), boxSize, boxSize);
        }

        if (this.rectangleSelecting) {
            this.rectangleCurrentX = mouseX;
            this.rectangleCurrentY = mouseY;
            int x1 = (int) Math.min(rectangleStartX, rectangleCurrentX);
            int y1 = (int) Math.min(rectangleStartY, rectangleCurrentY);
            int x2 = (int) Math.max(rectangleStartX, rectangleCurrentX);
            int y2 = (int) Math.max(rectangleStartY, rectangleCurrentY);
            ctx.fill(x1, y1, x2, y2, 0x40FFFFFF);
            ctx.fill(x1, y1, x2, y1 + 1, 0x90FFFFFF);
            ctx.fill(x1, y2 - 1, x2, y2, 0x90FFFFFF);
            ctx.fill(x1, y1, x1 + 1, y2, 0x90FFFFFF);
            ctx.fill(x2 - 1, y1, x2, y2, 0x90FFFFFF);
        }

        if (this.draggingChecked && !this.checkedFiles.isEmpty()) {
            String text = (shiftDown() ? "剪切 " : "复制 ") + this.checkedFiles.size() + " 个文件";
            int width = textWidth(text) + 8;
            ctx.fill(mouseX + 10, mouseY + 10, mouseX + 10 + width, mouseY + 22, 0xF0000000);
            ctx.drawString(Minecraft.getInstance().font, text, mouseX + 14, mouseY + 13, 0xFFFFFFFF);
        }

        if (this.confirmingDelete) {
            renderDeleteConfirm(ctx, mouseX, mouseY);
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
                Path path = entry.getFullPath();
                if (!this.checkedFiles.remove(path)) {
                    this.checkedFiles.add(path);
                }
                return true;
            }
        }
        for (WidgetDirectoryEntry widget : visibleEntryWidgets()) {
            WidgetFileBrowserBase.DirectoryEntry entry = widget.getDirectoryEntry();
            if (entry.getType() == WidgetFileBrowserBase.DirectoryEntryType.FILE
                    && this.checkedFiles.contains(entry.getFullPath())
                    && widget.isMouseOver((int) mouseX, (int) mouseY)) {
                this.pendingDragFile = entry.getFullPath();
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
                        this.checkedFiles.add(entry.getFullPath());
                    }
                }
                return true;
            }
            return true;
        }
        if (this.draggingChecked) {
            this.draggingChecked = false;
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

    private static int boxSize(WidgetDirectoryEntry widget) {
        return Math.max(8, Math.min(BOX_MAX_SIZE, widget.getHeight() - BOX_VERTICAL_MARGIN * 2));
    }

    private static int boxX(WidgetDirectoryEntry widget) {
        return widget.getX() + widget.getWidth() - boxSize(widget) - BOX_RIGHT_MARGIN;
    }

    private static int boxY(WidgetDirectoryEntry widget) {
        return widget.getY() + (widget.getHeight() - boxSize(widget)) / 2;
    }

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
        if (key == 256) {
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
                    targets.add(entry.getFullPath());
                }
            }
            WidgetFileBrowserBase.DirectoryEntry last = list.getLastSelectedEntry();
            if (last != null && last.getType() == WidgetFileBrowserBase.DirectoryEntryType.FILE) {
                targets.add(last.getFullPath());
            }
        }
        return new ArrayList<>(targets);
    }

    private void renderDeleteConfirm(GuiContext ctx, int mouseX, int mouseY) {
        Minecraft client = Minecraft.getInstance();
        int screenWidth = client.getWindow().getGuiScaledWidth();
        int screenHeight = client.getWindow().getGuiScaledHeight();
        ctx.fill(0, 0, screenWidth, screenHeight, 0x99000000);
        int left = (screenWidth - DELETE_PANEL_WIDTH) / 2;
        int top = (screenHeight - DELETE_PANEL_HEIGHT) / 2;
        ctx.fill(left, top, left + DELETE_PANEL_WIDTH, top + DELETE_PANEL_HEIGHT, 0xFF202020);
        ctx.fill(left, top, left + DELETE_PANEL_WIDTH, top + 1, 0xFF55FFFF);
        String message = com.litematlist.I18n.tr(
                "litematlist.delete.confirm_message", this.pendingDelete.size());
        ctx.drawString(client.font, message,
                left + (DELETE_PANEL_WIDTH - textWidth(message)) / 2,
                top + 26, 0xFFFFFFFF);

        int[] layout = deleteButtonLayout(screenWidth, screenHeight);
        drawButton(ctx, layout[0], layout[2], layout[3], 20,
                com.litematlist.I18n.tr("litematlist.button.cancel"),
                isInside(mouseX, mouseY, layout[0], layout[2], layout[3], 20));
        drawButton(ctx, layout[1], layout[2], layout[4], 20,
                com.litematlist.I18n.tr("litematlist.button.delete"),
                isInside(mouseX, mouseY, layout[1], layout[2], layout[4], 20));
    }

    private void handleDeleteConfirmClick(double mouseX, double mouseY) {
        Minecraft client = Minecraft.getInstance();
        int screenWidth = client.getWindow().getGuiScaledWidth();
        int screenHeight = client.getWindow().getGuiScaledHeight();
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

    private void drawButton(GuiContext ctx, int x, int y, int width, int height,
                            String label, boolean hovered) {
        ctx.fill(x, y, x + width, y + height, hovered ? 0xFF8B8B8B : 0xFF6E6E6E);
        ctx.fill(x, y, x + width, y + 1, 0xFF000000);
        ctx.fill(x, y + height - 1, x + width, y + height, 0xFF000000);
        ctx.fill(x, y, x + 1, y + height, 0xFF000000);
        ctx.fill(x + width - 1, y, x + width, y + height, 0xFF000000);
        ctx.drawCenteredString(Minecraft.getInstance().font, label, x + width / 2,
                y + (height - 8) / 2, 0xFFFFFFFF);
    }

    private static boolean isInside(int mouseX, int mouseY, int x, int y, int width, int height) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }

    private void syncNativeSelection() {
        WidgetSchematicBrowser list = this.listSupplier.get();
        WidgetFileBrowserBase.DirectoryEntry selected = list == null ? null : list.getLastSelectedEntry();
        Path selectedPath = selected != null
                && selected.getType() == WidgetFileBrowserBase.DirectoryEntryType.FILE
                ? selected.getFullPath() : null;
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
                return entry.getFullPath();
            }
        }
        Object navigation = readField(list, WidgetFileBrowserBase.class, "directoryNavigationWidget");
        if (navigation instanceof WidgetBase nav && nav.isMouseOver((int) mouseX, (int) mouseY)) {
            if (mouseX < nav.getX() + 20) {
                return this.rootDirectory;
            }
            return list.getCurrentDirectory().getParent();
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
     * 修正 malilib 列表最后一行被底部边框遮挡的问题。
     */
    public static void fixListBottomPadding(WidgetSchematicBrowser list) {
        if (list == null) {
            return;
        }
        try {
            Field paddingField = WidgetListBase.class.getDeclaredField("browserPaddingY");
            paddingField.setAccessible(true);
            if (paddingField.getInt(list) == 8) {
                return;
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
        return InputConstants.isKeyDown(Minecraft.getInstance().getWindow(), GLFW.GLFW_KEY_LEFT_CONTROL)
                || InputConstants.isKeyDown(Minecraft.getInstance().getWindow(), GLFW.GLFW_KEY_RIGHT_CONTROL);
    }

    private static boolean altDown() {
        return InputConstants.isKeyDown(Minecraft.getInstance().getWindow(), GLFW.GLFW_KEY_LEFT_ALT)
                || InputConstants.isKeyDown(Minecraft.getInstance().getWindow(), GLFW.GLFW_KEY_RIGHT_ALT);
    }

    private static boolean shiftDown() {
        return InputConstants.isKeyDown(Minecraft.getInstance().getWindow(), GLFW.GLFW_KEY_LEFT_SHIFT)
                || InputConstants.isKeyDown(Minecraft.getInstance().getWindow(), GLFW.GLFW_KEY_RIGHT_SHIFT);
    }

    private static int textWidth(String value) {
        return Minecraft.getInstance().font.width(value);
    }

    private static void drawTexture(GuiContext ctx, Identifier texture,
                                    int x, int y, int width, int height) {
        Pair<GpuTextureView, GpuSampler> pair = ctx.bindTexture(texture);
        if (pair == null) {
            return;
        }
        TextureSetup texSetup = TextureSetup.singleTexture(pair.getLeft(), pair.getRight());
        BlitRenderState blit = new BlitRenderState(
                RenderPipelines.GUI_TEXTURED,
                texSetup,
                new Matrix3x2f(),
                x, y, x + width, y + height,
                0.0f, 1.0f, 0.0f, 1.0f,
                0xFFFFFFFF,
                null
        );
        ctx.addSimpleElementToCurrentLayer(blit);
    }
}
//#else
package com.litematlist.gui;

import com.litematlist.LitematListMod;
import fi.dy.masa.litematica.gui.widgets.WidgetSchematicBrowser;
import fi.dy.masa.malilib.gui.GuiScrollBar;
import fi.dy.masa.malilib.gui.widgets.WidgetBase;
import fi.dy.masa.malilib.gui.widgets.WidgetDirectoryEntry;
import fi.dy.masa.malilib.gui.widgets.WidgetFileBrowserBase;
import fi.dy.masa.malilib.gui.widgets.WidgetListBase;
import fi.dy.masa.malilib.render.GuiContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.render.TextureSetup;
//#if MC == 260400
import net.minecraft.client.gui.GuiPipeline;
//#else
import net.minecraft.client.renderer.RenderPipelines;
//#endif
import net.minecraft.client.renderer.state.gui.BlitRenderState;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.resources.Identifier;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import org.apache.commons.lang3.tuple.Pair;
import org.joml.Matrix3x2f;

import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;

/**
 * 26.x 文件浏览器多选 / 拖拽复制与剪切 / 框选 / 删除到系统回收站支持。
 */
public class BrowserFileSelection21 {

    private static final Identifier CHOOSE_TRUE =
            Identifier.fromNamespaceAndPath("litematlist", "textures/gui/choose_true.png");
    private static final Identifier CHOOSE_FALSE =
            Identifier.fromNamespaceAndPath("litematlist", "textures/gui/choose_not.png");
    private static final int BOX_MAX_SIZE = 28;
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

    public void render(GuiContext ctx, int mouseX, int mouseY) {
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
            boolean checked = this.checkedFiles.contains(entry.getFullPath());
            int boxSize = boxSize(widget);
            drawTexture(ctx, checked ? CHOOSE_TRUE : CHOOSE_FALSE,
                    boxX(widget), boxY(widget), boxSize, boxSize);
        }

        if (this.rectangleSelecting) {
            this.rectangleCurrentX = mouseX;
            this.rectangleCurrentY = mouseY;
            int x1 = (int) Math.min(rectangleStartX, rectangleCurrentX);
            int y1 = (int) Math.min(rectangleStartY, rectangleCurrentY);
            int x2 = (int) Math.max(rectangleStartX, rectangleCurrentX);
            int y2 = (int) Math.max(rectangleStartY, rectangleCurrentY);
            ctx.fill(x1, y1, x2, y2, 0x40FFFFFF);
            ctx.fill(x1, y1, x2, y1 + 1, 0x90FFFFFF);
            ctx.fill(x1, y2 - 1, x2, y2, 0x90FFFFFF);
            ctx.fill(x1, y1, x1 + 1, y2, 0x90FFFFFF);
            ctx.fill(x2 - 1, y1, x2, y2, 0x90FFFFFF);
        }

        if (this.draggingChecked && !this.checkedFiles.isEmpty()) {
            String text = (shiftDown() ? "剪切 " : "复制 ") + this.checkedFiles.size() + " 个文件";
            int width = textWidth(text) + 8;
            ctx.fill(mouseX + 10, mouseY + 10, mouseX + 10 + width, mouseY + 22, 0xF0000000);
            ctx.drawString(Minecraft.getInstance().font, text, mouseX + 14, mouseY + 13, 0xFFFFFFFF);
        }

        if (this.confirmingDelete) {
            renderDeleteConfirm(ctx, mouseX, mouseY);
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
                Path path = entry.getFullPath();
                if (!this.checkedFiles.remove(path)) {
                    this.checkedFiles.add(path);
                }
                return true;
            }
        }
        for (WidgetDirectoryEntry widget : visibleEntryWidgets()) {
            WidgetFileBrowserBase.DirectoryEntry entry = widget.getDirectoryEntry();
            if (entry.getType() == WidgetFileBrowserBase.DirectoryEntryType.FILE
                    && this.checkedFiles.contains(entry.getFullPath())
                    && widget.isMouseOver((int) mouseX, (int) mouseY)) {
                this.pendingDragFile = entry.getFullPath();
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
                        this.checkedFiles.add(entry.getFullPath());
                    }
                }
                return true;
            }
            return true;
        }
        if (this.draggingChecked) {
            this.draggingChecked = false;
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

    private static int boxSize(WidgetDirectoryEntry widget) {
        return Math.max(8, Math.min(BOX_MAX_SIZE, widget.getHeight() - BOX_VERTICAL_MARGIN * 2));
    }

    private static int boxX(WidgetDirectoryEntry widget) {
        return widget.getX() + widget.getWidth() - boxSize(widget) - BOX_RIGHT_MARGIN;
    }

    private static int boxY(WidgetDirectoryEntry widget) {
        return widget.getY() + (widget.getHeight() - boxSize(widget)) / 2;
    }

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
        if (key == 256) {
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
                    targets.add(entry.getFullPath());
                }
            }
            WidgetFileBrowserBase.DirectoryEntry last = list.getLastSelectedEntry();
            if (last != null && last.getType() == WidgetFileBrowserBase.DirectoryEntryType.FILE) {
                targets.add(last.getFullPath());
            }
        }
        return new ArrayList<>(targets);
    }

    private void renderDeleteConfirm(GuiContext ctx, int mouseX, int mouseY) {
        Minecraft client = Minecraft.getInstance();
        int screenWidth = client.getWindow().getGuiScaledWidth();
        int screenHeight = client.getWindow().getGuiScaledHeight();
        ctx.fill(0, 0, screenWidth, screenHeight, 0x99000000);
        int left = (screenWidth - DELETE_PANEL_WIDTH) / 2;
        int top = (screenHeight - DELETE_PANEL_HEIGHT) / 2;
        ctx.fill(left, top, left + DELETE_PANEL_WIDTH, top + DELETE_PANEL_HEIGHT, 0xFF202020);
        ctx.fill(left, top, left + DELETE_PANEL_WIDTH, top + 1, 0xFF55FFFF);
        String message = com.litematlist.I18n.tr(
                "litematlist.delete.confirm_message", this.pendingDelete.size());
        ctx.drawString(client.font, message,
                left + (DELETE_PANEL_WIDTH - textWidth(message)) / 2,
                top + 26, 0xFFFFFFFF);

        int[] layout = deleteButtonLayout(screenWidth, screenHeight);
        drawButton(ctx, layout[0], layout[2], layout[3], 20,
                com.litematlist.I18n.tr("litematlist.button.cancel"),
                isInside(mouseX, mouseY, layout[0], layout[2], layout[3], 20));
        drawButton(ctx, layout[1], layout[2], layout[4], 20,
                com.litematlist.I18n.tr("litematlist.button.delete"),
                isInside(mouseX, mouseY, layout[1], layout[2], layout[4], 20));
    }

    private void handleDeleteConfirmClick(double mouseX, double mouseY) {
        Minecraft client = Minecraft.getInstance();
        int screenWidth = client.getWindow().getGuiScaledWidth();
        int screenHeight = client.getWindow().getGuiScaledHeight();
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

    private void drawButton(GuiContext ctx, int x, int y, int width, int height,
                            String label, boolean hovered) {
        ctx.fill(x, y, x + width, y + height, hovered ? 0xFF8B8B8B : 0xFF6E6E6E);
        ctx.fill(x, y, x + width, y + 1, 0xFF000000);
        ctx.fill(x, y + height - 1, x + width, y + height, 0xFF000000);
        ctx.fill(x, y, x + 1, y + height, 0xFF000000);
        ctx.fill(x + width - 1, y, x + width, y + height, 0xFF000000);
        ctx.drawCenteredString(Minecraft.getInstance().font, label, x + width / 2,
                y + (height - 8) / 2, 0xFFFFFFFF);
    }

    private static boolean isInside(int mouseX, int mouseY, int x, int y, int width, int height) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }

    private void syncNativeSelection() {
        WidgetSchematicBrowser list = this.listSupplier.get();
        WidgetFileBrowserBase.DirectoryEntry selected = list == null ? null : list.getLastSelectedEntry();
        Path selectedPath = selected != null
                && selected.getType() == WidgetFileBrowserBase.DirectoryEntryType.FILE
                ? selected.getFullPath() : null;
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
                return entry.getFullPath();
            }
        }
        Object navigation = readField(list, WidgetFileBrowserBase.class, "directoryNavigationWidget");
        if (navigation instanceof WidgetBase nav && nav.isMouseOver((int) mouseX, (int) mouseY)) {
            if (mouseX < nav.getX() + 20) {
                return this.rootDirectory;
            }
            return list.getCurrentDirectory().getParent();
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
     * 修正 malilib 列表最后一行被底部边框遮挡的问题。
     */
    public static void fixListBottomPadding(WidgetSchematicBrowser list) {
        if (list == null) {
            return;
        }
        try {
            Field paddingField = WidgetListBase.class.getDeclaredField("browserPaddingY");
            paddingField.setAccessible(true);
            if (paddingField.getInt(list) == 8) {
                return;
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
        return Minecraft.getInstance().hasControlDown();
    }

    private static boolean altDown() {
        return Minecraft.getInstance().hasAltDown();
    }

    private static boolean shiftDown() {
        return Minecraft.getInstance().hasShiftDown();
    }

    private static int textWidth(String value) {
        return Minecraft.getInstance().font.width(value);
    }

    private static void drawTexture(GuiContext ctx, Identifier texture,
                                    int x, int y, int width, int height) {
        Pair<GpuTextureView, GpuSampler> pair = ctx.bindTexture(texture);
        if (pair == null) {
            return;
        }
        TextureSetup texSetup = TextureSetup.singleTexture(pair.getLeft(), pair.getRight());
        BlitRenderState blit = new BlitRenderState(
//#if MC == 260400
                GuiPipeline.TEXTURED,
//#else
                RenderPipelines.GUI_TEXTURED,
//#endif
                texSetup,
                new Matrix3x2f(),
                x, y, x + width, y + height,
                0.0f, 1.0f, 0.0f, 1.0f,
                0xFFFFFFFF,
                null
        );
        ctx.addSimpleElementToCurrentLayer(blit);
    }
}
//#endif
