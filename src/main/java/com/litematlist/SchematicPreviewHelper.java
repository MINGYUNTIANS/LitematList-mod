package com.litematlist;

import com.litematlist.preview.GuiSchematicPreviewFullscreen;
import com.litematlist.preview.PreviewManager;
import com.litematlist.preview.SchematicPreviewWidget;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;

import java.nio.file.Path;

/**
 * 打开内置全屏原理图预览（渲染链路已内置在本模组内，不再依赖 SchematicPreview 模组）。
 * 预览会按「同步投影渲染层」的规则只渲染原理图对应层级，切割面正常显示。
 */
public class SchematicPreviewHelper {

    /** 内置预览恒可用 */
    public static boolean isAvailable() {
        return true;
    }

    /**
     * 打开全屏原理图预览。
     * ESC 提示由全屏界面内部绘制。
     *
     * @param fromLitematica true 表示列表来自「已加载原理图」同步（沿用投影渲染层规则），
     *                       false 表示本地原理图（可在预览内自定义渲染层规则）
     */
    public static void openFullscreenPreview(Screen parent, Path schematicFile, boolean fromLitematica) {
        if (com.litematlist.SyncmaticaBridge.isSyncPath(schematicFile)) {
            // 「在Syncmatica认领的材料」是虚拟材料列表，不是原理图文件，禁止走原理图预览
            LitematListMod.LOGGER.warn("「在Syncmatica认领的材料」不是原理图文件，已跳过预览: {}", schematicFile);
            return;
        }
        try {
            LitematicaBridge.LayerFilter filter = LitematicaBridge.computeRenderLayerFilter(schematicFile);
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111 || MC == 260102 || MC == 260200 || MC == 260300
            // 本地原理图，或「是否同步投影渲染层」关闭时，由预览内的「渲染层规则」自行控制
            boolean layerRuleEditable = !fromLitematica
                    || !com.litematlist.config.Configs.FeatureToggles.SYNC_RENDER_LAYER.getBooleanValue();
            if (layerRuleEditable) {
                filter = null;
            }
//#endif
            LitematListMod.LOGGER.info("打开内置全屏预览: {} (层级过滤={})",
                    schematicFile, filter == null ? "无" : filter.signature());

            SchematicPreviewWidget widget = new SchematicPreviewWidget(PreviewManager.PREVIEWS_CACHE, true, filter);
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111 || MC == 260102 || MC == 260200 || MC == 260300
            widget.setLocalSchematic(layerRuleEditable);
//#endif
//#if MC == 11701 || MC == 11904
//$$            // 1.19.4 上游预览组件的原理图参数为 java.io.File
//#elseif MC == 12001
//$$            // 上游预览组件的原理图参数为 java.io.File
//#endif
//#if MC == 12108 || MC == 12110 || MC == 12111
            widget.setSchematic(schematicFile);
//#elseif MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104
//$$            widget.setSchematic(schematicFile.toFile());
//#endif
            MinecraftClient.getInstance().setScreen(new GuiSchematicPreviewFullscreen(parent, widget));
        } catch (Exception e) {
            LitematListMod.LOGGER.error("无法打开全屏原理图预览: {}", schematicFile, e);
        }
    }
}