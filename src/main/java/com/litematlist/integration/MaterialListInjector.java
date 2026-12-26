package com.litematlist.integration;

import com.litematlist.LitematListMod;
import com.litematlist.LitematicReader;
import com.litematlist.gui.MaterialListScreen;
import com.litematlist.gui.MaterialListScreen.LoadedEntry;
import com.litematlist.material.upload.UploadSelection;
import com.litematlist.material.upload.UploadedMaterials;

import fi.dy.masa.litematica.data.DataManager;
import fi.dy.masa.litematica.materials.MaterialListBase;
import fi.dy.masa.litematica.materials.MaterialListEntry;
import fi.dy.masa.litematica.materials.MaterialListUtils;

import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** 将普通上传清单提供给 Litematica 和 TweakerMore。 */
public final class MaterialListInjector {
    private static final long REFRESH_INTERVAL_MS = 5_000;
    private static final long WARNING_INTERVAL_MS = 30_000;
    private static String lastSource;
    private static long nextRefresh;
    private static long nextWarning;
    private static boolean failed;

    private MaterialListInjector() {}

    public static void injectIfNeeded() {
        LoadedEntry uploaded = MaterialListScreen.getUploadedEntry();
        if (uploaded == null) return;
        // 外部覆盖时立即恢复。读取失败的来源按刷新间隔重试，避免每 tick 解析文件。
        if (UploadSelection.key(uploaded).equals(lastSource)
                && System.currentTimeMillis() < nextRefresh
                && (failed || DataManager.getMaterialList() instanceof InjectedMaterialList)) {
            return;
        }
        inject(uploaded);
    }

    public static void inject(LoadedEntry entry) {
        List<MaterialListEntry> materials = new ArrayList<>();
        for (LitematicReader.MaterialEntry row : UploadedMaterials.read(entry)) {
            ItemStack stack = row.isExact() ? row.exactStack().copy() : new ItemStack(row.item());
            if (stack.isEmpty()) continue;
            stack.setCount(1);
            materials.add(new MaterialListEntry(stack, row.totalCount(), row.totalCount(), 0, 0));
        }

        long now = System.currentTimeMillis();
        String source = UploadSelection.key(entry);
        if (!source.equals(lastSource)) nextWarning = 0;
        lastSource = source;
        nextRefresh = now + REFRESH_INTERVAL_MS;
        failed = materials.isEmpty();
        if (failed) {
            removeInjectedList();
            if (now >= nextWarning) {
                LitematListMod.LOGGER.warn("未能从 {} 读取有效材料", entry.name());
                nextWarning = now + WARNING_INTERVAL_MS;
            }
            return;
        }

        InjectedMaterialList injected = new InjectedMaterialList(entry.name());
        injected.setMaterialListEntries(materials);
        Minecraft client = Minecraft.getInstance();
        if (client.player != null) {
            MaterialListUtils.updateAvailableCounts(injected.getMaterialsAll(), client.player);
        }
        DataManager.setMaterialList(injected);
    }

    public static void clearInjection() {
        lastSource = null;
        removeInjectedList();
    }

    private static void removeInjectedList() {
        if (DataManager.getMaterialList() instanceof InjectedMaterialList) {
            DataManager.setMaterialList(null);
        }
    }

    private static final class InjectedMaterialList extends MaterialListBase {
        private final String name;

        public InjectedMaterialList(String name) {
            this.name = name;
        }

        @Override
        public String getName() {
            return this.name;
        }

        @Override
        public String getTitle() {
            return this.name;
        }

        @Override
        public void reCreateMaterialList() {
            // 不需要重新创建，由本模组手动管理
        }
    }
}
