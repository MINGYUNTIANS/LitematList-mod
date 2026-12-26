package com.litematlist.preview;

//#if MC < 12001
//$$ import com.mojang.blaze3d.systems.RenderSystem;
//#endif
//#if MC < 12106
//$$ import com.mojang.blaze3d.vertex.PoseStack;
//#endif
//#if MC >= 12106 && MC < 260102
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.VertexConsumer;
//#elseif MC == 11701
//$$ import com.mojang.math.Quaternion;
//$$ import com.mojang.math.Vector3f;
//#elseif MC >= 260102 && MC < 260300
//$$ import com.mojang.blaze3d.textures.GpuSampler;
//$$ import com.mojang.blaze3d.textures.GpuTextureView;
//#elseif MC >= 260300
//$$ import com.mojang.renderpearl.api.textures.GpuSampler;
//$$ import com.mojang.renderpearl.api.textures.GpuTextureView;
//#endif
//#if MC >= 260102
//$$
//$$ import fi.dy.masa.malilib.render.GuiContext;
//#endif

import net.minecraft.client.Minecraft;
//#if MC >= 12001 && MC < 260102
import net.minecraft.client.gui.GuiGraphics;
//#elseif MC < 12001
//$$ import net.minecraft.client.gui.GuiComponent;
//#endif
//#if MC >= 12106 && MC < 260102
import net.minecraft.client.gui.navigation.ScreenRectangle;
//#elseif MC == 12104
//$$ import net.minecraft.client.renderer.RenderType;
//#elseif MC >= 260102
//$$ import net.minecraft.client.gui.GuiGraphicsExtractor;
//#endif
//#if MC == 260400
//$$ import net.minecraft.client.gui.GuiPipeline;
//#endif
//#if MC >= 12106
import net.minecraft.client.gui.render.TextureSetup;
//#endif
//#if MC >= 12106 && MC < 260102
import net.minecraft.client.gui.render.state.GuiElementRenderState;
//#endif
//#if MC >= 12106 && MC < 260400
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
//#if MC >= 12106 && MC < 260102
import net.minecraft.util.Mth;
//#endif
import net.minecraft.world.item.ItemStack;

//#if MC >= 12106 && MC < 260102
import org.jetbrains.annotations.Nullable;
//#elseif MC >= 11904 && MC < 12106
//$$ import org.joml.Quaternionf;
//#elseif MC >= 260102
//$$ import org.apache.commons.lang3.tuple.Pair;
//#endif
//#if MC >= 12106
import org.joml.Matrix3x2f;
//#endif
//#if MC >= 11904 && MC < 260102

//#endif
//#if MC < 260102
/**
 * 全屏预览的 2D 覆盖层绘制抽象：屏蔽各版本 GUI 绘制 API 差异。
 * 现代版本（1.21.8+）使用渲染状态批量提交，旧版本退化为扫描线填充。
 */
//#else
//$$ import org.joml.Matrix3x2fStack;
//$$
//$$ /** 26.x（Mojang 映射）的全屏预览 2D 覆盖层绘制工具。 */
//#endif
class PreviewOverlay {

//#if MC >= 12001 && MC < 260102
    private final GuiGraphics context;

    PreviewOverlay(GuiGraphics context) {
//#elseif MC < 12001
    //$$ private final PoseStack matrices;
//$$
    //$$ PreviewOverlay(PoseStack matrices) {
        //$$ this.matrices = matrices;
//#else
    //$$ private final GuiGraphicsExtractor context;
//$$
    //$$ PreviewOverlay(GuiGraphicsExtractor context) {
//#endif
//#if MC >= 12001
        this.context = context;
//#endif
    }

    void fill(int x1, int y1, int x2, int y2, int color) {
//#if MC < 260102
        if (x1 == x2 || y1 == y2) {
            return;
        }
//#endif
//#if MC >= 12001 && MC < 260102
        this.context.fill(x1, y1, x2, y2, color);
//#elseif MC < 12001
        //$$ GuiComponent.fill(this.matrices, x1, y1, x2, y2, color);
//#else
        //$$ if (x1 != x2 && y1 != y2) {
            //$$ this.context.fill(x1, y1, x2, y2, color);
        //$$ }
//#endif
    }

