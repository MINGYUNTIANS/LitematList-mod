//#if MC == 260102
package com.litematlist.preview;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.gui.BlitRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import com.mojang.blaze3d.textures.GpuSampler;
import com.mojang.blaze3d.textures.GpuTextureView;
import fi.dy.masa.malilib.render.GuiContext;
import org.apache.commons.lang3.tuple.Pair;
import org.joml.Matrix3x2f;
import org.joml.Matrix3x2fStack;

/** 26.x（Mojang 映射）的全屏预览 2D 覆盖层绘制工具。 */
class PreviewOverlay26 {

    private final GuiGraphicsExtractor context;

    PreviewOverlay26(GuiGraphicsExtractor context) {
        this.context = context;
    }

    void fill(int x1, int y1, int x2, int y2, int color) {
        if (x1 != x2 && y1 != y2) {
            this.context.fill(x1, y1, x2, y2, color);
        }
    }

    void text(String text, int x, int y, int color, boolean shadow) {
        this.context.text(Minecraft.getInstance().font, text, x, y, color, shadow);
    }

    int textWidth(String text) {
        return Minecraft.getInstance().font.width(text);
    }

    void item(ItemStack stack, int x, int y) {
        this.context.item(stack, x, y);
    }

    /** 绘制模组自带的 GUI 纹理（填充/替换图标等） */
    void texture(String path, int x, int y, int width, int height) {
        GuiContext ctx = GuiContext.fromGuiGraphics(this.context);
        Identifier id = Identifier.fromNamespaceAndPath("litematlist", path);
        Pair<GpuTextureView, GpuSampler> pair = ctx.bindTexture(id);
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

    /** 绘制物品及其原版装饰（数量、耐久），装饰与物品处于同一渲染层，数量会盖在图标上方 */
    void itemWithDecorations(ItemStack stack, int x, int y) {
        this.context.item(stack, x, y);
        this.context.itemDecorations(Minecraft.getInstance().font, stack, x, y);
    }

    /** 1px 屏幕直线：旋转矩阵 + 单次 fill */
    void line(double x1, double y1, double x2, double y2, int color) {
        double dx = x2 - x1;
        double dy = y2 - y1;
        double length = Math.sqrt(dx * dx + dy * dy);
        if (length < 0.01) {
            return;
        }
        float angle = (float) Math.atan2(dy, dx);
        Matrix3x2fStack pose = this.context.pose();
        pose.pushMatrix();
        pose.translate((float) x1, (float) y1);
        pose.rotate(angle);
        this.context.fill(0, 0, (int) Math.ceil(length), 1, color);
        pose.popMatrix();
    }

    /** 任意四边形：逐行扫描填充（26.x 使用与 1.21.10 不同的渲染状态 API） */
    void quad(float[] xs, float[] ys, int color) {
        int screenWidth = this.context.guiWidth();
        int screenHeight = this.context.guiHeight();
        float minY = Float.MAX_VALUE;
        float maxY = -Float.MAX_VALUE;
        for (int i = 0; i < 4; i++) {
            minY = Math.min(minY, ys[i]);
            maxY = Math.max(maxY, ys[i]);
        }
        int startY = Math.max(0, (int) Math.floor(minY));
        int endY = Math.min(screenHeight, (int) Math.ceil(maxY));
        for (int y = startY; y < endY; y++) {
            double centerY = y + 0.5;
            double minX = Double.MAX_VALUE;
            double maxX = -Double.MAX_VALUE;
            for (int i = 0; i < 4; i++) {
                int next = (i + 1) % 4;
                double ax = xs[i];
                double ay = ys[i];
                double bx = xs[next];
                double by = ys[next];
                if ((ay <= centerY && by > centerY) || (by <= centerY && ay > centerY)) {
                    double x = ax + (centerY - ay) * (bx - ax) / (by - ay);
                    minX = Math.min(minX, x);
                    maxX = Math.max(maxX, x);
                }
            }
            if (minX < maxX) {
                int startX = Math.max(0, (int) Math.floor(minX));
                int endX = Math.min(screenWidth, (int) Math.ceil(maxX));
                this.fill(startX, y, endX, y + 1, color);
            }
        }
    }
}
//#elseif MC == 260200
package com.litematlist.preview;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.gui.BlitRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import com.mojang.blaze3d.textures.GpuSampler;
import com.mojang.blaze3d.textures.GpuTextureView;
import fi.dy.masa.malilib.render.GuiContext;
import org.apache.commons.lang3.tuple.Pair;
import org.joml.Matrix3x2f;
import org.joml.Matrix3x2fStack;

/** 26.x（Mojang 映射）的全屏预览 2D 覆盖层绘制工具。 */
class PreviewOverlay26 {

