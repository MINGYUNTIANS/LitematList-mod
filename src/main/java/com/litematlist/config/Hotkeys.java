package com.litematlist.config;

import com.google.common.collect.ImmutableList;
//#if MC >= 12101
import com.litematlist.LitematListMod;
//#endif

import fi.dy.masa.malilib.config.options.ConfigHotkey;
import fi.dy.masa.malilib.hotkeys.KeybindSettings;

import java.util.List;

public class Hotkeys {
//#if MC >= 12101
    private static final String HOTKEYS_KEY = LitematListMod.MOD_ID + ".config.hotkeys";

//#endif
    public static final ConfigHotkey OPEN_MAIN_GUI =
            new ConfigHotkey(
//#if MC >= 12101
                            "openMainGui",
                            "L,C",
                            KeybindSettings.RELEASE_EXCLUSIVE,
                            "litematlist.config.hotkeys.comment.openMainGui",
                            "打开 LitematList 材料列表",
                            "litematlist.config.hotkeys.name.openMainGui")
                    .apply(HOTKEYS_KEY);
//#else
                    //$$ "openMainGui", "L,C", KeybindSettings.RELEASE_EXCLUSIVE, "打开 LitematList 材料列表");
//#endif

    public static final ConfigHotkey OPEN_CONFIG_GUI =
            new ConfigHotkey(
//#if MC >= 12101
                            "openConfigGui",
                            "L,V",
                            KeybindSettings.RELEASE_EXCLUSIVE,
                            "litematlist.config.hotkeys.comment.openConfigGui",
                            "打开 LitematList 配置",
                            "litematlist.config.hotkeys.name.openConfigGui")
                    .apply(HOTKEYS_KEY);
//#else
                    //$$ "openConfigGui", "L,V", KeybindSettings.RELEASE_EXCLUSIVE, "打开 LitematList 配置");
//#endif

    public static final ConfigHotkey REFRESH_MATERIAL_HUD =
            new ConfigHotkey(
//#if MC >= 12101
                            "refreshMaterialHud",
                            "",
                            KeybindSettings.RELEASE_EXCLUSIVE,
                            "litematlist.config.hotkeys.comment.refreshMaterialHud",
                            "HUD-手动刷新列表",
                            "litematlist.config.hotkeys.name.refreshMaterialHud")
                    .apply(HOTKEYS_KEY);
//#else
                    //$$ "refreshMaterialHud", "", KeybindSettings.RELEASE_EXCLUSIVE, "HUD-手动刷新列表");
//#endif

    public static final ConfigHotkey HUD_NEXT_PAGE =
//#if MC >= 12101
            new ConfigHotkey(
                            "hudNextPage",
                            "",
                            KeybindSettings.RELEASE_EXCLUSIVE,
                            "litematlist.config.hotkeys.comment.hudNextPage",
                            "HUD-下一页",
                            "litematlist.config.hotkeys.name.hudNextPage")
                    .apply(HOTKEYS_KEY);
//#else
            //$$ new ConfigHotkey("hudNextPage", "", KeybindSettings.RELEASE_EXCLUSIVE, "HUD-下一页");
//#endif

    public static final ConfigHotkey HUD_PREV_PAGE =
//#if MC >= 12101
            new ConfigHotkey(
                            "hudPrevPage",
                            "",
                            KeybindSettings.RELEASE_EXCLUSIVE,
                            "litematlist.config.hotkeys.comment.hudPrevPage",
                            "HUD-上一页",
                            "litematlist.config.hotkeys.name.hudPrevPage")
                    .apply(HOTKEYS_KEY);
//#else
            //$$ new ConfigHotkey("hudPrevPage", "", KeybindSettings.RELEASE_EXCLUSIVE, "HUD-上一页");
//#endif

    public static final ConfigHotkey QUICK_OPEN_HUD_CONFIG =
            new ConfigHotkey(
//#if MC >= 12101
                            "quickOpenHudConfig",
                            "",
                            KeybindSettings.RELEASE_EXCLUSIVE,
                            "litematlist.config.hotkeys.comment.quickOpenHudConfig",
                            "快捷打开HUD界面设置",
                            "litematlist.config.hotkeys.name.quickOpenHudConfig")
                    .apply(HOTKEYS_KEY);
//#else
                    //$$ "quickOpenHudConfig", "", KeybindSettings.RELEASE_EXCLUSIVE, "快捷打开HUD界面设置");
//#endif

