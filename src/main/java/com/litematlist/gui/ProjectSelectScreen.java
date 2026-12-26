package com.litematlist.gui;

import com.litematlist.util.I18n;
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

import fi.dy.masa.malilib.gui.GuiBase;
import fi.dy.masa.malilib.gui.button.ButtonGeneric;
import fi.dy.masa.malilib.gui.button.IButtonActionListener;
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
//#elseif MC >= 260102
//$$ import net.minecraft.client.gui.GuiGraphicsExtractor;
//#endif
//#if MC == 260400
//$$ import net.minecraft.client.gui.GuiPipeline;
//#endif
//#if MC >= 260102
//$$ import net.minecraft.client.gui.render.TextureSetup;
//#endif
//#if MC >= 12110
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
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
//$$
//#endif
import java.util.List;

//#if MC >= 12101
/**
 * 选择项目文件夹界面 —— 将材料列表移动到某个项目中。
 */
//#endif
public class ProjectSelectScreen extends GuiBase {

    private final GuiBase parent;
    private final int entryIndex;
    private final List<MaterialListScreen.LoadedEntry> projects;
    private int selectedIdx = -1;
    private int scrollOffset = 0;

    /** 居中显示的标题（左上角 MaLib 标题已禁用） */
    private String centerTitle = "";

    private static final int ROW_HEIGHT = 22;
    private static final int LIST_TOP = 50;
    private int visibleRows;
//#if MC < 12111
    private static final ResourceLocation FOLDER_ICON =
//#endif
//#if MC >= 12101 && MC < 12111
            ResourceLocation.fromNamespaceAndPath("litematlist", "textures/gui/folder.png");
//#elseif MC == 11701
            //$$ new ResourceLocation("litematlist", "textures/gui/folder.png");
//#elseif MC >= 11904 && MC < 12101
            //$$ ResourceLocation.tryBuild("litematlist", "textures/gui/folder.png");
//#else
    //$$ private static final Identifier FOLDER_ICON =
            //$$ Identifier.fromNamespaceAndPath("litematlist", "textures/gui/folder.png");
//#endif

    public ProjectSelectScreen(
            GuiBase parent, int entryIndex, List<MaterialListScreen.LoadedEntry> projects) {
        super();
        this.parent = parent;
        this.entryIndex = entryIndex;
        this.projects = projects;
        // 左上角标题由 MaLib 绘制，此处置空仅保留居中标题
        this.centerTitle = I18n.tr("litematlist.title.select_project");
    }

    @Override
    public void initGui() {
        super.initGui();
        this.visibleRows = (this.height - 120) / ROW_HEIGHT;

        int buttonY = this.height - 38;

        ButtonGeneric confirmBtn =
                new ButtonGeneric(
                        this.width / 2 - 85, buttonY, 80, 20, I18n.tr("litematlist.button.ok"));
        confirmBtn.setRenderDefaultBackground(true);
        this.addButton(
                confirmBtn,
                (IButtonActionListener)
                        (b, mb) -> {
                            if (selectedIdx >= 0 && selectedIdx < projects.size()) {
                                MaterialListScreen.moveToProject(
                                        entryIndex, projects.get(selectedIdx).name());
                            }
//#if MC < 260102
                            Minecraft.getInstance().setScreen(new MaterialListScreen());
//#else
                            //$$ Minecraft.getInstance().setScreenAndShow(new MaterialListScreen());
//#endif
                        });

        ButtonGeneric cancelBtn =
                new ButtonGeneric(
                        this.width / 2 + 5, buttonY, 80, 20, I18n.tr("litematlist.button.cancel"));
        cancelBtn.setRenderDefaultBackground(true);
        this.addButton(
                cancelBtn,
                (IButtonActionListener)
//#if MC < 260102
                        (b, mb) -> Minecraft.getInstance().setScreen(new MaterialListScreen()));
    }

