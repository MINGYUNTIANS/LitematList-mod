package com.litematlist.stocking;

import com.litematlist.LitematListMod;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
//#if MC < 12111
import net.minecraft.resources.ResourceLocation;
//#else
//$$ import net.minecraft.resources.Identifier;
//#endif
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * 通过反射读取“箱子追踪”（ChestTracker）当前已加载的记忆库。
 * 不添加编译期依赖：未安装 / API 不匹配时整体降级为不可用。
 * 同时兼容新版（2.x API）与旧版 1.1.x 的 MemoryDatabase。
 */
public final class ChestTrackerBridge {

    /** 从 ChestTracker 读取到的一条容器记忆 */
    public record ContainerMemory(
            BlockPos root,
            List<BlockPos> otherPositions,
            Block block,
            List<ItemStack> items,
            Integer entityId,
            UUID entityUuid,
            boolean legacy) {}

    private static boolean resolved = false;
    private static boolean available = false;

    private static Object memoryBankAccess = null;
    private static Method getLoadedMethod;
    private static Method getMemoryKeysMethod;
    private static Method getKeyMethod;
    private static Method getMemoriesMethod;
    private static Method itemsMethod;
    private static Method otherPositionsMethod;
    private static Method containerMethod;
    private static Method entityIdMethod;
    private static Method entityUuidMethod;

    /** 旧版 1.1.x：red.jackf.chesttracker.memory.MemoryDatabase */
    private static boolean legacyMode = false;

    private static Method legacyGetCurrentMethod;
    private static Method legacyGetAllMemoriesMethod;
    private static Method legacyGetPositionMethod;
    private static Method legacyGetItemsMethod;

    private ChestTrackerBridge() {}

    public static boolean isAvailable() {
        resolve();
        return available;
    }

    private static void resolve() {
        if (resolved) return;
        resolved = true;
        if (!FabricLoader.getInstance().isModLoaded("chesttracker")) {
            return;
        }
        try {
            Class<?> accessClass =
                    Class.forName("red.jackf.chesttracker.api.memory.MemoryBankAccess");
            memoryBankAccess = accessClass.getField("INSTANCE").get(null);
            getLoadedMethod = accessClass.getMethod("getLoaded");

            Class<?> bankClass = Class.forName("red.jackf.chesttracker.api.memory.MemoryBank");
            getMemoryKeysMethod = findMethod(bankClass, "getMemoryKeys", 0);
            getKeyMethod = findMethod(bankClass, "getKey", 1);

            Class<?> keyClass = Class.forName("red.jackf.chesttracker.api.memory.MemoryKey");
            getMemoriesMethod = findMethod(keyClass, "getMemories", 0);

            Class<?> memoryClass = Class.forName("red.jackf.chesttracker.api.memory.Memory");
            itemsMethod = findMethod(memoryClass, "items", 0);
            otherPositionsMethod = findMethod(memoryClass, "otherPositions", 0);
            containerMethod = findMethod(memoryClass, "container", 0);
            entityIdMethod = findMethod(memoryClass, "entityId", 0);
            entityUuidMethod = findMethod(memoryClass, "entityUuid", 0);

            available =
                    getLoadedMethod != null
                            && getMemoryKeysMethod != null
                            && getKeyMethod != null
                            && getMemoriesMethod != null
                            && itemsMethod != null;
            if (available) {

                return;
            }
        } catch (Throwable t) {
            available = false;
        }

        // 旧版 1.1.x（1.17.1 / 1.19.4）：MemoryDatabase + Memory
        try {
            Class<?> databaseClass = Class.forName("red.jackf.chesttracker.memory.MemoryDatabase");
            Method getCurrent = databaseClass.getMethod("getCurrent");
            Method getAllMemories = findMethod(databaseClass, "getAllMemories", 1);
            Class<?> memoryClass = Class.forName("red.jackf.chesttracker.memory.Memory");
            Method getPosition = findMethod(memoryClass, "getPosition", 0);
            Method getItems = findMethod(memoryClass, "getItems", 0);
            if (getAllMemories != null && getPosition != null && getItems != null) {
                legacyGetCurrentMethod = getCurrent;
                legacyGetAllMemoriesMethod = getAllMemories;
                legacyGetPositionMethod = getPosition;
                legacyGetItemsMethod = getItems;
                legacyMode = true;
                available = true;
            }
        } catch (Throwable t) {
            available = false;
            LitematListMod.LOGGER.warn("[Stocking] 箱子追踪缓存接入失败: {}", t.toString());
        }
    }

    private static Method findMethod(Class<?> clazz, String name, int parameterCount) {
        for (Method method : clazz.getMethods()) {
            if (method.getName().equals(name) && method.getParameterCount() == parameterCount) {
                return method;
            }
        }
        return null;
    }

