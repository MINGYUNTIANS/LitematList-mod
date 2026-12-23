package com.litematlist.preview;

//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
import net.minecraft.client.MinecraftClient;
//#if MC == 11701 || MC == 11904
//$$import net.minecraft.client.gui.DrawableHelper;
//$$import net.minecraft.client.util.math.MatrixStack;
//$$import com.mojang.blaze3d.systems.RenderSystem;
//#elseif MC == 12001 || MC == 12101 || MC == 12104
//$$import net.minecraft.client.gui.DrawContext;
//$$import net.minecraft.client.util.math.MatrixStack;
//#elseif MC == 12108 || MC == 12110 || MC == 12111
import net.minecraft.client.gui.DrawContext;
//#endif
//#if MC == 12104
//$$import net.minecraft.client.render.RenderLayer;
//#endif
//#if MC == 12108 || MC == 12110 || MC == 12111
import net.minecraft.client.gui.ScreenRect;
//#endif
//#if MC == 12108 || MC == 12110 || MC == 12111
import net.minecraft.client.gui.render.state.SimpleGuiElementRenderState;
//#endif
//#if MC == 12108 || MC == 12110 || MC == 12111
import com.mojang.blaze3d.pipeline.RenderPipeline;
//#endif
//#if MC == 12108 || MC == 12110 || MC == 12111
import net.minecraft.client.gl.RenderPipelines;
//#endif
//#if MC == 12108 || MC == 12110 || MC == 12111
import net.minecraft.client.texture.TextureSetup;
//#endif
//#if MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
import net.minecraft.client.render.*;
//#endif
//#if MC == 12108 || MC == 12110 || MC == 12111
import org.joml.Matrix3x2f;
//#endif
//#if MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104
//$$import org.joml.Quaternionf;
//#endif
//#if MC == 11701
//$$import net.minecraft.util.math.Quaternion;
//$$import net.minecraft.util.math.Vec3f;
//#endif
//#if MC == 12108 || MC == 12110 || MC == 12111
import net.minecraft.util.math.MathHelper;
//#endif
//#if MC == 12108 || MC == 12110 || MC == 12111
import org.jetbrains.annotations.Nullable;
//#endif

/**
 * 全屏预览的 2D 覆盖层绘制抽象：屏蔽各版本 GUI 绘制 API 差异。
 * 现代版本（1.21.8+）使用渲染状态批量提交，旧版本退化为扫描线填充。
 */
class PreviewOverlay {

//#if MC == 11701 || MC == 11904
//$$    private final MatrixStack matrices;
//$$
//$$    PreviewOverlay(MatrixStack matrices) {
//$$        this.matrices = matrices;
//$$    }
//#else
    private final DrawContext context;

    PreviewOverlay(DrawContext context) {
        this.context = context;
    }
//#endif

    void fill(int x1, int y1, int x2, int y2, int color) {
        if (x1 == x2 || y1 == y2) {
            return;
        }
//#if MC == 11701 || MC == 11904
//$$        DrawableHelper.fill(this.matrices, x1, y1, x2, y2, color);
//#else
        this.context.fill(x1, y1, x2, y2, color);
//#endif
    }

    void text(String text, int x, int y, int color, boolean shadow) {
        MinecraftClient client = MinecraftClient.getInstance();
//#if MC == 11701 || MC == 11904
//$$        if (shadow) {
//$$            client.textRenderer.drawWithShadow(this.matrices, text, x, y, color);
//$$        } else {
//$$            client.textRenderer.draw(this.matrices, text, x, y, color);
//$$        }
//#else
        this.context.drawText(client.textRenderer, text, x, y, color, shadow);
//#endif
    }

    int textWidth(String text) {
        return MinecraftClient.getInstance().textRenderer.getWidth(text);
    }

    void item(net.minecraft.item.ItemStack stack, int x, int y) {
//#if MC == 11701
//$$        MinecraftClient.getInstance().getItemRenderer().renderInGui(stack, x, y);
//#elseif MC == 11904
//$$        MinecraftClient.getInstance().getItemRenderer().renderInGui(this.matrices, stack, x, y);
//#else
        this.context.drawItem(stack, x, y);
//#endif
    }

    /** 将后续绘制抬到物品图标之上（旧版本物品在 GUI 中以更高 z 绘制，会盖住普通填充/文字） */
    void pushAboveItems() {
//#if MC == 11701 || MC == 11904
//$$        this.matrices.push();
//$$        this.matrices.translate(0.0, 0.0, 200.0);
//#elseif MC == 12001 || MC == 12101 || MC == 12104
//$$        this.context.getMatrices().push();
//$$        this.context.getMatrices().translate(0.0F, 0.0F, 200.0F);
//#endif
    }

    void popAboveItems() {
//#if MC == 11701 || MC == 11904
//$$        this.matrices.pop();
//#elseif MC == 12001 || MC == 12101 || MC == 12104
//$$        this.context.getMatrices().pop();
//#endif
    }

