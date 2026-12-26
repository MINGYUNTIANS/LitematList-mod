package com.litematlist.gui.config;

import com.litematlist.LitematListMod;
import com.litematlist.config.ConfigGuiTab;
import com.litematlist.config.Configs;
import com.litematlist.config.Hotkeys;
import com.litematlist.gui.MaterialListScreen;
import com.litematlist.integration.SyncmaticaBridge;
import com.litematlist.util.I18n;
import com.litematlist.util.PinyinSearch;
//#if MC < 12001
//$$ import com.mojang.blaze3d.vertex.PoseStack;
//#endif

import fi.dy.masa.malilib.config.IConfigBase;
import fi.dy.masa.malilib.gui.GuiBase;
import fi.dy.masa.malilib.gui.GuiConfigsBase;
import fi.dy.masa.malilib.gui.button.ButtonBase;
import fi.dy.masa.malilib.gui.button.ButtonGeneric;
import fi.dy.masa.malilib.gui.button.IButtonActionListener;
import fi.dy.masa.malilib.gui.interfaces.IKeybindConfigGui;
import fi.dy.masa.malilib.gui.widgets.WidgetConfigOption;
import fi.dy.masa.malilib.gui.widgets.WidgetListConfigOptions;
import fi.dy.masa.malilib.gui.widgets.WidgetListConfigOptionsBase;
//#if MC == 11701
//$$ import fi.dy.masa.malilib.util.StringUtils;
//#elseif MC >= 260102
//$$ import fi.dy.masa.malilib.render.GuiContext;
//#endif

