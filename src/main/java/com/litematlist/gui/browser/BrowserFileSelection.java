package com.litematlist.gui.browser;

import com.litematlist.LitematListMod;
import com.litematlist.gui.MaterialListScreen;
import com.litematlist.util.I18n;
//#if MC < 260300
import com.mojang.blaze3d.platform.InputConstants;
//#endif
//#if MC < 12001
//$$ import com.mojang.blaze3d.systems.RenderSystem;
//$$ import com.mojang.blaze3d.vertex.PoseStack;
//#elseif MC >= 260102 && MC < 260300
//$$ import com.mojang.blaze3d.textures.GpuSampler;
//$$ import com.mojang.blaze3d.textures.GpuTextureView;
//#elseif MC >= 260300
//$$ import com.mojang.renderpearl.api.textures.GpuSampler;
//$$ import com.mojang.renderpearl.api.textures.GpuTextureView;
//#endif

import fi.dy.masa.litematica.gui.widgets.WidgetSchematicBrowser;
import fi.dy.masa.malilib.gui.GuiScrollBar;
import fi.dy.masa.malilib.gui.widgets.WidgetBase;
import fi.dy.masa.malilib.gui.widgets.WidgetDirectoryEntry;
import fi.dy.masa.malilib.gui.widgets.WidgetFileBrowserBase;
import fi.dy.masa.malilib.gui.widgets.WidgetListBase;
//#if MC >= 260102
//$$ import fi.dy.masa.malilib.render.GuiContext;
//#endif

import net.minecraft.client.Minecraft;
//#if MC >= 12001 && MC < 260102
import net.minecraft.client.gui.GuiGraphics;
//#elseif MC < 12001
//$$ import net.minecraft.client.gui.GuiComponent;
//#endif
//#if MC == 12104
//$$ import net.minecraft.client.renderer.RenderType;
//#elseif MC == 260400
//$$ import net.minecraft.client.gui.GuiPipeline;
//#endif
//#if MC >= 260102
//$$ import net.minecraft.client.gui.render.TextureSetup;
//#endif
//#if MC >= 12108 && MC < 260400
import net.minecraft.client.renderer.RenderPipelines;
//#endif
//#if MC < 12111
import net.minecraft.resources.ResourceLocation;
//#elseif MC >= 260102
//$$ import net.minecraft.client.renderer.state.gui.BlitRenderState;
//#endif
//#if MC >= 12111
//$$ import net.minecraft.resources.Identifier;
//#endif

//#if MC >= 260102
//$$ import org.apache.commons.lang3.tuple.Pair;
//$$ import org.joml.Matrix3x2f;
//#endif
//#if MC < 260300
import org.lwjgl.glfw.GLFW;
//#endif

import java.awt.Desktop;
//#if MC < 12108
//$$ import java.io.File;
//#endif
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

//#if MC < 260102
/**
 * 文件浏览器多选 / 拖拽复制与剪切 / 框选 / 删除到系统回收站支持。
 * 通过 {@code Object drawContext} 与版本分支兼容 1.17.1 ~ 1.21.11 的 GUI 绘制 API。
 */
//#else
//$$ /**
 //$$ * 26.x 文件浏览器多选 / 拖拽复制与剪切 / 框选 / 删除到系统回收站支持。
 //$$ */
//#endif
public class BrowserFileSelection {
//#if MC < 260200

//#endif
//#if MC < 12111
    private static final ResourceLocation CHOOSE_TRUE;
    private static final ResourceLocation CHOOSE_FALSE;
//#elseif MC == 12111
    //$$ private static final Identifier CHOOSE_TRUE;
    //$$ private static final Identifier CHOOSE_FALSE;
//#endif
//#if MC < 260102