    void text(String text, int x, int y, int color, boolean shadow) {
//#if MC < 260102
        Minecraft client = Minecraft.getInstance();
//#endif
//#if MC >= 12001 && MC < 260102
        this.context.drawString(client.font, text, x, y, color, shadow);
//#elseif MC < 12001
        //$$ if (shadow) {
            //$$ client.font.drawShadow(this.matrices, text, x, y, color);
        //$$ } else {
            //$$ client.font.draw(this.matrices, text, x, y, color);
        //$$ }
//#else
        //$$ this.context.text(Minecraft.getInstance().font, text, x, y, color, shadow);
//#endif
    }

    int textWidth(String text) {
        return Minecraft.getInstance().font.width(text);
    }

    void item(ItemStack stack, int x, int y) {
//#if MC >= 12001 && MC < 260102
        this.context.renderItem(stack, x, y);
//#elseif MC == 11701
        //$$ Minecraft.getInstance().getItemRenderer().renderAndDecorateFakeItem(stack, x, y);
//#elseif MC == 11904
        //$$ Minecraft.getInstance()
                //$$ .getItemRenderer()
                //$$ .renderAndDecorateFakeItem(this.matrices, stack, x, y);
//#endif
//#if MC < 260102
    }

    /** 将后续绘制抬到物品图标之上（旧版本物品在 GUI 中以更高 z 绘制，会盖住普通填充/文字） */
//#endif
//#if MC < 12106
    //$$ void pushAboveItems() {
//#endif
//#if MC < 12001
        //$$ this.matrices.pushPose();
        //$$ this.matrices.translate(0.0, 0.0, 200.0);
//#elseif MC >= 12001 && MC < 12106
        //$$ this.context.pose().pushPose();
        //$$ this.context.pose().translate(0.0F, 0.0F, 200.0F);
//#endif
//#if MC < 12106
    //$$ }
//$$
    //$$ void popAboveItems() {
//#endif
//#if MC < 12001
        //$$ this.matrices.popPose();
//#elseif MC >= 12001 && MC < 12106
        //$$ this.context.pose().popPose();
//#endif
//#if MC >= 12106 && MC < 260102
    void pushAboveItems() {}

    void popAboveItems() {}
//#elseif MC < 12106
    //$$ }
//#else
        //$$ this.context.item(stack, x, y);
    //$$ }
//#endif

