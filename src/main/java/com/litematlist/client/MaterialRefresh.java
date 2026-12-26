package com.litematlist.client;

import com.litematlist.LitematListMod;
import com.litematlist.compat.ScreenCompat;
import com.litematlist.config.Configs;
import com.litematlist.gui.MaterialDataStore;
import com.litematlist.gui.MaterialDetailScreen;
import com.litematlist.gui.ProjectSummaryScreen;
import com.litematlist.hud.MaterialListHudRenderer;
import com.litematlist.integration.MaterialListInjector;
import com.litematlist.schematic.LitematicaBridge;

import net.minecraft.client.gui.screens.Screen;

import java.util.concurrent.TimeUnit;

/** 在客户端 tick 合并同一批设置变化，避免重复解析大投影。 */
public final class MaterialRefresh {
    private static final long DELAY = TimeUnit.SECONDS.toNanos(1);
    private final StableValue<Boolean> syncLayer = new StableValue<>(DELAY);
    private final StableValue<Settings> settings = new StableValue<>(DELAY);

    private record Settings(
            boolean containers,
            boolean entities,
            boolean entityContainers,
            boolean building,
            String statistics,
            String layer) {
        static Settings current() {
            return new Settings(
                    Configs.FeatureToggles.CALCULATE_CONTAINER_DATA.getBooleanValue(),
                    Configs.FeatureToggles.CALC_SCHEMATIC_ENTITIES.getBooleanValue(),
                    Configs.FeatureToggles.CALC_SCHEMATIC_ENTITY_CONTAINERS.getBooleanValue(),
                    Configs.FeatureToggles.CALC_BUILDING_MATERIALS.getBooleanValue(),
                    Configs.Statistics.snapshot(),
                    LitematicaBridge.getRenderLayerStateSignature());
        }
    }

    public void tick() {
        long now = System.nanoTime();
        boolean enabled = Configs.FeatureToggles.SYNC_RENDER_LAYER.getBooleanValue();
        try {
            boolean toggle = syncLayer.changed(enabled, now);
            boolean needsRefresh = settings.changed(Settings.current(), now);
            if (toggle) {
                if (enabled) {
                    MaterialDataStore.snapshotReplacementsForLitematicaEntries();
                } else {
                    MaterialDataStore.restoreReplacementsSnapshot();
                }
            }
            if (needsRefresh) {
                refresh();
            } else if (toggle) {
                MaterialListInjector.invalidateCaches();
            }
        } catch (RuntimeException error) {
            LitematListMod.LOGGER.error("根据统计设置或渲染层刷新材料列表失败", error);
        }
    }

    private void refresh() {
        MaterialListInjector.invalidateCaches();
        MaterialListInjector.clearInjection();
        MaterialListInjector.injectIfNeeded();
        MaterialListHudRenderer.forceRefreshHud();
        Screen current = ScreenCompat.current();
        if (current instanceof MaterialDetailScreen detail) {
            detail.refreshAfterGlobalSettingChange();
        } else if (current instanceof ProjectSummaryScreen project) {
            project.refreshAfterGlobalSettingChange();
        }
    }
}