    private final GuiGraphicsExtractor context;

    PreviewOverlay26(GuiGraphicsExtractor context) {
        this.context = context;
    }

    void fill(int x1, int y1, int x2, int y2, int color) {
        if (x1 != x2 && y1 != y2) {
            this.context.fill(x1, y1, x2, y2, color);
        }
    }

    void text(String text, int x, int y, int color, boolean shadow) {
        this.context.text(Minecraft.getInstance().font, text, x, y, color, shadow);
    }

    int textWidth(String text) {
        return Minecraft.getInstance().font.width(text);
    }

    void item(ItemStack stack, int x, int y) {
        this.context.item(stack, x, y);
    }

    /** 绘制模组自带的 GUI 纹理（填充/替换图标等） */
    void texture(String path, int x, int y, int width, int height) {
        GuiContext ctx = GuiContext.fromGuiGraphics(this.context);
        Identifier id = Identifier.fromNamespaceAndPath("litematlist", path);
        Pair<GpuTextureView, GpuSampler> pair = ctx.bindTexture(id);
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

    /** 绘制物品及其原版装饰（数量、耐久），装饰与物品处于同一渲染层，数量会盖在图标上方 */
    void itemWithDecorations(ItemStack stack, int x, int y) {
        this.context.item(stack, x, y);
        this.context.itemDecorations(Minecraft.getInstance().font, stack, x, y);
    }

    /** 1px 屏幕直线：旋转矩阵 + 单次 fill */
    void line(double x1, double y1, double x2, double y2, int color) {
        double dx = x2 - x1;
        double dy = y2 - y1;
        double length = Math.sqrt(dx * dx + dy * dy);
        if (length < 0.01) {
            return;
        }
        float angle = (float) Math.atan2(dy, dx);
        Matrix3x2fStack pose = this.context.pose();
        pose.pushMatrix();
        pose.translate((float) x1, (float) y1);
        pose.rotate(angle);
        this.context.fill(0, 0, (int) Math.ceil(length), 1, color);
        pose.popMatrix();
    }

    /** 任意四边形：逐行扫描填充（26.x 使用与 1.21.10 不同的渲染状态 API） */
    void quad(float[] xs, float[] ys, int color) {
        int screenWidth = this.context.guiWidth();
        int screenHeight = this.context.guiHeight();
        float minY = Float.MAX_VALUE;
        float maxY = -Float.MAX_VALUE;
        for (int i = 0; i < 4; i++) {
            minY = Math.min(minY, ys[i]);
            maxY = Math.max(maxY, ys[i]);
        }
        int startY = Math.max(0, (int) Math.floor(minY));
        int endY = Math.min(screenHeight, (int) Math.ceil(maxY));
        for (int y = startY; y < endY; y++) {
            double centerY = y + 0.5;
            double minX = Double.MAX_VALUE;
            double maxX = -Double.MAX_VALUE;
            for (int i = 0; i < 4; i++) {
                int next = (i + 1) % 4;
                double ax = xs[i];
                double ay = ys[i];
                double bx = xs[next];
                double by = ys[next];
                if ((ay <= centerY && by > centerY) || (by <= centerY && ay > centerY)) {
                    double x = ax + (centerY - ay) * (bx - ax) / (by - ay);
                    minX = Math.min(minX, x);
                    maxX = Math.max(maxX, x);
                }
            }
            if (minX < maxX) {
                int startX = Math.max(0, (int) Math.floor(minX));
                int endX = Math.min(screenWidth, (int) Math.ceil(maxX));
                this.fill(startX, y, endX, y + 1, color);
            }
        }
    }
}
//#else
package com.litematlist.preview;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.render.TextureSetup;
//#if MC == 260400
import net.minecraft.client.gui.GuiPipeline;
//#else
import net.minecraft.client.renderer.RenderPipelines;
//#endif
import net.minecraft.client.renderer.state.gui.BlitRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import fi.dy.masa.malilib.render.GuiContext;
import org.apache.commons.lang3.tuple.Pair;
import org.joml.Matrix3x2f;
import org.joml.Matrix3x2fStack;

/** 26.x（Mojang 映射）的全屏预览 2D 覆盖层绘制工具。 */
class PreviewOverlay26 {