import net.minecraft.client.Minecraft;
//#if MC >= 12001 && MC < 260102
import net.minecraft.client.gui.GuiGraphics;
//#elseif MC == 11701
//$$ import net.minecraft.network.chat.TextComponent;
//$$ import net.minecraft.network.chat.TranslatableComponent;
//#elseif MC >= 260102
//$$ import net.minecraft.client.gui.GuiGraphicsExtractor;
//#endif
//#if MC >= 11904
import net.minecraft.network.chat.Component;
//#endif

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class GuiConfigs extends GuiConfigsBase {
    private static ConfigGuiTab currentTab = ConfigGuiTab.GENERIC;

    public GuiConfigs() {
        super(10, 50, LitematListMod.MOD_ID, null, "litematlist.gui.title.configs");
    }

    @Override
    public void initGui() {
        super.initGui();
        this.clearOptions();

//#if MC >= 12101
        // 修复首次打开配置菜单时 modSwitchWidget 未显示的问题
        if (this.modSwitchWidget == null) {
            this.buildConfigSwitcher();
        }

//#endif
        int x = 10;
        int y = 26;

        for (ConfigGuiTab tab : ConfigGuiTab.values()) {
            x += this.createTabButton(x, y, tab);
        }

        int backBtnY = this.height - 38;
        ButtonGeneric backBtn =
                new ButtonGeneric(
                        this.width - 130,
                        backBtnY,
                        120,
                        20,
                        I18n.tr("litematlist.button.back_to_main"));
        backBtn.setRenderDefaultBackground(true);
        this.addButton(
                backBtn,
                (IButtonActionListener)
//#if MC < 260102
                        (b, mb) -> Minecraft.getInstance().setScreen(new MaterialListScreen()));
    }

    @Override
//#endif
//#if MC >= 12001 && MC < 260102
    public void render(GuiGraphics drawContext, int mouseX, int mouseY, float partialTicks) {
//#elseif MC < 12001
    //$$ public void render(PoseStack matrices, int mouseX, int mouseY, float partialTicks) {
        //$$ this.renderBackground(matrices);
        //$$ super.render(matrices, mouseX, mouseY, partialTicks);
//#endif
//#if MC >= 12101 && MC < 260102
        this.renderBackground(drawContext, mouseX, mouseY, partialTicks);
//#elseif MC == 12001
        //$$ this.renderBackground(drawContext);
//#endif
//#if MC >= 12001 && MC < 260102
        super.render(drawContext, mouseX, mouseY, partialTicks);
//#elseif MC >= 260102
                        //$$ (b, mb) ->
                                //$$ Minecraft.getInstance().setScreenAndShow(new MaterialListScreen()));
    //$$ }
//$$
    //$$ @Override
//#endif
//#if MC >= 260102 && MC < 260400
    //$$ public void extractRenderState(
            //$$ GuiGraphicsExtractor gfx, int mouseX, int mouseY, float partialTicks) {
//#elseif MC == 260400
    //$$ public void extractRenderState(GuiGraphicsExtractor gfx) {
        //$$ int mouseX = gfx.mouseX();
        //$$ int mouseY = gfx.mouseY();
        //$$ float partialTicks = gfx.partialTicks();
//#endif
//#if MC >= 260102
        //$$ GuiContext ctx = GuiContext.fromGuiGraphics(gfx);
//#endif
//#if MC >= 260102 && MC < 260400
        //$$ this.extractBackground(gfx, mouseX, mouseY, partialTicks);
        //$$ super.extractRenderState(gfx, mouseX, mouseY, partialTicks);
//#elseif MC == 260400
        //$$ this.extractBackground(gfx);
        //$$ super.extractRenderState(gfx);
//#endif

        // 作者署名 —— 放在标题 "LitematList 配置" 后面
//#if MC >= 11904
        String title = Component.translatable("litematlist.gui.title.configs").getString();
//#else
        //$$ String title = new TranslatableComponent("litematlist.gui.title.configs").getString();
//#endif
        int titleWidth = this.font.width(title);
        int titleX = 10; // GuiConfigsBase 标题从 x=10 开始
        int titleY = 10;
        String sigText = "by  bilibili  命运天S";
        int sigX = titleX + titleWidth + 8;
        int sigW = this.font.width(sigText);
//#if MC >= 12001 && MC < 260102
        drawContext.drawString(this.font, sigText, sigX, titleY, 0xFF55FFFF, false);
//#elseif MC < 12001
        //$$ this.font.draw(matrices, sigText, sigX, titleY, 0xFF55FFFF);
//#else
        //$$ ctx.drawString(this.font, sigText, sigX, titleY, 0xFF55FFFF);
//#endif

        if (mouseX >= sigX && mouseX <= sigX + sigW && mouseY >= titleY && mouseY <= titleY + 10) {
//#if MC < 12001
            //$$ this.renderTooltip(
                    //$$ matrices,
//#endif
//#if MC >= 12108 && MC < 260102
            drawContext.setTooltipForNextFrame(
//#elseif MC == 11701
                    //$$ new TextComponent(I18n.tr("litematlist.tooltip.author_signature")),
//#elseif MC >= 12001 && MC < 12108
            //$$ drawContext.renderTooltip(
//#endif
//#if MC >= 12001 && MC < 260102
                    this.font,
//#endif
//#if MC >= 11904 && MC < 260102
                    Component.literal(I18n.tr("litematlist.tooltip.author_signature")),
//#endif
//#if MC < 260102
                    mouseX,
                    mouseY);
        }

        // 当 TweakerMore 未安装时，在配置列表上方显示红色警告并支持悬停提示
//#else
            //$$ ctx.getGuiGraphics()
                    //$$ .setTooltipForNextFrame(
                            //$$ this.font,
                            //$$ Component.literal(I18n.tr("litematlist.tooltip.author_signature")),
                            //$$ mouseX,
                            //$$ mouseY);
        //$$ }
//$$
//#endif
        if (!LitematListMod.isTweakermoreInstalled()) {
//#if MC >= 12001 && MC < 260102
            drawTweakermoreWarning(drawContext, mouseX, mouseY);
        }
    }

    private void drawTweakermoreWarning(GuiGraphics drawContext, int mouseX, int mouseY) {
//#elseif MC < 12001
            //$$ drawTweakermoreWarning(matrices, mouseX, mouseY);
        //$$ }
    //$$ }
//$$
    //$$ private void drawTweakermoreWarning(PoseStack matrices, int mouseX, int mouseY) {
//#endif
//#if MC < 260102

//#else
            //$$ drawTweakermoreWarning(ctx, mouseX, mouseY);
        //$$ }
    //$$ }
//$$
    //$$ private void drawTweakermoreWarning(GuiContext ctx, int mouseX, int mouseY) {
//#endif
        int listX = 10;
        String warning = I18n.tr("litematlist.tooltip.no_tweakermore");
//#if MC >= 12001 && MC < 260102
        drawContext.drawString(this.font, warning, listX, 50, 0xFFFF5555, false);
//#elseif MC < 12001
        //$$ this.font.draw(matrices, warning, listX, 50, 0xFFFF5555);
//#else
        //$$ ctx.drawString(this.font, warning, listX, 50, 0xFFFF5555);
//#endif

        if (mouseX >= listX
                && mouseX <= listX + this.font.width(warning)
                && mouseY >= 50
                && mouseY <= 50 + 10) {
//#if MC < 12001
            //$$ this.renderTooltip(
                    //$$ matrices,
//#endif
//#if MC >= 12108 && MC < 260102
            drawContext.setTooltipForNextFrame(
//#elseif MC == 11701
                    //$$ new TextComponent(I18n.tr("litematlist.tooltip.no_tweakermore")),
//#elseif MC >= 12001 && MC < 12108
            //$$ drawContext.renderTooltip(
//#endif
//#if MC >= 12001 && MC < 260102
                    this.font,
//#endif
//#if MC >= 11904 && MC < 260102
                    Component.literal(I18n.tr("litematlist.tooltip.no_tweakermore")),
//#endif
//#if MC < 260102
                    mouseX,
                    mouseY);
//#else
            //$$ ctx.getGuiGraphics()
                    //$$ .setTooltipForNextFrame(
                            //$$ this.font,
                            //$$ Component.literal(I18n.tr("litematlist.tooltip.no_tweakermore")),
                            //$$ mouseX,
                            //$$ mouseY);
//#endif
        }
    }

    private int createTabButton(int x, int y, ConfigGuiTab tab) {
        ButtonGeneric button = new ButtonGeneric(x, y, -1, 20, tab.getDisplayName());
        button.setEnabled(currentTab != tab);
        this.addButton(button, new TabButtonListener(tab, this));

        return button.getWidth() + 2;
    }

    @Override
    protected int getConfigWidth() {
        if (currentTab == ConfigGuiTab.COLORS) {
            return 100;
        }
        return currentTab == ConfigGuiTab.HOTKEYS || currentTab == ConfigGuiTab.TOGGLES ? 200 : 140;
//#if MC < 260102
    }

//#endif
//#if MC < 12111
    /**
     * 使用自定义列表部件：让「是否计算建筑材料」开关的名称文字渲染为橙色（#F17E18），
     * 其余配置行保持默认样式。
     */
//#elseif MC == 12111
    //$$ /**
     //$$ * 使用自定义列表部件：在 maLib 默认过滤候选上追加显示名/注释的小写文本与拼音全拼/首拼，
     //$$ * 使配置搜索支持中文、拼音全拼、首拼与模糊匹配。
     //$$ */
//#endif
//#if MC < 260102
    @Override
    protected WidgetListConfigOptions createListWidget(int listX, int listY) {
//#endif
//#if MC < 12111
        return new ToggleColoredListWidget(
//#elseif MC == 12111
        //$$ return new PinyinSearchListWidget(
//#endif
//#if MC < 260102
                listX,
                listY,
                this.getBrowserWidth(),
                this.getBrowserHeight(),
                this.getConfigWidth(),
                0f,
                this.useKeybindSearch(),
                this);
//#endif
    }

    @Override
    protected boolean useKeybindSearch() {
        return currentTab == ConfigGuiTab.HOTKEYS || currentTab == ConfigGuiTab.TOGGLES;
    }

    @Override
    public List<ConfigOptionWrapper> getConfigs() {
        List<? extends IConfigBase> configs =
                switch (currentTab) {
                    case GENERIC -> Configs.Generic.OPTIONS;
                    case TOGGLES -> Configs.FeatureToggles.TOGGLE_LIST;
                    case STATS -> Configs.Statistics.OPTIONS;
                    case COLORS -> Configs.Colors.OPTIONS;
                    case HOTKEYS -> Hotkeys.HOTKEY_LIST;
                };
        return ConfigOptionWrapper.createFor(configs);
    }

//#if MC >= 260102
    //$$ /**
     //$$ * 使用自定义列表部件：让「是否计算建筑材料」开关的名称文字渲染为橙色（#F17E18），
     //$$ * 其余配置行保持默认样式。
     //$$ */
    //$$ @Override
    //$$ protected WidgetListConfigOptions createListWidget(int listX, int listY) {
        //$$ return new ToggleColoredListWidget(
                //$$ listX,
                //$$ listY,
                //$$ this.getBrowserWidth(),
                //$$ this.getBrowserHeight(),
                //$$ this.getConfigWidth(),
                //$$ 0f,
                //$$ this.useKeybindSearch(),
                //$$ this);
    //$$ }
//$$
//#endif
    private record TabButtonListener(ConfigGuiTab tab, GuiConfigs gui)
            implements IButtonActionListener {
        @Override
        public void actionPerformedWithButton(ButtonBase button, int mouseButton) {
            currentTab = this.tab;
            GuiConfigs newGui = new GuiConfigs();
            newGui.setParent(this.gui.getParent());
            GuiBase.openGui(newGui);
        }
    }

//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 260102 || MC == 260200 || MC == 260300 || MC == 260400
    /**
     * 配置列表部件：为特定配置行的名称标签使用自定义颜色
     * （「是否计算建筑材料」橙色；统计页的雪傀儡/铁傀儡/凋零/铜傀儡浅蓝色），
     * 其余行保持默认样式。
     */
    private static class ToggleColoredListWidget extends WidgetListConfigOptions {
//#else
    //$$ /**
     //$$ * 配置列表部件：在 maLib 默认过滤候选（内部名/显示名）基础上，
     //$$ * 追加显示名与注释的小写文本及拼音全拼/首拼，支持拼音全拼、首拼与模糊搜索。
     //$$ */
    //$$ private static class PinyinSearchListWidget extends WidgetListConfigOptions {
//#endif
        /** maLib 配置行标签的默认颜色（白色），返回该值表示不做特殊着色 */
        private static final int DEFAULT_LABEL_COLOR = 0xFFFFFFFF;

//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 260102 || MC == 260200 || MC == 260300 || MC == 260400
        public ToggleColoredListWidget(
//#else
        //$$ public PinyinSearchListWidget(
//#endif
                int x,
                int y,
                int width,
                int height,
                int configWidth,
                float zLevel,
                boolean useKeybindSearch,
                GuiConfigsBase parent) {
            super(x, y, width, height, configWidth, zLevel, useKeybindSearch, parent);
        }

        @Override
        protected WidgetConfigOption createListEntryWidget(
                int x, int y, int listIndex, boolean isOdd, ConfigOptionWrapper wrapper) {
//#if MC >= 11904
            if (labelColorFor(wrapper.getConfig()) != DEFAULT_LABEL_COLOR) {
                return new ColoredNameConfigOption(
                        x,
                        y,
                        this.browserEntryWidth,
                        this.browserEntryHeight,
                        this.maxLabelWidth,
                        this.configWidth,
                        wrapper,
                        listIndex,
                        this.parent,
                        this);
            }
            return super.createListEntryWidget(x, y, listIndex, isOdd, wrapper);
//#else
            //$$ // 1.17.1 的旧版 maLib 不会翻译配置名，统一走 Translated 行部件
            //$$ return new ColoredNameConfigOption(
                    //$$ x,
                    //$$ y,
                    //$$ this.browserEntryWidth,
                    //$$ this.browserEntryHeight,
                    //$$ this.maxLabelWidth,
                    //$$ this.configWidth,
                    //$$ wrapper,
                    //$$ listIndex,
                    //$$ this.parent,
                    //$$ this);
//#endif
        }

        /** 需要着色的配置项标签颜色；返回 DEFAULT_LABEL_COLOR 表示保持 maLib 默认样式 */
        private static int labelColorFor(IConfigBase config) {
            // 「禁用Syncmatica_Revolution认领材料HUD」：未安装 syncmatica_r 时标红 #AA0000（此时开关无效）
            if (config == Configs.Generic.DISABLE_SYNCMATICA_MATERIAL_HUD
                    && !SyncmaticaBridge.isModLoaded()) {
                return 0xFFAA0000;
            }
            // 「是否计算建筑材料」：橙色 #F17E18
            if (config == Configs.FeatureToggles.CALC_BUILDING_MATERIALS) {
                return 0xFFF17E18;
            }
            // 统计页「雪傀儡 / 铁傀儡 / 凋零 / 铜傀儡」：浅蓝色 #5CA8E9
            if (config == Configs.Statistics.SNOW_GOLEM
                    || config == Configs.Statistics.IRON_GOLEM
                    || config == Configs.Statistics.WITHER
                    || config == Configs.Statistics.COPPER_GOLEM) {
                return 0xFF5CA8E9;
            }
            return DEFAULT_LABEL_COLOR;
        }

        @Override
        protected List<String> getEntryStringsForFilter(ConfigOptionWrapper wrapper) {
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 260102 || MC == 260200 || MC == 260300 || MC == 260400
            // 在 maLib 默认候选（内部名/显示名）基础上，
            // 追加显示名与注释的小写文本及拼音全拼/首拼，支持拼音全拼、首拼与模糊搜索
//#endif
            List<String> strings = new ArrayList<>(super.getEntryStringsForFilter(wrapper));
            IConfigBase config = wrapper.getConfig();
            if (config != null) {
                addPinyinFilterStrings(strings, config.getConfigGuiDisplayName());
                addPinyinFilterStrings(strings, config.getComment());
            }
            return strings;
        }

        /** 把文本的小写形式及其拼音全拼/首拼加入过滤候选列表 */
        private static void addPinyinFilterStrings(List<String> strings, String text) {
            if (text == null || text.isEmpty()) {
                return;
            }
            String lower = text.toLowerCase(Locale.ROOT);
            if (!strings.contains(lower)) {
                strings.add(lower);
            }
            for (String s : PinyinSearch.fullAndInitials(lower)) {
                if (!s.isEmpty() && !strings.contains(s)) {
                    strings.add(s);
                }
            }
        }
    }

    /**
     * 配置行部件：把名称标签渲染为对应配置指定的颜色。
     *
     * 注意（踩坑）：maLib 的 {@code WidgetConfigOption} 构造器会在「子类字段赋值之前」
     * 就调用 {@code addLabel()} 添加标签，因此颜色不能存子类实例字段——那时它还是默认值 0，
     * 会把文字画成全透明，表现为「彩色文字未渲染」。这里改为在此时已赋值的
     * 父类字段 {@code wrapper} 上实时推导颜色。
     */
    private static class ColoredNameConfigOption extends WidgetConfigOption {
        public ColoredNameConfigOption(
                int x,
                int y,
                int width,
                int height,
                int labelWidth,
                int configWidth,
                ConfigOptionWrapper wrapper,
                int listIndex,
                IKeybindConfigGui host,
                WidgetListConfigOptionsBase<?, ?> parent) {
            super(x, y, width, height, labelWidth, configWidth, wrapper, listIndex, host, parent);
        }

        @Override
        protected void addLabel(
                int x, int y, int width, int height, int textColor, String... lines) {
//#if MC == 11701
            //$$ if (lines.length > 0) {
                //$$ String key =
                        //$$ "config.name."
                                //$$ + this.wrapper.getConfig().getName().toLowerCase(Locale.ROOT);
                //$$ String translated = StringUtils.translate(key);
                //$$ if (!translated.equals(key)) {
                    //$$ lines[0] = translated;
                //$$ }
            //$$ }
//#endif
            super.addLabel(
                    x,
                    y,
                    width,
                    height,
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 260102 || MC == 260200 || MC == 260300 || MC == 260400
                    ToggleColoredListWidget.labelColorFor(this.wrapper.getConfig()),
//#else
                    //$$ PinyinSearchListWidget.labelColorFor(this.wrapper.getConfig()),
//#endif
                    lines);
        }
    }
}
