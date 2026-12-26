package com.litematlist.api;

import com.litematlist.LitematicReader.MaterialEntry;

import net.minecraft.SharedConstants;
//#if MC >= 260102
//$$ import net.minecraft.core.registries.BuiltInRegistries;
//$$ import net.minecraft.data.registries.VanillaRegistries;
//#endif
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;

public final class PlayerControlRegression {
    private PlayerControlRegression() {}

    public static void run() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
//#if MC >= 260102
        //$$ // 26.x 在加载注册表时才绑定默认物品组件。
//#if MC >= 260300
        //$$ var registries = VanillaRegistries.createWorldLookup();
//#else
        //$$ var registries = VanillaRegistries.createLookup();
//#endif
        //$$ BuiltInRegistries.DATA_COMPONENT_INITIALIZERS.build(registries)
                //$$ .forEach(components -> components.apply());
//#endif

        var pickaxe = Items.DIAMOND_PICKAXE;
        var damaged = new ItemStack(pickaxe);
        damaged.setDamageValue(8);
        var stock = LitematListAPI.newInventory();
        stock.add(pickaxe, damaged, 1);
        stock.add(pickaxe, new ItemStack(pickaxe), 1);

        var generic = new MaterialEntry(pickaxe, "generic", 2);
        var exact = new MaterialEntry(pickaxe, "exact", 1, 0, damaged);
        var rows = LitematListAPI.allocate(List.of(generic, exact), stock);
        if (rows.size() != 2 || rows.get(0).missingCount() != 1 || rows.get(1).missingCount() != 0)
            throw new AssertionError("Exact stock must be allocated before generic stock");
        ItemStack stack = rows.get(1).itemStack();
        if (stack == damaged || stack.getDamageValue() != 8 || stack.getCount() != 1)
            throw new AssertionError("Exact stack must be returned as a copy with its data");
        stack.setDamageValue(4);
        if (damaged.getDamageValue() != 8) throw new AssertionError("Source stack mutated");
        if (!LitematListAPI.snapshot(null, false).isEmpty())
            throw new AssertionError("A withdrawn upload must be empty");
    }
}
