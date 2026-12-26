package com.litematlist.mixin;

import com.litematlist.stocking.ChestCacheHolder;

import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.lang.reflect.Field;

/**
 * 覆盖「箱子追踪」（ChestTracker）的库存有效期判定：
 * 使用本模组「缓存配置」中设置的容器缓存有效时间（小时）。
 * 目标方法名在不同 ChestTracker 版本中不同（2.6.7 为 lambda$setup$6，2.8.4 为 lambda$setup$7 或 lambda$setup$4）。
 * 字段读取的 @Redirect 第一个参数是字段所属对象（MemoryLifetime 枚举），
 * 用 @Coerce Object 接收以避免编译期依赖 ChestTracker。
 */
@Mixin(targets = "red.jackf.chesttracker.impl.memory.MemoryIntegrity", remap = false)
public class MixinChestTrackerMemoryIntegrity {

    @Redirect(
            method = {"lambda$setup$7", "lambda$setup$6", "lambda$setup$4"},
            at =
                    @At(
                            value = "FIELD",
                            target =
                                    "Lred/jackf/chesttracker/impl/memory/metadata/IntegritySettings$MemoryLifetime;seconds:Ljava/lang/Long;",
                            opcode = Opcodes.GETFIELD),
            require = 0)
    private static Long litematlist_overrideLifetimeSeconds(@Coerce Object lifetime) {
        // 读取原值，保留「永不失效」（seconds == null）的语义
        try {
            Field seconds = lifetime.getClass().getField("seconds");
            if (seconds.get(lifetime) == null) return null;
        } catch (Throwable ignored) {
            return null;
        }
        double hours = Math.max(0.1, Math.min(9999.9, ChestCacheHolder.hours));
        return Math.max(1L, Math.round(hours * 3600.0));
    }
}
