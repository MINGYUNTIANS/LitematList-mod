package com.litematlist.stocking;

//#if MC < 260102
/**
 * 容器缓存有效时间（小时）的全局持有者。
 * 由 1.21.10 的「缓存配置」界面写入，并供箱子追踪（ChestTracker）的有效期 Mixin 读取。
 */
//#else
//$$ /**
 //$$ * 容器缓存有效时间（小时）的全局持有者。
 //$$ * 由「缓存配置」界面写入，并供箱子追踪（ChestTracker）的有效期 Mixin 读取。
 //$$ */
//#endif
public final class ChestCacheHolder {

    public static double hours = 12.0;

    private ChestCacheHolder() {}
}
