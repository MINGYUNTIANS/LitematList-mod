package com.litematlist.preview;

import com.litematlist.LitematListMod;

import it.unimi.dsi.fastutil.objects.ObjectArraySet;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
//#if MC < 12111
import net.minecraft.resources.ResourceLocation;
//#else
//$$ import net.minecraft.resources.Identifier;
//#endif

import java.util.Set;

/**
 * 内置全屏预览的静态入口（对应上游 SchematicPreview 类）：
 * 管理原理图加载缓存与每 tick 回调（相机跟随、层级跟随重建）。
 */
public final class PreviewManager {

    public static final PreviewsCache PREVIEWS_CACHE = new PreviewsCache();
    private static final Set<Runnable> tickables = new ObjectArraySet<>();

    private PreviewManager() {}

    public static void init() {
        ClientTickEvents.END_CLIENT_TICK.register(
                mc -> {
                    PREVIEWS_CACHE.tickClose();
                    if (!tickables.isEmpty()) {
                        for (Runnable tick : tickables) {
                            tick.run();
                        }
                    }
                });
    }

    public static void addTickable(Runnable tickAction) {
        tickables.add(tickAction);
    }

    public static void removeTickable(Runnable tickAction) {
        tickables.remove(tickAction);
    }

//#if MC < 12101
    //$$ /**
     //$$ * 1.19.4/1.20.1 无 GUI 精灵图集：图标必须以完整纹理路径引用
     //$$ * （assets/litematlist/textures/gui/sprites/&lt;name&gt;.png），不能只给精灵名。
     //$$ */
//#endif
//#if MC < 12111
    public static ResourceLocation sprite(String path) {
//#endif
//#if MC >= 12101 && MC < 12111
        return ResourceLocation.fromNamespaceAndPath(LitematListMod.MOD_ID, path);
//#elseif MC < 12101
        //$$ return new ResourceLocation(LitematListMod.MOD_ID, "textures/gui/sprites/" + path + ".png");
//#else
    //$$ public static Identifier sprite(String path) {
        //$$ return Identifier.fromNamespaceAndPath(LitematListMod.MOD_ID, path);
//#endif
    }
}