    static {
//#endif
//#if MC >= 12101 && MC < 260102
        CHOOSE_TRUE =
//#elseif MC == 11701
        //$$ CHOOSE_TRUE = new ResourceLocation("litematlist", "textures/gui/choose_true.png");
        //$$ CHOOSE_FALSE = new ResourceLocation("litematlist", "textures/gui/choose_not.png");
//#elseif MC >= 11904 && MC < 12101
        //$$ CHOOSE_TRUE = ResourceLocation.tryBuild("litematlist", "textures/gui/choose_true.png");
        //$$ CHOOSE_FALSE = ResourceLocation.tryBuild("litematlist", "textures/gui/choose_not.png");
//#endif
//#if MC >= 12101 && MC < 12111
                ResourceLocation.fromNamespaceAndPath(
                        "litematlist", "textures/gui/choose_true.png");
//#elseif MC == 12111
                //$$ Identifier.fromNamespaceAndPath("litematlist", "textures/gui/choose_true.png");
//#endif
//#if MC >= 12101 && MC < 260102
        CHOOSE_FALSE =
//#endif
//#if MC >= 12101 && MC < 12111
                ResourceLocation.fromNamespaceAndPath("litematlist", "textures/gui/choose_not.png");
//#elseif MC == 12111
                //$$ Identifier.fromNamespaceAndPath("litematlist", "textures/gui/choose_not.png");
//#endif
//#if MC < 260102
    }
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111 || MC == 260200 || MC == 260300 || MC == 260400

//#endif
//#if MC >= 260102
    //$$ private static final Identifier CHOOSE_TRUE =
            //$$ Identifier.fromNamespaceAndPath("litematlist", "textures/gui/choose_true.png");
    //$$ private static final Identifier CHOOSE_FALSE =
            //$$ Identifier.fromNamespaceAndPath("litematlist", "textures/gui/choose_not.png");
//#endif
    private static final int BOX_MAX_SIZE = 28;
//#if MC < 260102

//#endif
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
//#if MC < 260102

    /** 上一次已同步的投影原生选中文件，用于把勾选迁移到新选中的文件 */
//#endif
    private Path lastNativeSelection;

    private boolean rectangleSelecting;
    private double rectangleStartX;
    private double rectangleStartY;
    private double rectangleCurrentX;
    private double rectangleCurrentY;

    private boolean draggingChecked;
    private Path dragStartFile;

    private Path pendingDragFile;
    private long pendingDragStartTime;
    private long lastAutoScrollTime;

    private boolean confirmingDelete;
    private final List<Path> pendingDelete = new ArrayList<>();

    public BrowserFileSelection(Supplier<WidgetSchematicBrowser> listSupplier, Path rootDirectory) {
        this.listSupplier = listSupplier;
        this.rootDirectory = rootDirectory;
    }