    private final GuiGraphicsExtractor context;

    PreviewOverlay26(GuiGraphicsExtractor context) {
        this.context = context;
    }

    void fill(int x1, int y1, int x2, int y2, int color) {
        if (x1 != x2 && y1 != y2) {
            this.context.fill(x1, y1, x2, y2, color);
        }
    }

    void text(String text, int x, int y, int color, boolean shadow) {
        this.context.text(Minecraft.getInstance().font, text, x, y, color, shadow);
    }

    int textWidth(String text) {
        return Minecraft.getInstance().font.width(text);
    }

    void item(ItemStack stack, int x, int y) {
        this.context.item(stack, x, y);
    }

    /** 绘制模组自带的 GUI 纹理（填充/替换图标等） */
    void texture(String path, int x, int y, int width, int height) {
        GuiContext ctx = GuiContext.fromGuiGraphics(this.context);
        Identifier id = Identifier.fromNamespaceAndPath("litematlist", path);
        Pair<GpuTextureView, GpuSampler> pair = ctx.bindTexture(id);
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

    /** 绘制物品及其原版装饰（数量、耐久），装饰与物品处于同一渲染层，数量会盖在图标上方 */
    void itemWithDecorations(ItemStack stack, int x, int y) {
        this.context.item(stack, x, y);
        this.context.itemDecorations(Minecraft.getInstance().font, stack, x, y);
    }

    /** 1px 屏幕直线：旋转矩阵 + 单次 fill */
    void line(double x1, double y1, double x2, double y2, int color) {
        double dx = x2 - x1;
        double dy = y2 - y1;
        double length = Math.sqrt(dx * dx + dy * dy);
        if (length < 0.01) {
            return;
        }
        float angle = (float) Math.atan2(dy, dx);
        Matrix3x2fStack pose = this.context.pose();
        pose.pushMatrix();
        pose.translate((float) x1, (float) y1);
        pose.rotate(angle);
        this.context.fill(0, 0, (int) Math.ceil(length), 1, color);
        pose.popMatrix();
    }

    /** 任意四边形：逐行扫描填充（26.x 使用与 1.21.10 不同的渲染状态 API） */
    void quad(float[] xs, float[] ys, int color) {
        int screenWidth = this.context.guiWidth();
        int screenHeight = this.context.guiHeight();
        float minY = Float.MAX_VALUE;
        float maxY = -Float.MAX_VALUE;
        for (int i = 0; i < 4; i++) {
            minY = Math.min(minY, ys[i]);
            maxY = Math.max(maxY, ys[i]);
        }
        int startY = Math.max(0, (int) Math.floor(minY));
        int endY = Math.min(screenHeight, (int) Math.ceil(maxY));
        for (int y = startY; y < endY; y++) {
            double centerY = y + 0.5;
            double minX = Double.MAX_VALUE;
            double maxX = -Double.MAX_VALUE;
            for (int i = 0; i < 4; i++) {
                int next = (i + 1) % 4;
                double ax = xs[i];
                double ay = ys[i];
                double bx = xs[next];
                double by = ys[next];
                if ((ay <= centerY && by > centerY) || (by <= centerY && ay > centerY)) {
                    double x = ax + (centerY - ay) * (bx - ax) / (by - ay);
                    minX = Math.min(minX, x);
                    maxX = Math.max(maxX, x);
                }
            }
            if (minX < maxX) {
                int startX = Math.max(0, (int) Math.floor(minX));
                int endX = Math.min(screenWidth, (int) Math.ceil(maxX));
                this.fill(startX, y, endX, y + 1, color);
            }
        }
    }
}
//#endif