    /** 绘制模组自带的 GUI 纹理（填充/替换图标等） */
    void texture(String path, int x, int y, int width, int height) {
//#if MC == 11701
//$$        net.minecraft.util.Identifier id = new net.minecraft.util.Identifier("litematlist", path);
//#else
        net.minecraft.util.Identifier id = net.minecraft.util.Identifier.of("litematlist", path);
//#endif
//#if MC == 12108 || MC == 12110 || MC == 12111
        this.context.drawTexture(RenderPipelines.GUI_TEXTURED, id,
                x, y, 0.0F, 0.0F, width, height, width, height);
//#elseif MC == 12104
//$$        this.context.drawTexture(RenderLayer::getGuiTextured, id,
//$$                x, y, 0.0F, 0.0F, width, height, width, height);
//#elseif MC == 12001 || MC == 12101
//$$        this.context.drawTexture(id, x, y, 0.0F, 0.0F, width, height, width, height);
//#elseif MC == 11701 || MC == 11904
//$$        RenderSystem.setShaderTexture(0, id);
//$$        DrawableHelper.drawTexture(this.matrices, x, y, 0.0F, 0.0F, width, height, width, height);
//#endif
    }

    /** 绘制物品及其原版装饰（数量、耐久），装饰与物品处于同一渲染层，数量会盖在图标上方 */
    void itemWithDecorations(net.minecraft.item.ItemStack stack, int x, int y) {
//#if MC == 11701
//$$        MinecraftClient client = MinecraftClient.getInstance();
//$$        client.getItemRenderer().renderInGui(stack, x, y);
//$$        client.getItemRenderer().renderGuiItemOverlay(client.textRenderer, stack, x, y);
//#elseif MC == 11904
//$$        MinecraftClient client = MinecraftClient.getInstance();
//$$        client.getItemRenderer().renderInGui(this.matrices, stack, x, y);
//$$        client.getItemRenderer().renderGuiItemOverlay(this.matrices, client.textRenderer, stack, x, y);
//#elseif MC == 12001 || MC == 12101
//$$        this.context.drawItem(stack, x, y);
//$$        this.context.drawItemInSlot(MinecraftClient.getInstance().textRenderer, stack, x, y);
//#else
        this.context.drawItem(stack, x, y);
        this.context.drawStackOverlay(MinecraftClient.getInstance().textRenderer, stack, x, y);
//#endif
    }

    /** 画一条 1px 屏幕直线（旋转矩阵 + 单次 fill，避免逐像素绘制） */
    void line(double x1, double y1, double x2, double y2, int color) {
        double dx = x2 - x1;
        double dy = y2 - y1;
        double length = Math.sqrt(dx * dx + dy * dy);
        if (length < 0.01) {
            return;
        }
        float angle = (float) Math.atan2(dy, dx);
//#if MC == 12108 || MC == 12110 || MC == 12111
        var matrices = this.context.getMatrices();
        matrices.pushMatrix();
        matrices.translate((float) x1, (float) y1);
        matrices.rotate(angle);
        this.context.fill(0, 0, (int) Math.ceil(length), 1, color);
        matrices.popMatrix();
//#elseif MC == 12001 || MC == 12101 || MC == 12104
//$$        MatrixStack matrices = this.context.getMatrices();
//$$        matrices.push();
//$$        matrices.translate(x1, y1, 0.0);
//$$        matrices.multiply(new Quaternionf().rotateZ(angle));
//$$        this.context.fill(0, 0, (int) Math.ceil(length), 1, color);
//$$        matrices.pop();
//#elseif MC == 11904
//$$        this.matrices.push();
//$$        this.matrices.translate(x1, y1, 0.0);
//$$        this.matrices.multiply(new Quaternionf().rotateZ(angle));
//$$        DrawableHelper.fill(this.matrices, 0, 0, (int) Math.ceil(length), 1, color);
//$$        this.matrices.pop();
//#elseif MC == 11701
//$$        this.matrices.push();
//$$        this.matrices.translate(x1, y1, 0.0);
//$$        this.matrices.multiply(new Quaternion(Vec3f.POSITIVE_Z, angle, false));
//$$        DrawableHelper.fill(this.matrices, 0, 0, (int) Math.ceil(length), 1, color);
//$$        this.matrices.pop();
//#endif
    }