    public void clearSelection() {
        this.checkedFiles.clear();
    }

//#if MC < 260102
    public void render(Object drawContext, int mouseX, int mouseY) {
//#else
    //$$ public void render(GuiContext ctx, int mouseX, int mouseY) {
//#endif
        syncNativeSelection();
        List<WidgetDirectoryEntry> widgets = visibleEntryWidgets();
        if (!this.draggingChecked
                && this.pendingDragFile != null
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
//#if MC < 260102
            boolean checked = this.checkedFiles.contains(fullPath(entry));
//#else
            //$$ boolean checked = this.checkedFiles.contains(entry.getFullPath());
//#endif
            int boxSize = boxSize(widget);
            drawTexture(
//#if MC < 260102
                    drawContext,
//#else
                    //$$ ctx,
//#endif
                    checked ? CHOOSE_TRUE : CHOOSE_FALSE,
                    boxX(widget),
                    boxY(widget),
                    boxSize,
                    boxSize);
        }

        if (this.rectangleSelecting) {
            this.rectangleCurrentX = mouseX;
            this.rectangleCurrentY = mouseY;
            int x1 = (int) Math.min(rectangleStartX, rectangleCurrentX);
            int y1 = (int) Math.min(rectangleStartY, rectangleCurrentY);
            int x2 = (int) Math.max(rectangleStartX, rectangleCurrentX);
            int y2 = (int) Math.max(rectangleStartY, rectangleCurrentY);
//#if MC < 260102
            fill(drawContext, x1, y1, x2, y2, 0x40FFFFFF);
            fill(drawContext, x1, y1, x2, y1 + 1, 0x90FFFFFF);
            fill(drawContext, x1, y2 - 1, x2, y2, 0x90FFFFFF);
            fill(drawContext, x1, y1, x1 + 1, y2, 0x90FFFFFF);
            fill(drawContext, x2 - 1, y1, x2, y2, 0x90FFFFFF);
//#else
            //$$ ctx.fill(x1, y1, x2, y2, 0x40FFFFFF);
            //$$ ctx.fill(x1, y1, x2, y1 + 1, 0x90FFFFFF);
            //$$ ctx.fill(x1, y2 - 1, x2, y2, 0x90FFFFFF);
            //$$ ctx.fill(x1, y1, x1 + 1, y2, 0x90FFFFFF);
            //$$ ctx.fill(x2 - 1, y1, x2, y2, 0x90FFFFFF);
//#endif
        }

        if (this.draggingChecked && !this.checkedFiles.isEmpty()) {
//#if MC < 260102
            // 实时读取 Shift：拖拽途中按下/松开都能立即切换剪切与复制
//#endif
            String text = (shiftDown() ? "剪切 " : "复制 ") + this.checkedFiles.size() + " 个文件";
            int width = textWidth(text) + 8;
//#if MC < 260102
            fill(
                    drawContext,
                    mouseX + 10,
                    mouseY + 10,
                    mouseX + 10 + width,
                    mouseY + 22,
                    0xF0000000);
            text(drawContext, text, mouseX + 14, mouseY + 13, 0xFFFFFFFF, false);
//#else
            //$$ ctx.fill(mouseX + 10, mouseY + 10, mouseX + 10 + width, mouseY + 22, 0xF0000000);
            //$$ ctx.drawString(
                    //$$ Minecraft.getInstance().font, text, mouseX + 14, mouseY + 13, 0xFFFFFFFF);
//#endif
        }

        if (this.confirmingDelete) {
//#if MC < 260102
            renderDeleteConfirm(drawContext, mouseX, mouseY);
//#else
            //$$ renderDeleteConfirm(ctx, mouseX, mouseY);
//#endif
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
        if (ctrlDown()
                && altDown()
                && button == 0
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
            if (mouseX >= boxX
                    && mouseX < boxX + boxSize
                    && mouseY >= boxY
                    && mouseY < boxY + boxSize) {
//#if MC < 260102
                Path path = fullPath(entry);
//#else
                //$$ Path path = entry.getFullPath();
//#endif
                if (!this.checkedFiles.remove(path)) {
                    this.checkedFiles.add(path);
                }
                return true;
            }
        }
        for (WidgetDirectoryEntry widget : visibleEntryWidgets()) {
            WidgetFileBrowserBase.DirectoryEntry entry = widget.getDirectoryEntry();
            if (entry.getType() == WidgetFileBrowserBase.DirectoryEntryType.FILE
//#if MC < 260102
                    && this.checkedFiles.contains(fullPath(entry))
//#else
                    //$$ && this.checkedFiles.contains(entry.getFullPath())
//#endif
                    && widget.isMouseOver((int) mouseX, (int) mouseY)) {
//#if MC < 260102
                this.pendingDragFile = fullPath(entry);
//#else
                //$$ this.pendingDragFile = entry.getFullPath();
//#endif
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
                            && intersects(
                                    x1,
                                    y1,
                                    x2,
                                    y2,
                                    widget.getX(),
                                    widget.getY(),
                                    widget.getWidth(),
                                    widget.getHeight())) {
//#if MC < 260102
                        this.checkedFiles.add(fullPath(entry));
//#else
                        //$$ this.checkedFiles.add(entry.getFullPath());
//#endif
                    }
                }
                return true;
            }
            return true;
        }
        if (this.draggingChecked) {
            this.draggingChecked = false;
//#if MC < 260102
            // 以松开鼠标这一瞬间的 Shift 状态为准，松开后立即恢复复制
//#endif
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

//#if MC < 260102
    /** 复选框尺寸随行高收缩，保证图标上下与行边缘留出间距 */
//#endif
    private static int boxSize(WidgetDirectoryEntry widget) {
        return Math.max(8, Math.min(BOX_MAX_SIZE, widget.getHeight() - BOX_VERTICAL_MARGIN * 2));
    }

    private static int boxX(WidgetDirectoryEntry widget) {
        return widget.getX() + widget.getWidth() - boxSize(widget) - BOX_RIGHT_MARGIN;
    }

    private static int boxY(WidgetDirectoryEntry widget) {
        return widget.getY() + (widget.getHeight() - boxSize(widget)) / 2;
    }

//#if MC < 260102
    /** 拖拽到列表可视范围上方/下方时自动滚动，便于把文件拖到屏幕外的目录 */
//#endif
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

//#if MC < 260102
    /** 是否有可删除的文件（复选框勾选 + 投影原生左键选中） */
//#endif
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

//#if MC < 260102
    /** 打开删除确认弹窗，返回是否真的存在待删除文件 */
//#endif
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
//#if MC < 260102
                    targets.add(fullPath(entry));
//#else
                    //$$ targets.add(entry.getFullPath());
//#endif
                }
            }
            WidgetFileBrowserBase.DirectoryEntry last = list.getLastSelectedEntry();
            if (last != null && last.getType() == WidgetFileBrowserBase.DirectoryEntryType.FILE) {
//#if MC < 260102
                targets.add(fullPath(last));
//#else
                //$$ targets.add(last.getFullPath());
//#endif
            }
        }
        return new ArrayList<>(targets);
    }

