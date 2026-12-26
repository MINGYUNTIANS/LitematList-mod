package com.litematlist.gui;

import com.litematlist.LitematListMod;
import com.litematlist.gui.MaterialDataStore.RawMaterialEntry;
import com.litematlist.util.I18n;
//#if MC < 12001
//$$ import com.mojang.blaze3d.vertex.PoseStack;
//#endif

import fi.dy.masa.malilib.gui.GuiBase;
import fi.dy.masa.malilib.gui.button.ButtonGeneric;
import fi.dy.masa.malilib.gui.button.IButtonActionListener;
//#if MC == 260102
//$$ import fi.dy.masa.malilib.render.GuiContext;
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
//#if MC == 260102
//$$ import net.minecraft.core.Holder;
//#endif
//#if MC >= 11904
import net.minecraft.core.registries.BuiltInRegistries;
//#endif
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
//#if MC == 11701
//$$ import net.minecraft.network.chat.TextComponent;
//#endif
//#if MC < 12111
import net.minecraft.resources.ResourceLocation;
//#else
//$$ import net.minecraft.resources.Identifier;
//#endif
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.io.BufferedWriter;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 冗余列表界面：显示原材料溯源过程中多出来的物品。
 */
public class RedundancyListScreen extends GuiBase {

    private final GuiBase parent;
    private final String schematicName;
    private final Path filePath;
    private final String pathKey;
    private List<RawMaterialEntry> redundancyItems = new ArrayList<>();
    private int scrollOffset = 0;
    private static final int ROW_HEIGHT = 22;
    private static final int LIST_TOP = 50;
    private int visibleRows;

    public RedundancyListScreen(GuiBase parent, String schematicName, Path filePath) {
        super();
        this.parent = parent;
        this.schematicName = schematicName;
        this.filePath = filePath;
        this.pathKey = filePath != null ? filePath.toString() : schematicName;
        this.title = I18n.tr("litematlist.title.redundancy_list", schematicName);
    }

    @Override
    public void initGui() {
        super.initGui();
        this.visibleRows = (this.height - 100) / ROW_HEIGHT;

        List<RawMaterialEntry> stored = MaterialDataStore.rawMaterialRedundancy.get(pathKey);
        this.redundancyItems = stored != null ? stored : new ArrayList<>();

        int exportY = 18;
        ButtonGeneric exportTxtBtn =
                new ButtonGeneric(20, exportY, 70, 20, I18n.tr("litematlist.button.export_txt"));
        exportTxtBtn.setRenderDefaultBackground(true);
        this.addButton(exportTxtBtn, (IButtonActionListener) (b, mb) -> exportRedundancy("txt"));

        ButtonGeneric exportJsonBtn =
                new ButtonGeneric(94, exportY, 70, 20, I18n.tr("litematlist.button.export_json"));
        exportJsonBtn.setRenderDefaultBackground(true);
        this.addButton(exportJsonBtn, (IButtonActionListener) (b, mb) -> exportRedundancy("json"));

        ButtonGeneric exportCsvBtn =
                new ButtonGeneric(168, exportY, 70, 20, I18n.tr("litematlist.button.export_csv"));
        exportCsvBtn.setRenderDefaultBackground(true);
        this.addButton(exportCsvBtn, (IButtonActionListener) (b, mb) -> exportRedundancy("csv"));

        int buttonY = this.height - 38;
        ButtonGeneric backBtn =
                new ButtonGeneric(
                        this.width / 2 - 40, buttonY, 80, 20, I18n.tr("litematlist.button.back"));
        backBtn.setRenderDefaultBackground(true);
        this.addButton(
                backBtn,
//#if MC < 260200
                (IButtonActionListener) (b, mb) -> Minecraft.getInstance().setScreen(parent));
//#else
                //$$ (IButtonActionListener)
                        //$$ (b, mb) -> Minecraft.getInstance().setScreenAndShow(parent));
//#endif
    }