    /** 填充任意四边形（选区立方体表面） */
    void quad(float[] xs, float[] ys, int color) {
//#if MC == 12108 || MC == 12110 || MC == 12111
        // GUI 管线开启背面剔除，按屏幕有向面积统一绕序
        float area = 0.0F;
        for (int i = 0; i < 4; i++) {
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
        Matrix3x2f pose = new Matrix3x2f(this.context.getMatrices());
        ScreenRect scissor = this.context.scissorStack.peekLast();
        this.context.state.addSimpleElement(new QuadElement(pose, xs, ys, color, scissor));
//#else
//$$        scanlineQuad(xs, ys, color);
//#endif
    }

//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104
//$$    /** 旧版本没有任意四边形 API：逐行扫描填充 */
//$$    private void scanlineQuad(float[] xs, float[] ys, int color) {
//$$        MinecraftClient client = MinecraftClient.getInstance();
//$$        int screenWidth = client.getWindow().getScaledWidth();
//$$        int screenHeight = client.getWindow().getScaledHeight();
//$$        float minY = Float.MAX_VALUE;
//$$        float maxY = -Float.MAX_VALUE;
//$$        for (int i = 0; i < 4; i++) {
//$$            minY = Math.min(minY, ys[i]);
//$$            maxY = Math.max(maxY, ys[i]);
//$$        }
//$$        int startY = Math.max(0, (int) Math.floor(minY));
//$$        int endY = Math.min(screenHeight, (int) Math.ceil(maxY));
//$$        for (int y = startY; y < endY; y++) {
//$$            double centerY = y + 0.5;
//$$            double minX = Double.MAX_VALUE;
//$$            double maxX = -Double.MAX_VALUE;
//$$            for (int i = 0; i < 4; i++) {
//$$                int next = (i + 1) % 4;
//$$                double ax = xs[i];
//$$                double ay = ys[i];
//$$                double bx = xs[next];
//$$                double by = ys[next];
//$$                if ((ay <= centerY && by > centerY) || (by <= centerY && ay > centerY)) {
//$$                    double x = ax + (centerY - ay) * (bx - ax) / (by - ay);
//$$                    minX = Math.min(minX, x);
//$$                    maxX = Math.max(maxX, x);
//$$                }
//$$            }
//$$            if (minX < maxX) {
//$$                int startX = Math.max(0, (int) Math.floor(minX));
//$$                int endX = Math.min(screenWidth, (int) Math.ceil(maxX));
//$$                this.fill(startX, y, endX, y + 1, color);
//$$            }
//$$        }
//$$    }
//#endif

//#if MC == 12108 || MC == 12110 || MC == 12111
    /** 任意四边形填充：与原版 GUI 颜色四边形共用管线，一次提交 4 个顶点 */
    private static final class QuadElement implements SimpleGuiElementRenderState {
        private final Matrix3x2f pose;
        private final float[] xs;
        private final float[] ys;
        private final int color;
        @Nullable
        private final ScreenRect scissorArea;
        @Nullable
        private final ScreenRect bounds;

        private QuadElement(Matrix3x2f pose, float[] xs, float[] ys, int color,
                            @Nullable ScreenRect scissorArea) {
            this.pose = pose;
            this.xs = xs;
            this.ys = ys;
            this.color = color;
            this.scissorArea = scissorArea;
            float minX = Float.MAX_VALUE;
            float minY = Float.MAX_VALUE;
            float maxX = -Float.MAX_VALUE;
            float maxY = -Float.MAX_VALUE;
            for (int i = 0; i < 4; i++) {
                minX = Math.min(minX, xs[i]);
                minY = Math.min(minY, ys[i]);
                maxX = Math.max(maxX, xs[i]);
                maxY = Math.max(maxY, ys[i]);
            }
            int rectX = Math.max(-100000, Math.min(100000, MathHelper.floor(minX)));
            int rectY = Math.max(-100000, Math.min(100000, MathHelper.floor(minY)));
            int rectWidth = (int) Math.min(200000L, Math.max(1L, (long) Math.ceil(maxX - minX)));
            int rectHeight = (int) Math.min(200000L, Math.max(1L, (long) Math.ceil(maxY - minY)));
            ScreenRect rect = new ScreenRect(rectX, rectY, rectWidth, rectHeight).transformEachVertex(pose);
            this.bounds = scissorArea != null ? scissorArea.intersection(rect) : rect;
        }

        @Override
//#if MC == 12108
//$$        public void setupVertices(VertexConsumer vertices, float z) {
//$$            for (int i = 0; i < 4; i++) {
//$$                vertices.vertex(this.pose, this.xs[i], this.ys[i], z).color(this.color);
//$$            }
//$$        }
//#else
        public void setupVertices(VertexConsumer vertices) {
            for (int i = 0; i < 4; i++) {
                vertices.vertex(this.pose, this.xs[i], this.ys[i]).color(this.color);
            }
        }
//#endif

        @Override
        public RenderPipeline pipeline() {
            return RenderPipelines.GUI;
        }

        @Override
        public TextureSetup textureSetup() {
            return TextureSetup.empty();
        }

        @Override
        @Nullable
        public ScreenRect scissorArea() {
            return this.scissorArea;
        }

        @Override
        @Nullable
        public ScreenRect bounds() {
            return this.bounds;
        }
    }
//#endif
}
//#endif