    @Override
//#endif
//#if MC >= 12001 && MC < 260102
    public void render(GuiGraphics drawContext, int mouseX, int mouseY, float partialTicks) {
//#elseif MC < 12001
    //$$ public void render(PoseStack matrices, int mouseX, int mouseY, float partialTicks) {
        //$$ this.renderBackground(matrices);
//$$
//#endif
//#if MC >= 12101 && MC < 260102
        this.renderBackground(drawContext, mouseX, mouseY, partialTicks);
//#elseif MC == 12001
        //$$ this.renderBackground(drawContext);
//#elseif MC >= 260102
                        //$$ (b, mb) ->
                                //$$ Minecraft.getInstance().setScreenAndShow(new MaterialListScreen()));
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
//#if MC == 12101 || MC == 12108 || MC == 12110 || MC == 260102 || MC == 260200 || MC == 260300 || MC == 260400

//#endif
        int maxIdx = Math.min(projects.size(), scrollOffset + visibleRows);
        int listBottom = LIST_TOP + visibleRows * ROW_HEIGHT;
//#if MC == 12101 || MC == 12110 || MC == 260102 || MC == 260200 || MC == 260300 || MC == 260400

//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111 || MC == 260102 || MC == 260300 || MC == 260400
        // 列表底色与「已上传」标红必须绘制在 super.render 之前：
        // MaLib 的 super.render 会叠加整屏 0xB0000000 遮罩（主界面已上传标红同样经此压暗），
        // 若标红画在 super.render 之后则亮度偏高，与主界面不一致。
//#endif
//#if MC >= 12001 && MC < 260102
        drawContext.fill(8, LIST_TOP - 2, this.width - 8, listBottom + 2, 0x40000000);
//#elseif MC < 12001
        //$$ GuiComponent.fill(matrices, 8, LIST_TOP - 2, this.width - 8, listBottom + 2, 0x40000000);
//#elseif MC == 260200
        //$$ // 列表底色与「已上传」标红必须绘制在 super.extractRenderState 之前：
        //$$ // MaLib 的 super.extractRenderState 会叠加整屏 0xB0000000 遮罩（主界面已上传标红同样经此压暗），
        //$$ // 若标红画在 super.extractRenderState 之后则亮度偏高，与主界面不一致。
//#endif
//#if MC >= 260102
        //$$ ctx.fill(8, LIST_TOP - 2, this.width - 8, listBottom + 2, 0x40000000);
//#endif
        for (int i = scrollOffset; i < maxIdx; i++) {
            int rowY = LIST_TOP + (i - scrollOffset) * ROW_HEIGHT;
            if (projects.get(i).uploaded()) {
//#if MC >= 12001 && MC < 260102
                drawContext.fill(10, rowY, this.width - 10, rowY + ROW_HEIGHT, 0xFFAB0508);
//#elseif MC < 12001
                //$$ GuiComponent.fill(
                        //$$ matrices, 10, rowY, this.width - 10, rowY + ROW_HEIGHT, 0xFFAB0508);
//#else
                //$$ ctx.fill(10, rowY, this.width - 10, rowY + ROW_HEIGHT, 0xFFAB0508);
//#endif
            } else if (i % 2 == 0) {
//#if MC >= 12001 && MC < 260102
                drawContext.fill(10, rowY, this.width - 10, rowY + ROW_HEIGHT, 0x10FFFFFF);
            }
        }
//#elseif MC < 12001
                //$$ GuiComponent.fill(
                        //$$ matrices, 10, rowY, this.width - 10, rowY + ROW_HEIGHT, 0x10FFFFFF);
            //$$ }
        //$$ }
        //$$ super.render(matrices, mouseX, mouseY, partialTicks);
        //$$ this.font.drawShadow(
                //$$ matrices,
                //$$ this.centerTitle,
                //$$ this.width / 2 - this.font.width(this.centerTitle) / 2,
                //$$ 12,
                //$$ 0xFFFFFFFF);
//#endif
//#if MC == 12101 || MC == 12110

//#endif
//#if MC >= 12001 && MC < 260102
        super.render(drawContext, mouseX, mouseY, partialTicks);

        drawContext.drawCenteredString(this.font, this.centerTitle, this.width / 2, 12, 0xFFFFFFFF);
//#elseif MC >= 260102
                //$$ ctx.fill(10, rowY, this.width - 10, rowY + ROW_HEIGHT, 0x10FFFFFF);
            //$$ }
        //$$ }
//$$
//#endif
//#if MC >= 260102 && MC < 260400
        //$$ super.extractRenderState(gfx, mouseX, mouseY, partialTicks);
//#elseif MC == 260400
        //$$ super.extractRenderState(gfx);
//#endif
//#if MC >= 260102
//$$
        //$$ ctx.drawCenteredString(this.font, this.centerTitle, this.width / 2, 12, 0xFFFFFFFF);
//#endif

        for (int i = scrollOffset; i < maxIdx; i++) {
            MaterialListScreen.LoadedEntry proj = projects.get(i);
            int rowY = LIST_TOP + (i - scrollOffset) * ROW_HEIGHT;

            boolean hovered =
                    mouseX >= 10
                            && mouseX <= this.width - 10
                            && mouseY >= rowY
                            && mouseY < rowY + ROW_HEIGHT;
            if (i == selectedIdx) {
//#if MC >= 12001 && MC < 260102
                drawContext.fill(10, rowY, this.width - 10, rowY + ROW_HEIGHT, 0x60FFFF00);
//#elseif MC < 12001
                //$$ GuiComponent.fill(
                        //$$ matrices, 10, rowY, this.width - 10, rowY + ROW_HEIGHT, 0x60FFFF00);
//#else
                //$$ ctx.fill(10, rowY, this.width - 10, rowY + ROW_HEIGHT, 0x60FFFF00);
//#endif
            } else if (hovered) {
//#if MC >= 12001 && MC < 260102
                drawContext.fill(10, rowY, this.width - 10, rowY + ROW_HEIGHT, 0x40FFFFFF);
            }

//#elseif MC < 12001
                //$$ GuiComponent.fill(
                        //$$ matrices, 10, rowY, this.width - 10, rowY + ROW_HEIGHT, 0x40FFFFFF);
            //$$ }
//$$
            //$$ RenderSystem.setShaderTexture(0, FOLDER_ICON);
            //$$ GuiComponent.blit(matrices, 20, rowY + 2, 0.0f, 0.0f, 16, 16, 16, 16);
            //$$ this.font.drawShadow(matrices, proj.name(), 40, rowY + 5, 0xFFFFFFFF);
//#endif
//#if MC >= 12104 && MC < 260102
            drawContext.blit(
//#elseif MC >= 12001 && MC < 12104
            //$$ drawContext.blit(FOLDER_ICON, 20, rowY + 2, 0.0f, 0.0f, 16, 16, 16, 16);
//#endif
//#if MC >= 12108 && MC < 260102
                    RenderPipelines.GUI_TEXTURED,
                    FOLDER_ICON,
                    20,
                    rowY + 2,
                    0.0f,
                    0.0f,
                    16,
                    16,
                    16,
                    16);
//#elseif MC == 12104
                    //$$ RenderType::guiTextured, FOLDER_ICON, 20, rowY + 2, 0.0f, 0.0f, 16, 16, 16, 16);
//#endif
//#if MC >= 12001 && MC < 260102
            drawContext.drawString(this.font, proj.name(), 40, rowY + 5, 0xFFFFFFFF);
//#elseif MC >= 260102
                //$$ ctx.fill(10, rowY, this.width - 10, rowY + ROW_HEIGHT, 0x40FFFFFF);
            //$$ }
//$$
            //$$ drawTextureIcon(ctx, FOLDER_ICON, 20, rowY + 2, 16, 16);
            //$$ ctx.drawString(this.font, proj.name(), 40, rowY + 5, 0xFFFFFFFF);
//#endif
        }

        if (projects.size() > visibleRows) {
            String scrollInfo =
                    (scrollOffset + 1)
                            + "-"
                            + Math.min(scrollOffset + visibleRows, projects.size())
                            + " / "
                            + projects.size();
//#if MC >= 12001 && MC < 260102
            drawContext.drawCenteredString(
//#elseif MC < 12001
            //$$ this.font.drawShadow(
                    //$$ matrices,
                    //$$ scrollInfo,
                    //$$ this.width / 2 - this.font.width(scrollInfo) / 2,
                    //$$ listBottom + 5,
                    //$$ 0xFFFFFFFF);
//#else
            //$$ ctx.drawCenteredString(
//#endif
//#if MC >= 12001
                    this.font, scrollInfo, this.width / 2, listBottom + 5, 0xFFFFFFFF);
//#endif
        }
    }

