package com.litematlist.preview;

import com.litematlist.LitematListMod;
import com.litematlist.config.Configs;
//#if MC < 260102
import com.litematlist.integration.SyncmaticaBridge;
//#endif
import com.litematlist.schematic.LitematicaBridge;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

import java.nio.file.Path;

/**
 * 打开内置全屏原理图预览（渲染链路已内置在本模组内，不再依赖 SchematicPreview 模组）。
 * 预览会按「同步投影渲染层」的规则只渲染原理图对应层级，切割面正常显示。
 */
public class SchematicPreviewHelper {

    public static boolean isAvailable() {
        return true;
    }

//#if MC < 260102
    /**
     * 打开全屏原理图预览。
     * ESC 提示由全屏界面内部绘制。
     *
     * @param fromLitematica true 表示列表来自「已加载原理图」同步（沿用投影渲染层规则），
     *                       false 表示本地原理图（可在预览内自定义渲染层规则）
     */
//#else
    //$$ /**
     //$$ * 打开全屏原理图预览。
     //$$ * ESC 提示由全屏界面内部绘制。
     //$$ */
    //$$ /** 兼容旧调用：按「来自已加载原理图」处理（继续跟随投影渲染层） */
    //$$ public static void openFullscreenPreview(Screen parent, Path schematicFile) {
        //$$ openFullscreenPreview(parent, schematicFile, true);
    //$$ }
//$$
//#endif
    public static void openFullscreenPreview(
            Screen parent, Path schematicFile, boolean fromLitematica) {
//#if MC < 260102
        if (SyncmaticaBridge.isSyncPath(schematicFile)) {
            // 「在Syncmatica认领的材料」是虚拟材料列表，不是原理图文件，禁止走原理图预览
            LitematListMod.LOGGER.warn("「在Syncmatica认领的材料」不是原理图文件，已跳过预览: {}", schematicFile);
            return;
        }
//#endif
        try {
//#if MC < 260102
            LitematicaBridge.LayerFilter filter =
                    LitematicaBridge.computeRenderLayerFilter(schematicFile);
            // 本地原理图，或「是否同步投影渲染层」关闭时，由预览内的「渲染层规则」自行控制
//#endif
            boolean layerRuleEditable =
                    !fromLitematica || !Configs.FeatureToggles.SYNC_RENDER_LAYER.getBooleanValue();
//#if MC < 260102
            if (layerRuleEditable) {
                filter = null;
            }
//#else
            //$$ LitematicaBridge.LayerFilter filter =
                    //$$ layerRuleEditable
                            //$$ ? null
                            //$$ : LitematicaBridge.computeRenderLayerFilter(schematicFile);
//#endif

            SchematicPreviewWidget widget =
                    new SchematicPreviewWidget(PreviewManager.PREVIEWS_CACHE, true, filter);
            widget.setLocalSchematic(layerRuleEditable);
//#if MC < 12001
            //$$ // 1.19.4 上游预览组件的原理图参数为 java.io.File
//#elseif MC == 12001
            //$$ // 上游预览组件的原理图参数为 java.io.File
//#endif
//#if MC >= 12106
            widget.setSchematic(schematicFile);
//#else
            //$$ widget.setSchematic(schematicFile.toFile());
//#endif
//#if MC < 260200
            Minecraft.getInstance().setScreen(new GuiSchematicPreviewFullscreen(parent, widget));
//#else
            //$$ Minecraft.getInstance()
                    //$$ .gui
                    //$$ .setScreen(new GuiSchematicPreviewFullscreen(parent, widget));
//#endif
        } catch (Exception e) {
            LitematListMod.LOGGER.error("无法打开全屏原理图预览: {}", schematicFile, e);
        }
    }
}