    private void exportRedundancy(String format) {
        String timestamp = new SimpleDateFormat("yyyy-MM-dd_HH.mm.ss").format(new Date());
        String filename =
                "redundancy_"
                        + schematicName.replaceAll("[^a-zA-Z0-9_\\u4e00-\\u9fa5]", "_")
                        + "_"
                        + timestamp
                        + "."
                        + format;
        Path exportPath =
                Minecraft.getInstance()
                        .gameDirectory
                        .toPath()
                        .resolve("litematlist")
                        .resolve("project")
                        .resolve("rawmaterials")
                        .resolve(filename);
        try {
            Files.createDirectories(exportPath.getParent());
            try (BufferedWriter writer =
                    new BufferedWriter(
                            new OutputStreamWriter(
                                    new FileOutputStream(exportPath.toFile()),
                                    StandardCharsets.UTF_8))) {
                switch (format) {
                    case "txt" -> {
                        for (RawMaterialEntry entry : redundancyItems) {
                            writer.write(entry.itemId() + " " + entry.count());
                            writer.newLine();
                        }
                    }
                    case "json" -> {
                        writer.write("[");
                        boolean first = true;
                        for (RawMaterialEntry entry : redundancyItems) {
                            if (!first) writer.write(",");
                            first = false;
                            writer.newLine();
                            writer.write(
                                    "  {\"Item\":\""
                                            + entry.itemId()
                                            + "\",\"Count\":"
                                            + entry.count()
                                            + "}");
                        }
                        writer.newLine();
                        writer.write("]");
                    }
                    case "csv" -> {
                        writer.write("Item,Count");
                        writer.newLine();
                        for (RawMaterialEntry entry : redundancyItems) {
                            writer.write(entry.itemId() + "," + entry.count());
                            writer.newLine();
                        }
                    }
                }
            }

            Minecraft client = Minecraft.getInstance();
            if (client.player != null) {
                String fmt = format.toUpperCase();
                Component link =
//#if MC >= 11904
                        Component.literal(filename)
//#else
                        //$$ new TextComponent(filename)
//#endif
                                .withStyle(
                                        style ->
                                                style.withClickEvent(
//#if MC == 12108 || MC == 12110 || MC == 12111 || MC == 260200 || MC == 260300 || MC == 260400
                                                                new ClickEvent.OpenFile(
//#elseif MC < 12108
                                                                //$$ new ClickEvent(
                                                                        //$$ ClickEvent.Action.OPEN_FILE,
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111 || MC == 260200 || MC == 260300 || MC == 260400
                                                                        exportPath.toString()))
//#else
                                                                //$$ new ClickEvent.OpenFile(exportPath))
//#endif
                                                        .withUnderlined(true)
                                                        .withColor(0x55FFFF));
//#if MC >= 11904
                Component msg = Component.literal("§a冗余列表已导出为" + fmt + ": ").append(link);
//#else
                //$$ Component msg = new TextComponent("§a冗余列表已导出为" + fmt + ": ").append(link);
//#endif
//#if MC < 260102
                client.player.displayClientMessage(msg, false);
//#else
                //$$ client.player.sendSystemMessage(msg);
//#endif
            }
        } catch (Exception e) {
            LitematListMod.LOGGER.error("导出冗余列表失败", e);
        }
    }