    @Override
//#if MC < 12110
    //$$ public boolean mouseClicked(double mouseX, double mouseY, int mouseButton) {
        //$$ if (super.mouseClicked(mouseX, mouseY, mouseButton)) return true;
//#endif
//#if MC < 12101
        //$$ mouseY = (int) mouseY;
//#elseif MC >= 12101 && MC < 12110
//$$
//#endif
//#if MC >= 12110 && MC < 260102
    public boolean onMouseClicked(MouseButtonEvent click, boolean isDrag) {
        if (super.onMouseClicked(click, isDrag)) return true;
//#elseif MC < 12110
        //$$ if (mouseButton == 0 && mouseY >= LIST_TOP) {
            //$$ int row = ((int) mouseY - LIST_TOP) / ROW_HEIGHT + scrollOffset;
//#else
    //$$ public boolean onMouseClicked(MouseButtonEvent event, boolean isDrag) {
        //$$ if (super.onMouseClicked(event, isDrag)) return true;
//#endif
//#if MC >= 12110
        if (isDrag) return false;
//#endif
//#if MC >= 12110 && MC < 260102
        int mouseY = (int) click.y();
        if (click.button() == 0 && mouseY >= LIST_TOP) {
//#elseif MC >= 260102
        //$$ int mouseY = (int) event.y();
//#endif
//#if MC >= 260102 && MC < 260300
        //$$ if (event.button() == 0 && mouseY >= LIST_TOP) {
//#elseif MC >= 260300
        //$$ if (event.button() == 1 && mouseY >= LIST_TOP) { // 26.3 SDL：左键=1
//#endif
//#if MC >= 12110
            int row = (mouseY - LIST_TOP) / ROW_HEIGHT + scrollOffset;
//#endif
            if (row >= 0 && row < projects.size()) {
                selectedIdx = row;
                return true;
            }
        }
        return false;
//#if MC < 12104
    //$$ }
//$$
    //$$ @Override
//#endif
//#if MC < 12101
    //$$ public boolean mouseScrolled(double mouseX, double mouseY, double amount) {
//#elseif MC == 12101
    //$$ public boolean mouseScrolled(
            //$$ double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
//#endif
//#if MC < 12104
        //$$ if (mouseY >= LIST_TOP && mouseY <= LIST_TOP + visibleRows * ROW_HEIGHT) {
//#endif
//#if MC < 12101
            //$$ scrollOffset = Math.max(0, scrollOffset - (int) amount);
//#elseif MC == 12101
            //$$ scrollOffset = Math.max(0, scrollOffset - (int) verticalAmount);
//#endif
//#if MC < 12104
            //$$ scrollOffset = Math.min(scrollOffset, Math.max(0, projects.size() - visibleRows));
            //$$ return true;
        //$$ }
//#endif
//#if MC < 12101
        //$$ return super.mouseScrolled(mouseX, mouseY, amount);
//#elseif MC == 12101
        //$$ return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
//#endif
//#if MC < 12110
    //$$ }
//$$
    //$$ @Override
    //$$ public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        //$$ if (keyCode == 256) {
            //$$ Minecraft.getInstance().setScreen(new MaterialListScreen());
            //$$ return true;
        //$$ }
        //$$ return super.keyPressed(keyCode, scanCode, modifiers);
//#endif
//#if MC >= 12104
    }

