package com.litematlist;

import com.litematlist.client.MaterialRefresh;
import com.litematlist.compat.ScreenCompat;
import com.litematlist.config.Configs;
import com.litematlist.config.Hotkeys;
import com.litematlist.gui.MaterialDataStore;
import com.litematlist.gui.MaterialDetailScreen;
import com.litematlist.gui.MaterialListScreen;
import com.litematlist.gui.ProjectScreen;
import com.litematlist.gui.config.GuiConfigs;
import com.litematlist.hud.HudConfigScreen;
import com.litematlist.hud.MaterialListHudRenderer;
import com.litematlist.integration.MaterialListInjector;
import com.litematlist.preview.PreviewManager;
import com.litematlist.stocking.ChestCacheSettings;
import com.litematlist.stocking.StockingManager;
import com.mojang.blaze3d.platform.InputConstants;

import fi.dy.masa.malilib.config.ConfigManager;
import fi.dy.masa.malilib.config.IConfigBase;
import fi.dy.masa.malilib.config.options.ConfigHotkey;
import fi.dy.masa.malilib.event.InitializationHandler;
import fi.dy.masa.malilib.event.InputEventHandler;
import fi.dy.masa.malilib.hotkeys.IHotkey;
import fi.dy.masa.malilib.hotkeys.IKeybind;
import fi.dy.masa.malilib.hotkeys.IKeybindManager;
import fi.dy.masa.malilib.hotkeys.IKeybindProvider;
import fi.dy.masa.malilib.hotkeys.KeyAction;
import fi.dy.masa.malilib.hotkeys.KeybindSettings;
import fi.dy.masa.malilib.interfaces.IInitializationHandler;
//#if MC >= 12101
import fi.dy.masa.malilib.registry.Registry;
import fi.dy.masa.malilib.util.data.ModInfo;
//#endif

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class LitematListMod
        implements ClientModInitializer, IInitializationHandler, IKeybindProvider {

    public static final String MOD_ID = "litematlist";
    public static final String MOD_NAME = "LitematList";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    // 每个材料列表的「快捷打开」快捷键缓存（键：文件路径字符串）
    private static final Map<String, IKeybind> entryHotkeyCache = new HashMap<>();
    private static final Map<String, String> entryHotkeyCacheSrc = new HashMap<>();

//#if MC < 260102
    // 启动时检测 TweakerMore 是否安装
//#endif
    private static boolean tweakermoreInstalled = false;
//#if MC < 260102
    // HUD 自动刷新：跟踪上一个屏幕以检测关闭背包/容器
//#else
//$$
//#endif
    private static Screen previousScreen = null;
//#if MC < 260102
    // HUD 开关快捷键：防止长按时持续切换
//#endif
    private static boolean toggleHudProcessed = false;
//#if MC < 260102
    // HUD 翻页快捷键：防止长按时持续翻页
//#endif
    private static boolean hudNextPageProcessed = false;
    private static boolean hudPrevPageProcessed = false;
//#if MC >= 260102 && MC < 260300
//$$
//#endif
    private MaterialRefresh refresh = new MaterialRefresh();

    @Override
    public void onInitializeClient() {

        // 创建 litematlist 文件夹（用于存放导入的 txt 材料列表）
        try {
            Path litematlistDir =
                    Minecraft.getInstance().gameDirectory.toPath().resolve("litematlist");
            if (!Files.exists(litematlistDir)) {
                Files.createDirectories(litematlistDir);
            }
        } catch (Exception e) {
            LOGGER.error("创建 litematlist 文件夹失败", e);
        }

//#if MC < 260300
        // 内置全屏预览：注册缓存清理与每 tick 回调
//#else
        //$$ // 内置全屏预览：注册加载缓存的每 tick 清理与预览组件的 tick 回调
//#endif
        PreviewManager.init();

        // 检测 TweakerMore 是否安装
        tweakermoreInstalled = FabricLoader.getInstance().isModLoaded("tweakermore");

        // 持久化数据将在玩家加入世界时加载（按世界隔离）
        MaterialDataStore.initPersistence();

        ChestCacheSettings.load();

        InitializationHandler.getInstance().registerInitializationHandler(this);
//#if MC < 260102

        // 与 Litematica Container Filler 共用 L+C：其配置界面初始化时若组合键仍按住，
        // 说明是同一个按键组合触发的 → 抢占为本模组主界面
        ScreenEvents.AFTER_INIT.register(
                (client, screen, scaledWidth, scaledHeight) -> {
                    if (isConflictScreen(screen) && isMainGuiComboHeld(client)) {
                        mainGuiReclaimTicks = Math.max(mainGuiReclaimTicks, 5);
                    }
                });
//#endif

        ClientTickEvents.END_CLIENT_TICK.register(
                client -> {
                    // 快捷键冲突保护：其他模组若抢先打开了它的界面，在随后几 tick 内抢回本模组主界面
                    if (mainGuiReclaimTicks > 0) {
                        mainGuiReclaimTicks--;
                        if (!(ScreenCompat.current() instanceof MaterialListScreen)) {
//#if MC < 260102
                            Minecraft.getInstance().setScreen(new MaterialListScreen());
//#else
                            //$$ Minecraft.getInstance().setScreenAndShow(new MaterialListScreen());
//#endif
                        }
                    }
                    // Container Filler 与本模组共用 L+C：其配置界面打开时若组合键仍按住，则抢回主界面
//#if MC < 260102
                    if (isConflictScreen(ScreenCompat.current())
                            && isMainGuiComboHeld(Minecraft.getInstance())) {
                        Minecraft.getInstance().setScreen(new MaterialListScreen());
//#else
                    //$$ if (isConflictScreen(ScreenCompat.current()) && isMainGuiComboHeld()) {
                        //$$ Minecraft.getInstance().setScreenAndShow(new MaterialListScreen());
//#endif
                        mainGuiReclaimTicks = 5;
                    }
                    if (Hotkeys.OPEN_MAIN_GUI.getKeybind().isPressed()
                            && !(ScreenCompat.current() instanceof MaterialListScreen)) {
//#if MC < 260102
                        Minecraft.getInstance().setScreen(new MaterialListScreen());
//#else
                        //$$ Minecraft.getInstance().setScreenAndShow(new MaterialListScreen());
//#endif
                    }
                    if (Hotkeys.OPEN_CONFIG_GUI.getKeybind().isPressed()
                            && !(ScreenCompat.current() instanceof GuiConfigs)) {
//#if MC < 260102
                        Minecraft.getInstance().setScreen(new GuiConfigs());
//#else
                        //$$ Minecraft.getInstance().setScreenAndShow(new GuiConfigs());
//#endif
                    }
                    if (client.level != null) handleEntryHotkeys(client);
//#if MC < 260102

                    // 「始终接管材料列表」：持续将上传区域的数据注入到 Litematica DataManager
//#else
                    //$$ StockingManager.handleHotkeys(client);
//$$
//#endif
                    if (Configs.Generic.ALWAYS_TAKE_OVER_MATERIAL_LIST.getBooleanValue()) {
                        MaterialListInjector.injectIfNeeded();
                    }

                    refresh.tick();

                    if (MaterialDataStore.persistedHudVisible) {
//#if MC < 260102
                        // 启动时重建 HUD（重启后 hudItems 为空，需从持久化上传列表重建）
//#endif
                        if (MaterialListHudRenderer.getHudItems().isEmpty()) {
                            MaterialListHudRenderer.refreshHud();
                        }
//#if MC < 260102

                        // 脏标记刷新：容器内容同步时设置，统一在此处理（避免每帧数十次调用）
//#endif
                        if (MaterialListHudRenderer.hudDirty) {
                            MaterialListHudRenderer.hudDirty = false;
                            MaterialListHudRenderer.updateMissingCounts();
                        }
//#if MC < 260102

//#endif
                        Screen current = ScreenCompat.current();
                        boolean wasGame = previousScreen == null;
                        boolean isGame = current == null;
                        boolean wasInventory = previousScreen instanceof AbstractContainerScreen;
                        boolean isInventory = current instanceof AbstractContainerScreen;
//#if MC < 260102

//#endif
                        if (wasGame && isInventory) {
                            MaterialListHudRenderer.updateMissingCounts();
                        }
//#if MC < 260102

//#endif
                        if (wasInventory && isGame) {
                            MaterialListHudRenderer.updateMissingCounts();
                        }
                        previousScreen = current;
//#if MC < 260102

//#endif
                        if (Configs.Generic.ALLOW_MANUAL_HUD_REFRESH.getBooleanValue()
                                && Hotkeys.REFRESH_MATERIAL_HUD.getKeybind().isPressed()) {
                            MaterialListHudRenderer.updateMissingCounts();
                        }
//#if MC < 260102

                        // HUD 翻页快捷键（防止长按持续翻页）
//#endif
                        if (Hotkeys.HUD_NEXT_PAGE.getKeybind().isPressed()) {
                            if (!hudNextPageProcessed) {
                                hudNextPageProcessed = true;
                                MaterialListHudRenderer.nextPage();
                            }
                        } else {
                            hudNextPageProcessed = false;
                        }
                        if (Hotkeys.HUD_PREV_PAGE.getKeybind().isPressed()) {
                            if (!hudPrevPageProcessed) {
                                hudPrevPageProcessed = true;
                                MaterialListHudRenderer.prevPage();
                            }
                        } else {
                            hudPrevPageProcessed = false;
                        }
                    }
//#if MC < 260102

                    // HUD 开关快捷键（防止长按持续切换）
//#endif
                    if (Hotkeys.TOGGLE_HUD.getKeybind().isPressed()) {
                        if (!toggleHudProcessed) {
                            toggleHudProcessed = true;
                            MaterialDataStore.persistedHudVisible =
                                    !MaterialDataStore.persistedHudVisible;
                            MaterialDataStore.savePersistence();
                            if (MaterialDataStore.persistedHudVisible) {
                                MaterialListHudRenderer.refreshHud();
                            }
                        }
                    } else {
                        toggleHudProcessed = false;
                    }
//#if MC < 260102

                    // 快捷打开 HUD 界面设置快捷键
//#endif
                    if (Hotkeys.QUICK_OPEN_HUD_CONFIG.getKeybind().isPressed()) {
//#if MC < 260102
                        Minecraft.getInstance().setScreen(new HudConfigScreen(null));
//#else
                        //$$ Minecraft.getInstance().setScreenAndShow(new HudConfigScreen(null));
//#endif
                    }
                });

        ClientPlayConnectionEvents.JOIN.register(
                (handler, sender, client) -> {
                    String worldId = MaterialDataStore.getWorldId();

                    MaterialDataStore.switchToWorld(worldId);
                });

        ClientPlayConnectionEvents.DISCONNECT.register(
                (handler, client) -> {
                    MaterialDataStore.switchToWorld(null);
                    refresh = new MaterialRefresh();
                    previousScreen = null;
                    mainGuiReclaimTicks = 0;
                });
//#if MC >= 260102
//$$
        //$$ ScreenEvents.AFTER_INIT.register(
                //$$ (client, screen, scaledWidth, scaledHeight) -> {
                    //$$ // 与 Litematica Container Filler 共用 L+C：其配置界面初始化时若组合键仍按住则抢占为本模组主界面
                    //$$ if (isConflictScreen(screen) && isMainGuiComboHeld()) {
                        //$$ mainGuiReclaimTicks = Math.max(mainGuiReclaimTicks, 5);
                    //$$ }
                //$$ });
//#endif
    }

    /** 清空各材料列表快捷键缓存（切换世界或修改快捷键时调用） */
    public static void clearEntryHotkeyCache() {
        entryHotkeyCache.clear();
        entryHotkeyCacheSrc.clear();
    }

    /** 每客户端 tick 检查各材料列表的「快捷打开」快捷键 */
    private void handleEntryHotkeys(Minecraft client) {
//#if MC < 260102

        StockingManager.handleHotkeys(client);
//#endif
        List<MaterialListScreen.LoadedEntry> entries = MaterialListScreen.getLoadedEntries();
        if (entries.isEmpty()) return;

        for (MaterialListScreen.LoadedEntry entry : entries) {
            if (entry.hotkey() == null || entry.hotkey().isEmpty()) continue;
            String key = entry.filePath() != null ? entry.filePath().toString() : entry.name();

            IKeybind kb = entryHotkeyCache.get(key);
            String cachedSrc = entryHotkeyCacheSrc.get(key);
            if (cachedSrc == null || !cachedSrc.equals(entry.hotkey())) {
                kb = buildEntryHotkey(entry.hotkey());
                entryHotkeyCache.put(key, kb);
                entryHotkeyCacheSrc.put(key, entry.hotkey());
            }
            if (kb == null) continue;

            kb.updateIsPressed();
            if (kb.isPressed()) {
                if (entry.isProject()) {

                    List<MaterialListScreen.LoadedEntry> children =
                            MaterialListScreen.getProjectEntries(entry.name());
                    Minecraft.getInstance()
//#if MC < 260102
                            .setScreen(
//#else
                            //$$ .setScreenAndShow(
//#endif
                                    new ProjectScreen(
                                            new MaterialListScreen(), entry.name(), children));
                } else {
                    Minecraft.getInstance()
//#if MC < 260102
                            .setScreen(
//#else
                            //$$ .setScreenAndShow(
//#endif
                                    new MaterialDetailScreen(
                                            new MaterialListScreen(),
                                            entry.name(),
                                            entry.filePath()));
                }
            }
            kb.tick();
        }
    }

    /** 是否为与本模组快捷键冲突的模组界面（Litematica Container Filler） */
    private static boolean isConflictScreen(Screen screen) {
        return screen != null && screen.getClass().getName().startsWith(CONFLICT_SCREEN_PREFIX);
    }

    /** 本模组主界面快捷键当前是否全部按住（直接读取物理按键状态，绕过 malilib 的界面上下文限制） */
//#if MC < 260102
    private static boolean isMainGuiComboHeld(Minecraft client) {
//#else
    //$$ private static boolean isMainGuiComboHeld() {
//#endif
        List<Integer> keys = Hotkeys.OPEN_MAIN_GUI.getKeybind().getKeys();
//#if MC < 260102
        if (keys.isEmpty() || client == null) return false;
//#else
        //$$ if (keys.isEmpty()) return false;
//#endif
        for (int key : keys) {
//#if MC < 260102
            if (key < 0) return false;
//#endif
//#if MC == 12110 || MC == 12111
            if (!InputConstants.isKeyDown(client.getWindow(), key)) return false;
//#elseif MC < 12110
            //$$ if (!InputConstants.isKeyDown(client.getWindow().getWindow(), key)) return false;
//#elseif MC >= 260102 && MC < 260300
            //$$ if (key < 0 || !InputConstants.isKeyDown(Minecraft.getInstance().getWindow(), key)) {
//#else
            //$$ if (key < 0 || !InputConstants.isKeyDown(key)) {
//#endif
//#if MC >= 260102
                //$$ return false;
            //$$ }
//#endif
        }
        return true;
    }

    private IKeybind buildEntryHotkey(String hotkey) {
        try {
//#if MC < 260102
            ConfigHotkey holder =
//#endif
//#if MC >= 12101 && MC < 260102
                    new ConfigHotkey("entry_hotkey", hotkey, KeybindSettings.RELEASE_EXCLUSIVE);
//#elseif MC < 12101
                    //$$ new ConfigHotkey("entry_hotkey", hotkey, KeybindSettings.RELEASE_EXCLUSIVE, "");
//#endif
//#if MC < 260102
            return holder.getKeybind();
//#else
            //$$ return new ConfigHotkey("entry_hotkey", hotkey, KeybindSettings.RELEASE_EXCLUSIVE)
                    //$$ .getKeybind();
//#endif
        } catch (Exception e) {
            return null;
        }
    }

    /** 与本模组主界面快捷键冲突的模组界面（Litematica Container Filler 配置界面） */
    private static final String CONFLICT_SCREEN_PREFIX = "com.mimicenzymes.litematicafiller";

    /** 快捷键冲突时，持续若干 tick 抢回主界面 */
    private static int mainGuiReclaimTicks = 0;

    @Override
    public void registerModHandlers() {
        ConfigManager.getInstance().registerConfigHandler(MOD_ID, new Configs());
//#if MC >= 12101
        Registry.CONFIG_SCREEN.registerConfigScreenFactory(
                new ModInfo(MOD_ID, MOD_NAME, () -> new GuiConfigs()));
//#endif
        InputEventHandler.getKeybindManager().registerKeybindProvider(this);
//#if MC < 260102
        // 默认快捷键与其他模组冲突时，保证本模组主界面优先
//#endif
        Hotkeys.OPEN_MAIN_GUI
                .getKeybind()
                .setCallback(
                        (action, key) -> {
                            if (action == KeyAction.PRESS) {
//#if MC < 260102
                                Minecraft.getInstance().setScreen(new MaterialListScreen());
//#else
                                //$$ Minecraft.getInstance().setScreenAndShow(new MaterialListScreen());
//#endif
                                mainGuiReclaimTicks = 5;
                            }
                            return true;
                        });
    }

    @Override
    public void addKeysToMap(IKeybindManager manager) {
        for (IHotkey hotkey : Hotkeys.HOTKEY_LIST) {
            manager.addKeybindToMap(hotkey.getKeybind());
        }
        // 「功能开关」页开关自带的快捷键也要注册，否则按键不会触发切换回调
        for (IConfigBase config : Configs.FeatureToggles.TOGGLE_LIST) {
            if (config instanceof IHotkey hotkey) {
                manager.addKeybindToMap(hotkey.getKeybind());
            }
        }
    }

    @Override
    public void addHotkeys(IKeybindManager manager) {
        manager.addHotkeysForCategory(
                MOD_NAME, "litematlist.hotkeys.category.main", Hotkeys.HOTKEY_LIST);
    }

//#if MC < 260102
    /** 检查 TweakerMore 是否已安装 */
//#endif
    public static boolean isTweakermoreInstalled() {
        return tweakermoreInstalled;
    }
}