    @Override
//#if MC >= 12001 && MC < 260102
    public void render(GuiGraphics drawContext, int mouseX, int mouseY, float delta) {
        super.render(drawContext, mouseX, mouseY, delta);
//#elseif MC < 12001
    //$$ public void render(PoseStack matrices, int mouseX, int mouseY, float delta) {
        //$$ super.render(matrices, mouseX, mouseY, delta);
//#elseif MC >= 260102 && MC < 260400
    //$$ public void extractRenderState(
//#endif
//#if MC == 260102
            //$$ GuiGraphicsExtractor drawContext, int mouseX, int mouseY, float partialTicks) {
        //$$ super.extractRenderState(drawContext, mouseX, mouseY, partialTicks);
//$$
        //$$ GuiContext ctx = GuiContext.fromGuiGraphics(drawContext);
//#elseif MC >= 260200 && MC < 260400
            //$$ GuiGraphicsExtractor drawContext, int mouseX, int mouseY, float delta) {
        //$$ super.extractRenderState(drawContext, mouseX, mouseY, delta);
//#elseif MC == 260400
    //$$ public void extractRenderState(GuiGraphicsExtractor drawContext) {
        //$$ int mouseX = drawContext.mouseX();
        //$$ int mouseY = drawContext.mouseY();
        //$$ float delta = drawContext.partialTicks();
        //$$ super.extractRenderState(drawContext);
//#endif

        int listRight = this.width - 8;
        int maxRenderY = this.height - 60;

        if (redundancyItems.isEmpty()) {
//#if MC >= 12001 && MC < 260102
            drawContext.drawCenteredString(
//#elseif MC < 12001
            //$$ this.font.drawShadow(
                    //$$ matrices,
//#elseif MC == 260102
            //$$ ctx.drawCenteredString(
//#else
            //$$ drawContext.centeredText(
//#endif
//#if MC >= 12001
                    this.font,
//#endif
                    I18n.tr("litematlist.redundancy.empty"),
//#if MC >= 12001
                    this.width / 2,
//#else
                    //$$ this.width / 2 - this.font.width(I18n.tr("litematlist.redundancy.empty")) / 2,
//#endif
                    (this.height - 100) / 2,
                    0x80FFFFFF);
            return;
        }

        int maxIdx = Math.min(redundancyItems.size(), scrollOffset + visibleRows);
        int cumulativeY = LIST_TOP;
        int listBottom = LIST_TOP;

        for (int i = scrollOffset; i < maxIdx; i++) {
            if (cumulativeY + ROW_HEIGHT > maxRenderY) break;
            cumulativeY += ROW_HEIGHT;
            listBottom = cumulativeY;
        }
//#if MC >= 12001
        drawContext.fill(8, LIST_TOP - 2, listRight, listBottom + 2, 0x40000000);
//#else
        //$$ GuiComponent.fill(matrices, 8, LIST_TOP - 2, listRight, listBottom + 2, 0x40000000);
//#endif

        cumulativeY = LIST_TOP;
        for (int i = scrollOffset; i < maxIdx; i++) {
            RawMaterialEntry entry = redundancyItems.get(i);
            int rowY = cumulativeY;
            if (rowY + ROW_HEIGHT > maxRenderY) break;

//#if MC < 12001
            //$$ GuiComponent.fill(
                    //$$ matrices,
                    //$$ 10,
                    //$$ rowY,
                    //$$ listRight,
                    //$$ rowY + ROW_HEIGHT,
                    //$$ (i % 2 == 0) ? 0x10FFFFFF : 0x00FFFFFF);
//$$
//#endif
//#if MC >= 12001
            drawContext.fill(
                    10, rowY, listRight, rowY + ROW_HEIGHT, (i % 2 == 0) ? 0x10FFFFFF : 0x00FFFFFF);

//#elseif MC == 11701
            //$$ Item item = Registry.ITEM.get(ResourceLocation.tryParse(entry.itemId()));
//#endif
//#if MC >= 12104 && MC < 12111
            Item item = BuiltInRegistries.ITEM.getValue(ResourceLocation.parse(entry.itemId()));
//#elseif MC >= 11904 && MC < 12101
            //$$ Item item = BuiltInRegistries.ITEM.get(ResourceLocation.tryParse(entry.itemId()));
//#elseif MC == 12101
            //$$ Item item = BuiltInRegistries.ITEM.get(ResourceLocation.parse(entry.itemId()));
//#elseif MC == 12111
            //$$ Item item = BuiltInRegistries.ITEM.getValue(Identifier.parse(entry.itemId()));
//#elseif MC >= 260102
            //$$ Item item =
                    //$$ BuiltInRegistries.ITEM
//#endif
//#if MC == 260102
                            //$$ .get(Identifier.parse(entry.itemId()))
                            //$$ .map(Holder::value)
//#elseif MC >= 260200
                            //$$ .getOptional(Identifier.parse(entry.itemId()))
//#endif
//#if MC >= 260102
                            //$$ .orElse(null);
//#endif
            if (item != null) {
//#if MC == 11701
                //$$ MaterialDetailScreen.drawVanillaItemIcon(new ItemStack(item), 30, rowY + 2);
//#elseif MC == 11904
                //$$ Minecraft.getInstance()
                        //$$ .getItemRenderer()
                        //$$ .renderAndDecorateFakeItem(matrices, new ItemStack(item), 30, rowY + 2);
//#endif
//#if MC >= 12001 && MC < 260102
                drawContext.renderItem(new ItemStack(item), 30, rowY + 2);
                drawContext.drawString(
//#elseif MC < 12001
                //$$ this.font.drawShadow(
                        //$$ matrices,
//#elseif MC == 260102
                //$$ ctx.fakeItem(new ItemStack(item), 30, rowY + 2);
                //$$ ctx.drawString(
//#else
                //$$ drawContext.item(new ItemStack(item), 30, rowY + 2);
                //$$ drawContext.text(
//#endif
//#if MC >= 12001
                        this.font,
//#endif
//#if MC >= 12104 && MC < 260102
                        item.getName().getString() + " ×" + entry.count(),
//#elseif MC < 12104
                        //$$ item.getDescription().getString() + " ×" + entry.count(),
//#elseif MC == 260102
                        //$$ item.getName(new ItemStack(item)).getString() + " \u00D7" + entry.count(),
//#else
                        //$$ new ItemStack(item).getHoverName().getString() + " ×" + entry.count(),
//#endif
                        50,
                        rowY + 5,
                        0xFFFFFFFF);
            }

            if (!entry.sources().isEmpty()) {
                String srcText = String.join(" | ", entry.sources());
//#if MC >= 12001 && MC < 260102
                drawContext.drawString(this.font, srcText, 200, rowY + 5, 0x80FFFFFF);
//#elseif MC < 12001
                //$$ this.font.drawShadow(matrices, srcText, 200, rowY + 5, 0x80FFFFFF);
//#elseif MC == 260102
                //$$ ctx.drawString(this.font, srcText, 200, rowY + 5, 0x80FFFFFF);
//#else
                //$$ drawContext.text(this.font, srcText, 200, rowY + 5, 0x80FFFFFF);
//#endif
            }

            cumulativeY += ROW_HEIGHT;
        }

        if (redundancyItems.size() > visibleRows) {
            int scrollbarX = this.width - 6;
            int trackHeight = maxRenderY - LIST_TOP;
//#if MC >= 12001
            drawContext.fill(scrollbarX, LIST_TOP, scrollbarX + 3, listBottom, 0x30FFFFFF);
//#else
            //$$ GuiComponent.fill(
                    //$$ matrices, scrollbarX, LIST_TOP, scrollbarX + 3, listBottom, 0x30FFFFFF);
//#endif
            float ratio = (float) visibleRows / redundancyItems.size();
            int thumbHeight = Math.max(8, (int) (trackHeight * ratio));
            int thumbY =
                    LIST_TOP
                            + (int)
                                    ((trackHeight - thumbHeight)
                                            * (float) scrollOffset
                                            / Math.max(1, redundancyItems.size() - visibleRows));
//#if MC >= 12001
            drawContext.fill(scrollbarX, thumbY, scrollbarX + 3, thumbY + thumbHeight, 0x80FFFFFF);
//#else
            //$$ GuiComponent.fill(
                    //$$ matrices, scrollbarX, thumbY, scrollbarX + 3, thumbY + thumbHeight, 0x80FFFFFF);
//#endif
        }
    }

    @Override
//#if MC >= 12101
    public boolean mouseScrolled(
            double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
//#else
    //$$ public boolean mouseScrolled(double mouseX, double mouseY, double amount) {
//#endif
        if (mouseY >= LIST_TOP && mouseY <= this.height - 60) {
//#if MC >= 12101
            scrollOffset = Math.max(0, scrollOffset - (int) verticalAmount);
//#else
            //$$ scrollOffset = Math.max(0, scrollOffset - (int) amount);
//#endif
            scrollOffset =
                    Math.min(scrollOffset, Math.max(0, redundancyItems.size() - visibleRows));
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
        if (keyInput.key() == 256) { // ESC：返回上一级（原材料界面）
//#elseif MC < 12110
    //$$ public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        //$$ if (keyCode == 256) { // ESC：返回上一级（原材料界面）
//#endif
//#if MC < 260102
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
