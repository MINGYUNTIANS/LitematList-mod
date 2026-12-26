package com.litematlist.api;

import com.litematlist.LitematicReader.MaterialEntry;
import com.litematlist.gui.MaterialListScreen;
import com.litematlist.material.upload.UploadedMaterials;

import fi.dy.masa.malilib.util.InventoryUtils;

import net.minecraft.client.Minecraft;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** PlayerControl++ 独立上传区的成品清单。请在客户端线程读取。 */
public class LitematListAPI {
    public record MaterialItem(ItemStack itemStack, int totalCount, int missingCount) {
        public int availableCount() {
            return totalCount - missingCount;
        }
    }

    /** 读取当前有效需求，背包和潜影盒中的库存只扣减一次。 */
    public static List<MaterialItem> getMaterialList() {
        return snapshot(MaterialListScreen.getPlayerControlEntry(), false);
    }

    /** 是否选中了仍存在的 PlayerControl++ 上传条目。 */
    public static boolean isAvailable() {
        return MaterialListScreen.getPlayerControlEntry() != null;
    }

    public static String getMaterialListName() {
        var entry = MaterialListScreen.getPlayerControlEntry();
        return entry == null ? null : entry.name();
    }

    static List<MaterialItem> snapshot(MaterialListScreen.LoadedEntry entry, boolean includeWorld) {
        List<MaterialEntry> materials = UploadedMaterials.read(entry);
        if (materials.isEmpty()) return List.of();
        var inventory = newInventory();
        addInventory(inventory);
        if (includeWorld) {
            for (var container : PcaContainerAPI.getContainerItemsDetailed()) {
                ItemStack stack = container.itemStack();
                inventory.add(stack.getItem(), stack, stack.getCount());
            }
        }

        return allocate(materials, inventory);
    }

    static UploadInventory<Item, ItemStack> newInventory() {
//#if MC >= 12101
        return new UploadInventory<>(ItemStack::isSameItemSameComponents);
//#else
        //$$ return new UploadInventory<>(ItemStack::isSameItemSameTags);
//#endif
    }

    static List<MaterialItem> allocate(
            List<MaterialEntry> materials, UploadInventory<Item, ItemStack> inventory) {
        // 精确项先分配，普通项只能使用剩余库存。返回顺序仍跟随清单。
        int[] missing = new int[materials.size()];
        for (int i = 0; i < materials.size(); i++) {
            MaterialEntry row = materials.get(i);
            if (row.isExact())
                missing[i] = inventory.missing(row.item(), row.exactStack(), row.totalCount());
        }
        List<MaterialItem> result = new ArrayList<>(materials.size());
        for (int i = 0; i < materials.size(); i++) {
            MaterialEntry row = materials.get(i);
            if (!row.isExact()) missing[i] = inventory.missing(row.item(), null, row.totalCount());
            ItemStack stack = row.isExact() ? row.exactStack().copy() : new ItemStack(row.item());
            if (stack.isEmpty()) continue;
            stack.setCount(1);
            result.add(new MaterialItem(stack, row.totalCount(), missing[i]));
        }
        return result;
    }

    private static void addInventory(UploadInventory<Item, ItemStack> inventory) {
        var player = Minecraft.getInstance().player;
        if (player == null) return;
        var slots = player.getInventory();
        for (int i = 0; i < slots.getContainerSize(); i++) {
            ItemStack stack = slots.getItem(i);
            if (stack.isEmpty()) continue;
            inventory.add(stack.getItem(), stack, stack.getCount());
            if (!InventoryUtils.shulkerBoxHasItems(stack)) continue;
            for (ItemStack stored : InventoryUtils.getStoredItems(stack)) {
                if (!stored.isEmpty()) inventory.add(stored.getItem(), stored, stored.getCount());
            }
        }
    }
}
