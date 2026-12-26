package com.litematlist.compat;

//#if MC != 11701
import static net.minecraft.core.registries.BuiltInRegistries.ITEM;
//#else
//$$ import static net.minecraft.core.Registry.ITEM;
//#endif

//#if MC < 12111
import net.minecraft.resources.ResourceLocation;
//#else
//$$ import net.minecraft.resources.Identifier;
//#endif
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

public final class ItemIds {
    private ItemIds() {}

    public static String key(Item item) {
        return ITEM.getKey(item).toString();
    }

    public static Item find(String value) {
//#if MC < 12111
        ResourceLocation id = ResourceLocation.tryParse(value);
//#else
        //$$ Identifier id = Identifier.tryParse(value);
//#endif
        if (id == null) return null;
//#if MC >= 12104
        Item item = ITEM.getValue(id);
//#else
        //$$ Item item = ITEM.get(id);
//#endif
        return item == Items.AIR ? null : item;
    }
}