    public static final ConfigHotkey TOGGLE_HUD =
//#if MC >= 12101
            new ConfigHotkey(
                            "toggleHud",
                            "",
                            KeybindSettings.RELEASE_EXCLUSIVE,
                            "litematlist.config.hotkeys.comment.toggleHud",
                            "上传的材料列表HUD开关",
                            "litematlist.config.hotkeys.name.toggleHud")
                    .apply(HOTKEYS_KEY);
//#else
            //$$ new ConfigHotkey("toggleHud", "", KeybindSettings.RELEASE_EXCLUSIVE, "上传的材料列表HUD开关");
//#endif

    public static final ConfigHotkey PREVIEW_CORNER_1 =
            new ConfigHotkey(
//#if MC >= 12101
                            "previewCorner1",
                            "",
                            KeybindSettings.RELEASE_EXCLUSIVE,
//#else
                    //$$ "previewCorner1", "", KeybindSettings.RELEASE_EXCLUSIVE, "[3D预览]角点1坐标同步");
//#endif
//#if MC >= 12101 && MC < 260102
                            "litematlist.config.hotkeys.comment.previewCornerSync",
//#elseif MC >= 260102
                            //$$ "litematlist.config.hotkeys.comment.previewCorner1",
//#endif
//#if MC >= 12101
                            "按下后将选中的方块加入角点坐标",
                            "litematlist.config.hotkeys.name.previewCorner1")
                    .apply(HOTKEYS_KEY);
//#endif

    public static final ConfigHotkey PREVIEW_CORNER_2 =
            new ConfigHotkey(
//#if MC >= 12101
                            "previewCorner2",
                            "",
                            KeybindSettings.RELEASE_EXCLUSIVE,
//#else
                    //$$ "previewCorner2", "", KeybindSettings.RELEASE_EXCLUSIVE, "[3D预览]角点2坐标同步");
//#endif
//#if MC >= 12101 && MC < 260102
                            "litematlist.config.hotkeys.comment.previewCornerSync",
//#elseif MC >= 260102
                            //$$ "litematlist.config.hotkeys.comment.previewCorner2",
//#endif
//#if MC >= 12101
                            "按下后将选中的方块加入角点坐标",
                            "litematlist.config.hotkeys.name.previewCorner2")
                    .apply(HOTKEYS_KEY);
//#endif

    public static final ConfigHotkey PREVIEW_PICK_PRIMARY =
            new ConfigHotkey(
//#if MC >= 12101
                            "previewPickPrimary",
                            "",
                            KeybindSettings.RELEASE_EXCLUSIVE,
                            "litematlist.config.hotkeys.comment.previewPickPrimary",
                            "长按后按鼠标中键：填充模式下设置填充方块，替换模式下设置要放置的主方块",
                            "litematlist.config.hotkeys.name.previewPickPrimary")
                    .apply(HOTKEYS_KEY);
//#else
                    //$$ "previewPickPrimary",
                    //$$ "",
                    //$$ KeybindSettings.RELEASE_EXCLUSIVE,
                    //$$ "长按后按鼠标中键：填充模式下设置填充方块，替换模式下设置要放置的主方块");
//#endif

    public static final ConfigHotkey PREVIEW_PICK_SECONDARY =
            new ConfigHotkey(
//#if MC >= 12101
                            "previewPickSecondary",
                            "",
                            KeybindSettings.RELEASE_EXCLUSIVE,
                            "litematlist.config.hotkeys.comment.previewPickSecondary",
                            "长按后按鼠标中键：填充模式下设置填充方块，替换模式下设置被替换的次方块",
                            "litematlist.config.hotkeys.name.previewPickSecondary")
                    .apply(HOTKEYS_KEY);
//#else
                    //$$ "previewPickSecondary",
                    //$$ "",
                    //$$ KeybindSettings.RELEASE_EXCLUSIVE,
                    //$$ "长按后按鼠标中键：填充模式下设置填充方块，替换模式下设置被替换的次方块");
//#endif

    public static final List<ConfigHotkey> HOTKEY_LIST =
            ImmutableList.of(
                    OPEN_MAIN_GUI,
                    OPEN_CONFIG_GUI,
                    REFRESH_MATERIAL_HUD,
                    HUD_NEXT_PAGE,
                    HUD_PREV_PAGE,
                    QUICK_OPEN_HUD_CONFIG,
                    TOGGLE_HUD,
                    PREVIEW_CORNER_1,
                    PREVIEW_CORNER_2,
                    PREVIEW_PICK_PRIMARY,
                    PREVIEW_PICK_SECONDARY);
}