//#if MC < 260102
    private void renderDeleteConfirm(Object drawContext, int mouseX, int mouseY) {
//#else
    //$$ private void renderDeleteConfirm(GuiContext ctx, int mouseX, int mouseY) {
//#endif
        Minecraft client = Minecraft.getInstance();
        int screenWidth = client.getWindow().getGuiScaledWidth();
        int screenHeight = client.getWindow().getGuiScaledHeight();
//#if MC < 260102
        fill(drawContext, 0, 0, screenWidth, screenHeight, 0x99000000);
//#else
        //$$ ctx.fill(0, 0, screenWidth, screenHeight, 0x99000000);
//#endif
        int left = (screenWidth - DELETE_PANEL_WIDTH) / 2;
        int top = (screenHeight - DELETE_PANEL_HEIGHT) / 2;
//#if MC < 260102
        fill(
                drawContext,
                left,
                top,
                left + DELETE_PANEL_WIDTH,
                top + DELETE_PANEL_HEIGHT,
                0xFF202020);
        fill(drawContext, left, top, left + DELETE_PANEL_WIDTH, top + 1, 0xFF55FFFF);
//#else
        //$$ ctx.fill(left, top, left + DELETE_PANEL_WIDTH, top + DELETE_PANEL_HEIGHT, 0xFF202020);
        //$$ ctx.fill(left, top, left + DELETE_PANEL_WIDTH, top + 1, 0xFF55FFFF);
//#endif
        String message = I18n.tr("litematlist.delete.confirm_message", this.pendingDelete.size());
//#if MC < 260102
        text(
                drawContext,
//#else
        //$$ ctx.drawString(
                //$$ client.font,
//#endif
                message,
                left + (DELETE_PANEL_WIDTH - textWidth(message)) / 2,
                top + 26,
//#if MC < 260102
                0xFFFFFFFF,
                false);
//#else
                //$$ 0xFFFFFFFF);
//#endif

        int[] layout = deleteButtonLayout(screenWidth, screenHeight);
        drawButton(
//#if MC < 260102
                drawContext,
//#else
                //$$ ctx,
//#endif
                layout[0],
                layout[2],
                layout[3],
                20,
                I18n.tr("litematlist.button.cancel"),
                isInside(mouseX, mouseY, layout[0], layout[2], layout[3], 20));
        drawButton(
//#if MC < 260102
                drawContext,
//#else
                //$$ ctx,
//#endif
                layout[1],
                layout[2],
                layout[4],
                20,
                I18n.tr("litematlist.button.delete"),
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

//#if MC < 260102
    /** 返回 {取消按钮X, 删除按钮X, 按钮Y, 取消宽度, 删除宽度} */
//#endif
    private static int[] deleteButtonLayout(int screenWidth, int screenHeight) {
        String cancel = I18n.tr("litematlist.button.cancel");
        String delete = I18n.tr("litematlist.button.delete");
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
        return new int[] {startX, startX + cancelWidth + gap, buttonY, cancelWidth, deleteWidth};
    }

    private void confirmDelete() {
        List<Path> targets = new ArrayList<>(this.pendingDelete);
        int deleted = recycleFiles(targets);

        this.confirmingDelete = false;
        this.pendingDelete.clear();
        this.checkedFiles.clear();
        this.lastNativeSelection = null;
        WidgetSchematicBrowser list = this.listSupplier.get();
        if (list != null) {
            list.refreshEntries();
        }
    }

//#if MC < 260102
    /** Windows 使用 PowerShell 调用 Microsoft.VisualBasic 移入回收站；其他系统回退到 Desktop */
//#endif
    private static int recycleFiles(List<Path> paths) {
        if (paths.isEmpty()) {
            return 0;
        }
        if (isWindows()) {
            runPowerShellRecycle(paths);
        } else {
            for (Path path : paths) {
                try {
                    Desktop desktop = Desktop.getDesktop();
                    if (desktop.isSupported(Desktop.Action.MOVE_TO_TRASH)) {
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
        return System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win");
    }

    private static void runPowerShellRecycle(List<Path> paths) {
        try {
            StringBuilder script =
                    new StringBuilder("Add-Type -AssemblyName Microsoft.VisualBasic;");
            for (Path path : paths) {
                String escaped = path.toAbsolutePath().toString().replace("'", "''");
                script.append("try{[Microsoft.VisualBasic.FileIO.FileSystem]::DeleteFile('")
                        .append(escaped)
                        .append("','OnlyErrorDialogs','SendToRecycleBin')}catch{};");
            }
            Process process =
                    new ProcessBuilder(
                                    "powershell.exe",
                                    "-NoProfile",
                                    "-NonInteractive",
                                    "-WindowStyle",
                                    "Hidden",
                                    "-Command",
                                    script.toString())
                            .redirectErrorStream(true)
                            .start();
            boolean finished = process.waitFor(20, TimeUnit.SECONDS);
            if (!finished) {
                process.destroyForcibly();
                LitematListMod.LOGGER.warn("[BrowserFileSelection] 回收站命令执行超时");
                return;
            }
            byte[] output = process.getInputStream().readAllBytes();
            if (output.length > 0) {
                LitematListMod.LOGGER.warn(
                        "[BrowserFileSelection] 回收站命令输出: {}",
                        new String(output, StandardCharsets.UTF_8).trim());
            }
        } catch (Exception e) {
            LitematListMod.LOGGER.warn("[BrowserFileSelection] 调用系统回收站失败", e);
        }
    }

    private void drawButton(
//#if MC < 260102
            Object drawContext,
            int x,
            int y,
            int width,
            int height,
            String label,
            boolean hovered) {
        fill(drawContext, x, y, x + width, y + height, hovered ? 0xFF8B8B8B : 0xFF6E6E6E);
        fill(drawContext, x, y, x + width, y + 1, 0xFF000000);
        fill(drawContext, x, y + height - 1, x + width, y + height, 0xFF000000);
        fill(drawContext, x, y, x + 1, y + height, 0xFF000000);
        fill(drawContext, x + width - 1, y, x + width, y + height, 0xFF000000);
        text(
                drawContext,
//#else
            //$$ GuiContext ctx, int x, int y, int width, int height, String label, boolean hovered) {
        //$$ ctx.fill(x, y, x + width, y + height, hovered ? 0xFF8B8B8B : 0xFF6E6E6E);
        //$$ ctx.fill(x, y, x + width, y + 1, 0xFF000000);
        //$$ ctx.fill(x, y + height - 1, x + width, y + height, 0xFF000000);
        //$$ ctx.fill(x, y, x + 1, y + height, 0xFF000000);
        //$$ ctx.fill(x + width - 1, y, x + width, y + height, 0xFF000000);
        //$$ ctx.drawCenteredString(
                //$$ Minecraft.getInstance().font,
//#endif
                label,
//#if MC < 260102
                x + (width - textWidth(label)) / 2,
//#else
                //$$ x + width / 2,
//#endif
                y + (height - 8) / 2,
//#if MC < 260102
                0xFFFFFFFF,
                true);
//#else
                //$$ 0xFFFFFFFF);
//#endif
    }

    private static boolean isInside(int mouseX, int mouseY, int x, int y, int width, int height) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }

//#if MC < 260102
    /** 投影列表原生选中变化时，把复选框迁移到新选中的文件上 */
//#endif
    private void syncNativeSelection() {
        WidgetSchematicBrowser list = this.listSupplier.get();
        WidgetFileBrowserBase.DirectoryEntry selected =
                list == null ? null : list.getLastSelectedEntry();
        Path selectedPath =
                selected != null
                                && selected.getType()
                                        == WidgetFileBrowserBase.DirectoryEntryType.FILE
//#if MC < 260102
                        ? fullPath(selected)
//#else
                        //$$ ? selected.getFullPath()
//#endif
                        : null;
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
//#if MC < 260102
                return fullPath(entry);
//#else
                //$$ return entry.getFullPath();
//#endif
            }
        }
        Object navigation =
                readField(list, WidgetFileBrowserBase.class, "directoryNavigationWidget");
        if (navigation instanceof WidgetBase nav && nav.isMouseOver((int) mouseX, (int) mouseY)) {
            if (mouseX < nav.getX() + 20) {
                return this.rootDirectory;
            }
//#if MC >= 12108
            return list.getCurrentDirectory().getParent();
//#else
            //$$ File current = list.getCurrentDirectory();
            //$$ File parent = current == null ? null : current.getParentFile();
            //$$ return parent == null ? null : parent.toPath();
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

//#if MC < 260102
    /**
     * 修正 malilib 列表最后一行被底部边框遮挡的问题：
     * 行布局使用 browserPaddingY=4，而绘制区域底部预留 8px，导致最后一行被裁掉。
     * 将行布局的上下留白改为 8px，并把列表高度缩短 4px 保留边框间距。
     */
//#else
    //$$ /**
     //$$ * 修正 malilib 列表最后一行被底部边框遮挡的问题。
     //$$ */
//#endif
    public static void fixListBottomPadding(WidgetSchematicBrowser list) {
        if (list == null) {
            return;
        }
        try {
            Field paddingField = WidgetListBase.class.getDeclaredField("browserPaddingY");
            paddingField.setAccessible(true);
            if (paddingField.getInt(list) == 8) {
//#if MC < 260102
                return; // 已调整过，避免重复缩短高度
//#else
                //$$ return;
//#endif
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

    private static boolean intersects(
            int x1, int y1, int x2, int y2, int rx, int ry, int rw, int rh) {
        return x1 < rx + rw && x2 > rx && y1 < ry + rh && y2 > ry;
    }

    private static boolean ctrlDown() {
//#if MC < 260102
        Minecraft mc = Minecraft.getInstance();
//#endif
//#if MC < 12110
        //$$ return InputConstants.isKeyDown(mc.getWindow().getWindow(), GLFW.GLFW_KEY_LEFT_CONTROL)
//#elseif MC >= 260102 && MC < 260300
        //$$ return InputConstants.isKeyDown(
                        //$$ Minecraft.getInstance().getWindow(), GLFW.GLFW_KEY_LEFT_CONTROL)
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 260102 || MC == 260200
                //$$ || InputConstants.isKeyDown(
//#endif
//#if MC >= 12110 && MC < 260102
        return InputConstants.isKeyDown(mc.getWindow(), GLFW.GLFW_KEY_LEFT_CONTROL)
                || InputConstants.isKeyDown(mc.getWindow(), GLFW.GLFW_KEY_RIGHT_CONTROL);
//#elseif MC < 12110
                        //$$ mc.getWindow().getWindow(), GLFW.GLFW_KEY_RIGHT_CONTROL);
//#elseif MC >= 260102 && MC < 260300
                        //$$ Minecraft.getInstance().getWindow(), GLFW.GLFW_KEY_RIGHT_CONTROL);
//#else
        //$$ return Minecraft.getInstance().hasControlDown();
//#endif
    }

    private static boolean altDown() {
//#if MC < 260102
        Minecraft mc = Minecraft.getInstance();
//#endif
//#if MC >= 12110 && MC < 260102
        return InputConstants.isKeyDown(mc.getWindow(), GLFW.GLFW_KEY_LEFT_ALT)
                || InputConstants.isKeyDown(mc.getWindow(), GLFW.GLFW_KEY_RIGHT_ALT);
//#elseif MC < 12110
        //$$ return InputConstants.isKeyDown(mc.getWindow().getWindow(), GLFW.GLFW_KEY_LEFT_ALT)
                //$$ || InputConstants.isKeyDown(mc.getWindow().getWindow(), GLFW.GLFW_KEY_RIGHT_ALT);
//#elseif MC >= 260102 && MC < 260300
        //$$ return InputConstants.isKeyDown(Minecraft.getInstance().getWindow(), GLFW.GLFW_KEY_LEFT_ALT)
                //$$ || InputConstants.isKeyDown(
                        //$$ Minecraft.getInstance().getWindow(), GLFW.GLFW_KEY_RIGHT_ALT);
//#else
        //$$ return Minecraft.getInstance().hasAltDown();
//#endif
    }

    private static boolean shiftDown() {
//#if MC < 260102
        Minecraft mc = Minecraft.getInstance();
//#endif
//#if MC >= 12110 && MC < 260102
        return InputConstants.isKeyDown(mc.getWindow(), GLFW.GLFW_KEY_LEFT_SHIFT)
                || InputConstants.isKeyDown(mc.getWindow(), GLFW.GLFW_KEY_RIGHT_SHIFT);
//#elseif MC < 12110
        //$$ return InputConstants.isKeyDown(mc.getWindow().getWindow(), GLFW.GLFW_KEY_LEFT_SHIFT)
                //$$ || InputConstants.isKeyDown(mc.getWindow().getWindow(), GLFW.GLFW_KEY_RIGHT_SHIFT);
//#endif
//#if MC < 260102
    }

    private static Path fullPath(WidgetFileBrowserBase.DirectoryEntry entry) {
//#endif
//#if MC >= 12108 && MC < 260102
        return entry.getFullPath();
//#elseif MC < 12108
        //$$ return entry.getFullPath().toPath();
//#elseif MC >= 260102 && MC < 260300
        //$$ return InputConstants.isKeyDown(
                        //$$ Minecraft.getInstance().getWindow(), GLFW.GLFW_KEY_LEFT_SHIFT)
                //$$ || InputConstants.isKeyDown(
                        //$$ Minecraft.getInstance().getWindow(), GLFW.GLFW_KEY_RIGHT_SHIFT);
//#else
        //$$ return Minecraft.getInstance().hasShiftDown();
//#endif
    }

    private static int textWidth(String value) {
        return Minecraft.getInstance().font.width(value);
    }

//#if MC < 260102
    private static void fill(Object drawContext, int x1, int y1, int x2, int y2, int color) {
        if (x1 == x2 || y1 == y2) {
            return;
        }
//#endif
//#if MC >= 12001 && MC < 260102
        ((GuiGraphics) drawContext).fill(x1, y1, x2, y2, color);
//#elseif MC < 12001
        //$$ GuiComponent.fill((PoseStack) drawContext, x1, y1, x2, y2, color);
//#endif
//#if MC < 260102
    }

    private static void text(
            Object drawContext, String value, int x, int y, int color, boolean shadow) {
        Minecraft client = Minecraft.getInstance();
//#endif
//#if MC >= 12001 && MC < 260102
        ((GuiGraphics) drawContext).drawString(client.font, value, x, y, color, shadow);
//#elseif MC < 12001
        //$$ if (shadow) {
            //$$ client.font.drawShadow((PoseStack) drawContext, value, x, y, color);
        //$$ } else {
            //$$ client.font.draw((PoseStack) drawContext, value, x, y, color);
        //$$ }
//#endif
//#if MC < 260102
    }

//#endif
    private static void drawTexture(
//#if MC < 12111
            Object drawContext, ResourceLocation texture, int x, int y, int width, int height) {
//#endif
//#if MC < 12001
        //$$ RenderSystem.setShaderTexture(0, texture);
        //$$ GuiComponent.blit((PoseStack) drawContext, x, y, 0.0F, 0.0F, width, height, width, height);
//#elseif MC >= 12001 && MC < 12104
        //$$ ((GuiGraphics) drawContext).blit(texture, x, y, 0.0F, 0.0F, width, height, width, height);
//#elseif MC == 12111
            //$$ Object drawContext, Identifier texture, int x, int y, int width, int height) {
//#endif
//#if MC >= 12104 && MC < 260102
        ((GuiGraphics) drawContext)
                .blit(
//#endif
//#if MC == 12104
                        //$$ RenderType::guiTextured,
//#elseif MC >= 260102
            //$$ GuiContext ctx, Identifier texture, int x, int y, int width, int height) {
        //$$ Pair<GpuTextureView, GpuSampler> pair = ctx.bindTexture(texture);
        //$$ if (pair == null) {
            //$$ return;
        //$$ }
        //$$ TextureSetup texSetup = TextureSetup.singleTexture(pair.getLeft(), pair.getRight());
        //$$ BlitRenderState blit =
                //$$ new BlitRenderState(
//#endif
//#if MC >= 12108 && MC < 260400
                        RenderPipelines.GUI_TEXTURED,
//#endif
//#if MC >= 12104 && MC < 260102
                        texture,
//#elseif MC == 260400
                        //$$ GuiPipeline.TEXTURED,
//#endif
//#if MC >= 260102
                        //$$ texSetup,
                        //$$ new Matrix3x2f(),
//#endif
//#if MC >= 12104
                        x,
                        y,
//#endif
//#if MC >= 12104 && MC < 260102
                        0.0F,
                        0.0F,
                        width,
                        height,
                        width,
                        height);
//#elseif MC >= 260102
                        //$$ x + width,
                        //$$ y + height,
                        //$$ 0.0f,
                        //$$ 1.0f,
                        //$$ 0.0f,
                        //$$ 1.0f,
                        //$$ 0xFFFFFFFF,
                        //$$ null);
        //$$ ctx.addSimpleElementToCurrentLayer(blit);
//#endif
    }
}