    @Override
    public boolean mouseScrolled(
            double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (mouseY >= LIST_TOP && mouseY <= LIST_TOP + visibleRows * ROW_HEIGHT) {
            scrollOffset = Math.max(0, scrollOffset - (int) verticalAmount);
            scrollOffset = Math.min(scrollOffset, Math.max(0, projects.size() - visibleRows));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
//#endif
//#if MC >= 12110
    }

    @Override
//#endif
//#if MC >= 12110 && MC < 260102
    public boolean keyPressed(KeyEvent keyInput) {
        if (keyInput.key() == 256) {
            Minecraft.getInstance().setScreen(new MaterialListScreen());
//#elseif MC >= 260102
    //$$ public boolean keyPressed(KeyEvent event) {
//#endif
//#if MC >= 260102 && MC < 260300
        //$$ if (event.key() == 256) {
//#elseif MC >= 260300
        //$$ if (event.key() == 41) { // ESC（26.3 SDL scancode）：返回上一级菜单
//#endif
//#if MC >= 260102
            //$$ Minecraft.getInstance().setScreenAndShow(new MaterialListScreen());
//#endif
//#if MC >= 12110
            return true;
        }
//#endif
//#if MC >= 12110 && MC < 260102
        return super.keyPressed(keyInput);
//#elseif MC >= 260102
        //$$ return super.keyPressed(event);
    //$$ }
//$$
    //$$ private void drawTextureIcon(GuiContext ctx, Identifier textureId, int x, int y, int w, int h) {
        //$$ Pair<GpuTextureView, GpuSampler> pair = ctx.bindTexture(textureId);
        //$$ if (pair == null) return;
        //$$ TextureSetup texSetup = TextureSetup.singleTexture(pair.getLeft(), pair.getRight());
        //$$ BlitRenderState blit =
                //$$ new BlitRenderState(
//#endif
//#if MC >= 260102 && MC < 260400
                        //$$ RenderPipelines.GUI_TEXTURED,
//#elseif MC == 260400
                        //$$ GuiPipeline.TEXTURED,
//#endif
//#if MC >= 260102
                        //$$ texSetup,
                        //$$ new Matrix3x2f(),
                        //$$ x,
                        //$$ y,
                        //$$ x + w,
                        //$$ y + h,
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