    /** 读取某个维度下的全部容器记忆；不可用或未加载时返回空列表。 */
    public static List<ContainerMemory> getMemories(String dimensionId) {
        resolve();
        if (!available) return Collections.emptyList();
        if (legacyMode) return getLegacyMemories(dimensionId);
        try {
            Object loadedOpt = getLoadedMethod.invoke(memoryBankAccess);
            if (!(loadedOpt instanceof Optional<?> opt) || opt.isEmpty())
                return Collections.emptyList();
            Object bank = opt.get();
            Object keysObj = getMemoryKeysMethod.invoke(bank);
            if (!(keysObj instanceof Set<?> keys)) return Collections.emptyList();

            Object matchedKey = null;
            for (Object key : keys) {
                if (key != null && dimensionId.equals(key.toString())) {
                    matchedKey = key;
                    break;
                }
            }
            if (matchedKey == null) return Collections.emptyList();

            Object keyOpt = invokeGetKey(bank, matchedKey);
            if (!(keyOpt instanceof Optional<?> keyOpt2) || keyOpt2.isEmpty())
                return Collections.emptyList();
            Object memoryKey = keyOpt2.get();

            Object memoriesObj = getMemoriesMethod.invoke(memoryKey);
            if (!(memoriesObj instanceof Map<?, ?> memories)) return Collections.emptyList();

            List<ContainerMemory> result = new ArrayList<>(memories.size());
            for (Map.Entry<?, ?> entry : memories.entrySet()) {
                if (!(entry.getKey() instanceof BlockPos root)) continue;
                Object memory = entry.getValue();
                if (memory == null) continue;

                List<BlockPos> others = new ArrayList<>();
                if (otherPositionsMethod != null) {
                    Object othersObj = otherPositionsMethod.invoke(memory);
                    if (othersObj instanceof List<?> list) {
                        for (Object posObj : list) {
                            if (posObj instanceof BlockPos pos) others.add(pos);
                        }
                    }
                }

                Block block = null;
                if (containerMethod != null) {
                    Object containerObj = containerMethod.invoke(memory);
                    if (containerObj instanceof Optional<?> containerOpt
                            && containerOpt.isPresent()
                            && containerOpt.get() instanceof Block b) {
                        block = b;
                    }
                }

                List<ItemStack> items = new ArrayList<>();
                Object itemsObj = itemsMethod.invoke(memory);
                if (itemsObj instanceof List<?> list) {
                    for (Object stackObj : list) {
                        if (stackObj instanceof ItemStack stack && !stack.isEmpty()) {
                            items.add(stack.copy());
                        }
                    }
                }

                Integer entityId = null;
                if (entityIdMethod != null) {
                    Object idObj = entityIdMethod.invoke(memory);
                    if (idObj instanceof Integer id) entityId = id;
                }
                UUID entityUuid = null;
                if (entityUuidMethod != null) {
                    Object uuidObj = entityUuidMethod.invoke(memory);
                    if (uuidObj instanceof UUID uuid) entityUuid = uuid;
                }

                result.add(
                        new ContainerMemory(
                                root, others, block, items, entityId, entityUuid, false));
            }
            return result;
        } catch (Throwable t) {
            LitematListMod.LOGGER.warn("[Stocking] 读取箱子追踪记忆失败: {}", t.toString());
            return Collections.emptyList();
        }
    }

    /** 旧版 1.1.x：MemoryDatabase#getAllMemories(Identifier) */
    private static List<ContainerMemory> getLegacyMemories(String dimensionId) {
        try {
            Object database = legacyGetCurrentMethod.invoke(null);
            if (database == null) return Collections.emptyList();
//#if MC < 12111
            ResourceLocation dimId = ResourceLocation.tryParse(dimensionId);
//#else
            //$$ Identifier dimId = Identifier.tryParse(dimensionId);
//#endif
            if (dimId == null) return Collections.emptyList();
            Object memoriesObj = legacyGetAllMemoriesMethod.invoke(database, dimId);
            if (!(memoriesObj instanceof Collection<?> memories)) return Collections.emptyList();

            List<ContainerMemory> result = new ArrayList<>(memories.size());
            for (Object memory : memories) {
                if (memory == null) continue;
                Object posObj = legacyGetPositionMethod.invoke(memory);
                if (!(posObj instanceof BlockPos root)) continue;

                List<ItemStack> items = new ArrayList<>();
                Object itemsObj = legacyGetItemsMethod.invoke(memory);
                if (itemsObj instanceof List<?> list) {
                    for (Object stackObj : list) {
                        if (stackObj instanceof ItemStack stack && !stack.isEmpty()) {
                            items.add(stack.copy());
                        }
                    }
                }
                result.add(
                        new ContainerMemory(
                                root, Collections.emptyList(), null, items, null, null, true));
            }
            return result;
        } catch (Throwable t) {
            LitematListMod.LOGGER.warn("[Stocking] 读取箱子追踪记忆失败: {}", t.toString());
            return Collections.emptyList();
        }
    }

    private static Object invokeGetKey(Object bank, Object key) throws Exception {
        for (Method method : bank.getClass().getMethods()) {
            if (!method.getName().equals("getKey") || method.getParameterCount() != 1) continue;
            Class<?> param = method.getParameterTypes()[0];
            if (param.isInstance(key)) {
                return method.invoke(bank, key);
            }
        }
        return getKeyMethod.invoke(bank, key);
    }
}