    /** 绘制模组自带的 GUI 纹理（填充/替换图标等） */
    void texture(String path, int x, int y, int width, int height) {
//#if MC == 11701
        //$$ ResourceLocation id = new ResourceLocation("litematlist", path);
//#elseif MC >= 11904 && MC < 12101
        //$$ ResourceLocation id = ResourceLocation.tryBuild("litematlist", path);
//#endif
//#if MC >= 12101 && MC < 12111
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath("litematlist", path);
//#elseif MC < 12001
        //$$ RenderSystem.setShaderTexture(0, id);
        //$$ GuiComponent.blit(this.matrices, x, y, 0.0F, 0.0F, width, height, width, height);
//#endif
//#if MC >= 12001 && MC < 12104
        //$$ this.context.blit(id, x, y, 0.0F, 0.0F, width, height, width, height);
//#elseif MC >= 260102
        //$$ GuiContext ctx = GuiContext.fromGuiGraphics(this.context);
//#endif
//#if MC >= 12111
        //$$ Identifier id = Identifier.fromNamespaceAndPath("litematlist", path);
//#endif
//#if MC >= 12104 && MC < 260102
        this.context.blit(
//#endif
//#if MC >= 12106 && MC < 260102
                RenderPipelines.GUI_TEXTURED, id, x, y, 0.0F, 0.0F, width, height, width, height);
//#elseif MC == 12104
                //$$ RenderType::guiTextured, id, x, y, 0.0F, 0.0F, width, height, width, height);
//#elseif MC >= 260102
        //$$ Pair<GpuTextureView, GpuSampler> pair = ctx.bindTexture(id);
        //$$ if (pair == null) {
            //$$ return;
        //$$ }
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

    /** 绘制物品及其原版装饰（数量、耐久），装饰与物品处于同一渲染层，数量会盖在图标上方 */
    void itemWithDecorations(ItemStack stack, int x, int y) {
//#if MC < 12001
        //$$ Minecraft client = Minecraft.getInstance();
//#endif
//#if MC >= 12001 && MC < 260102
        this.context.renderItem(stack, x, y);
        this.context.renderItemDecorations(Minecraft.getInstance().font, stack, x, y);
//#elseif MC == 11701
        //$$ client.getItemRenderer().renderAndDecorateFakeItem(stack, x, y);
        //$$ client.getItemRenderer().renderGuiItemDecorations(client.font, stack, x, y);
//#elseif MC == 11904
        //$$ client.getItemRenderer().renderAndDecorateFakeItem(this.matrices, stack, x, y);
        //$$ client.getItemRenderer().renderGuiItemDecorations(this.matrices, client.font, stack, x, y);
//#endif
//#if MC < 260102
    }

    /** 画一条 1px 屏幕直线（旋转矩阵 + 单次 fill，避免逐像素绘制） */
//#else
        //$$ this.context.item(stack, x, y);
        //$$ this.context.itemDecorations(Minecraft.getInstance().font, stack, x, y);
    //$$ }
//$$
    //$$ /** 1px 屏幕直线：旋转矩阵 + 单次 fill */
//#endif
    void line(double x1, double y1, double x2, double y2, int color) {
        double dx = x2 - x1;
        double dy = y2 - y1;
        double length = Math.sqrt(dx * dx + dy * dy);
        if (length < 0.01) {
            return;
        }
        float angle = (float) Math.atan2(dy, dx);
//#if MC < 12001
        //$$ this.matrices.pushPose();
        //$$ this.matrices.translate(x1, y1, 0.0);
//#endif
//#if MC == 11701
        //$$ this.matrices.mulPose(new Quaternion(Vector3f.ZP, angle, false));
//#elseif MC == 11904
        //$$ this.matrices.mulPose(new Quaternionf().rotateZ(angle));
//#endif
//#if MC >= 12106 && MC < 260102
        var matrices = this.context.pose();
        matrices.pushMatrix();
        matrices.translate((float) x1, (float) y1);
        matrices.rotate(angle);
//#elseif MC < 12001
        //$$ GuiComponent.fill(this.matrices, 0, 0, (int) Math.ceil(length), 1, color);
        //$$ this.matrices.popPose();
//#elseif MC >= 12001 && MC < 12106
        //$$ PoseStack matrices = this.context.pose();
        //$$ matrices.pushPose();
        //$$ matrices.translate(x1, y1, 0.0);
        //$$ matrices.mulPose(new Quaternionf().rotateZ(angle));
//#else
        //$$ Matrix3x2fStack pose = this.context.pose();
        //$$ pose.pushMatrix();
        //$$ pose.translate((float) x1, (float) y1);
        //$$ pose.rotate(angle);
//#endif
//#if MC >= 12001
        this.context.fill(0, 0, (int) Math.ceil(length), 1, color);
//#endif
//#if MC >= 12106 && MC < 260102
        matrices.popMatrix();
//#elseif MC >= 12001 && MC < 12106
        //$$ matrices.popPose();
//#endif
//#if MC < 260102
    }

//#else
        //$$ pose.popMatrix();
    //$$ }
//$$
    //$$ /** 任意四边形：逐行扫描填充（26.x 使用与 1.21.10 不同的渲染状态 API） */
//#endif
    void quad(float[] xs, float[] ys, int color) {
//#if MC < 12106
        //$$ scanlineQuad(xs, ys, color);
    //$$ }
//$$
    //$$ /** 旧版本没有任意四边形 API：逐行扫描填充 */
    //$$ private void scanlineQuad(float[] xs, float[] ys, int color) {
        //$$ Minecraft client = Minecraft.getInstance();
        //$$ int screenWidth = client.getWindow().getGuiScaledWidth();
        //$$ int screenHeight = client.getWindow().getGuiScaledHeight();
//#elseif MC >= 260102
        //$$ int screenWidth = this.context.guiWidth();
        //$$ int screenHeight = this.context.guiHeight();
//#endif
//#if MC >= 12106 && MC < 260102
        // GUI 管线开启背面剔除，按屏幕有向面积统一绕序
        float area = 0.0F;
//#else
        //$$ float minY = Float.MAX_VALUE;
        //$$ float maxY = -Float.MAX_VALUE;
//#endif
        for (int i = 0; i < 4; i++) {
//#if MC >= 12106 && MC < 260102
            int next = (i + 1) % 4;
            area += xs[i] * ys[next] - xs[next] * ys[i];
        }
        if (area > 0.0F) {
            float tempX = xs[0];
            float tempY = ys[0];
            xs[0] = xs[3];
            ys[0] = ys[3];
            xs[3] = tempX;
            ys[3] = tempY;
            tempX = xs[1];
            tempY = ys[1];
            xs[1] = xs[2];
            ys[1] = ys[2];
            xs[2] = tempX;
            ys[2] = tempY;
        }
        Matrix3x2f pose = new Matrix3x2f(this.context.pose());
        ScreenRectangle scissor = this.context.scissorStack.peek();
        this.context.guiRenderState.submitGuiElement(new QuadElement(pose, xs, ys, color, scissor));
    }

    /** 任意四边形填充：与原版 GUI 颜色四边形共用管线，一次提交 4 个顶点 */
    private static final class QuadElement implements GuiElementRenderState {
        private final Matrix3x2f pose;
        private final float[] xs;
        private final float[] ys;
        private final int color;
        @Nullable private final ScreenRectangle scissorArea;
        @Nullable private final ScreenRectangle bounds;

        private QuadElement(
                Matrix3x2f pose,
                float[] xs,
                float[] ys,
                int color,
                @Nullable ScreenRectangle scissorArea) {
            this.pose = pose;
            this.xs = xs;
            this.ys = ys;
            this.color = color;
            this.scissorArea = scissorArea;
            float minX = Float.MAX_VALUE;
            float minY = Float.MAX_VALUE;
            float maxX = -Float.MAX_VALUE;
            float maxY = -Float.MAX_VALUE;
//#else
            //$$ minY = Math.min(minY, ys[i]);
            //$$ maxY = Math.max(maxY, ys[i]);
        //$$ }
        //$$ int startY = Math.max(0, (int) Math.floor(minY));
        //$$ int endY = Math.min(screenHeight, (int) Math.ceil(maxY));
        //$$ for (int y = startY; y < endY; y++) {
            //$$ double centerY = y + 0.5;
            //$$ double minX = Double.MAX_VALUE;
            //$$ double maxX = -Double.MAX_VALUE;
//#endif
            for (int i = 0; i < 4; i++) {
//#if MC >= 12106 && MC < 260102
                minX = Math.min(minX, xs[i]);
                minY = Math.min(minY, ys[i]);
                maxX = Math.max(maxX, xs[i]);
                maxY = Math.max(maxY, ys[i]);
            }
            int rectX = Math.max(-100000, Math.min(100000, Mth.floor(minX)));
            int rectY = Math.max(-100000, Math.min(100000, Mth.floor(minY)));
            int rectWidth = (int) Math.min(200000L, Math.max(1L, (long) Math.ceil(maxX - minX)));
            int rectHeight = (int) Math.min(200000L, Math.max(1L, (long) Math.ceil(maxY - minY)));
            ScreenRectangle rect =
                    new ScreenRectangle(rectX, rectY, rectWidth, rectHeight)
                            .transformMaxBounds(pose);
            this.bounds = scissorArea != null ? scissorArea.intersection(rect) : rect;
        }

        @Override
//#else
                //$$ int next = (i + 1) % 4;
                //$$ double ax = xs[i];
                //$$ double ay = ys[i];
                //$$ double bx = xs[next];
                //$$ double by = ys[next];
                //$$ if ((ay <= centerY && by > centerY) || (by <= centerY && ay > centerY)) {
                    //$$ double x = ax + (centerY - ay) * (bx - ax) / (by - ay);
                    //$$ minX = Math.min(minX, x);
                    //$$ maxX = Math.max(maxX, x);
                //$$ }
            //$$ }
            //$$ if (minX < maxX) {
                //$$ int startX = Math.max(0, (int) Math.floor(minX));
                //$$ int endX = Math.min(screenWidth, (int) Math.ceil(maxX));
                //$$ this.fill(startX, y, endX, y + 1, color);
            //$$ }
//#endif
//#if MC == 12110 || MC == 12111
        public void buildVertices(VertexConsumer vertices) {
//#elseif MC >= 12106 && MC < 12110
        //$$ public void buildVertices(VertexConsumer vertices, float z) {
//#endif
//#if MC >= 12106 && MC < 260102
            for (int i = 0; i < 4; i++) {
//#endif
//#if MC == 12110 || MC == 12111
                vertices.addVertexWith2DPose(this.pose, this.xs[i], this.ys[i])
//#elseif MC >= 12106 && MC < 12110
                //$$ vertices.addVertexWith2DPose(this.pose, this.xs[i], this.ys[i], z)
//#endif
//#if MC >= 12106 && MC < 260102
                        .setColor(this.color);
            }
        }

        @Override
        public RenderPipeline pipeline() {
            return RenderPipelines.GUI;
        }

        @Override
        public TextureSetup textureSetup() {
            return TextureSetup.noTexture();
        }

        @Override
        @Nullable
        public ScreenRectangle scissorArea() {
            return this.scissorArea;
        }

        @Override
        @Nullable
        public ScreenRectangle bounds() {
            return this.bounds;
//#endif
        }
    }
}
