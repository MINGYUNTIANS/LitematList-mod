package com.litematlist.compat;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

public final class ScreenCompat {
    private ScreenCompat() {}

    public static Screen current() {
//#if MC < 260200
        return Minecraft.getInstance().screen;
//#else
        //$$ return Minecraft.getInstance().gui.screen();
//#endif
    }

    public static void open(Screen screen) {
//#if MC < 260200
        Minecraft.getInstance().setScreen(screen);
//#else
        //$$ Minecraft.getInstance().gui.setScreen(screen);
//#endif
    }
}
