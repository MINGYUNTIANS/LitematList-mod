//#if MC == 260102
package com.litematlist.gui;

import com.litematlist.I18n;
import com.litematlist.stocking.ChestCacheHolder;
import com.litematlist.stocking.ChestCacheSettings;
import fi.dy.masa.malilib.gui.GuiBase;
import fi.dy.masa.malilib.gui.button.ButtonGeneric;
import fi.dy.masa.malilib.gui.button.IButtonActionListener;
import fi.dy.masa.malilib.render.GuiContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

/**
 * 缓存配置界面：设置「箱子追踪」的容器缓存有效时间（小时）。
 */
public class ChestCacheConfigScreen extends GuiBase {

    private final GuiBase parent;
    private EditBox hoursField;
    private int fieldX, fieldY, fieldW, fieldH;
    private String status = "";
    private boolean statusError = false;
    private long statusTime = 0L;

    public ChestCacheConfigScreen(GuiBase parent) {
        super();
        this.parent = parent;
        this.title = I18n.tr("litematlist.title.cache_config");
    }

    @Override
    public void initGui() {
        super.initGui();

        this.fieldW = 200;
        this.fieldH = 20;
        this.fieldX = this.width / 2 - this.fieldW / 2;
        this.fieldY = this.height / 2 - 10;

        this.hoursField = new EditBox(this.font, fieldX, fieldY, fieldW, fieldH, Component.empty());
        this.hoursField.setMaxLength(7);
        this.hoursField.setValue(formatHours(ChestCacheHolder.hours));
        this.hoursField.moveCursorToEnd(false);
        this.addRenderableWidget(this.hoursField);

        int buttonY = this.height - 38;
        ButtonGeneric saveBtn = new ButtonGeneric(this.width / 2 - 85, buttonY, 80, 20,
                I18n.tr("litematlist.button.save"));
        saveBtn.setRenderDefaultBackground(true);
        this.addButton(saveBtn, (IButtonActionListener) (b, mb) -> applySetting());

        ButtonGeneric backBtn = new ButtonGeneric(this.width / 2 + 5, buttonY, 80, 20,
                I18n.tr("litematlist.button.back"));
        backBtn.setRenderDefaultBackground(true);
        this.addButton(backBtn, (IButtonActionListener) (b, mb) ->
                Minecraft.getInstance().setScreenAndShow(parent));
    }

    private static String formatHours(double hours) {
        if (hours == Math.floor(hours)) return String.valueOf((long) hours);
        return String.valueOf(hours);
    }

    private void applySetting() {
        String raw = this.hoursField.getValue().trim();
        double value;
        try {
            value = Double.parseDouble(raw);
        } catch (NumberFormatException e) {
            this.status = I18n.tr("litematlist.message.cache_hours_invalid");
            this.statusError = true;
            this.statusTime = System.currentTimeMillis();
            return;
        }
        double clamped = ChestCacheSettings.clamp(value);
        ChestCacheSettings.save(clamped);
        this.hoursField.setValue(formatHours(clamped));
        this.status = I18n.tr("litematlist.message.cache_lifetime_saved", formatHours(clamped));
        this.statusError = false;
        this.statusTime = System.currentTimeMillis();
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == 256) { // ESC：返回上一级菜单
            Minecraft.getInstance().setScreenAndShow(parent);
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor gfx, int mouseX, int mouseY, float partialTicks) {
        GuiContext ctx = GuiContext.fromGuiGraphics(gfx);
        this.extractBackground(gfx, mouseX, mouseY, partialTicks);

        super.extractRenderState(gfx, mouseX, mouseY, partialTicks);

        // 标题画在 super 之后，避免被背景层压暗（保证纯白）
        String label = I18n.tr("litematlist.label.cache_lifetime_hours");
        ctx.drawCenteredString(this.font, label, this.width / 2, this.fieldY - 16, 0xFFFFFFFF);

        // 输入框悬停提示：取值范围
        if (mouseX >= this.fieldX && mouseX <= this.fieldX + this.fieldW
                && mouseY >= this.fieldY && mouseY <= this.fieldY + this.fieldH) {
            ctx.renderTooltip(this.font,
                    Component.literal(I18n.tr("litematlist.tooltip.cache_lifetime_range")), mouseX, mouseY);
        }

        if (!this.status.isEmpty() && System.currentTimeMillis() - this.statusTime < 3000L) {
            int color = this.statusError ? 0xFFFF5555 : 0xFF55FF55;
            ctx.drawCenteredString(this.font, this.status,
                    this.width / 2, this.fieldY + this.fieldH + 10, color);
        }
    }
}
//#elseif MC == 260200
package com.litematlist.gui;

import com.litematlist.I18n;
import com.litematlist.stocking.ChestCacheHolder;
import com.litematlist.stocking.ChestCacheSettings;
import fi.dy.masa.malilib.gui.GuiBase;
import fi.dy.masa.malilib.gui.button.ButtonGeneric;
import fi.dy.masa.malilib.gui.button.IButtonActionListener;
import fi.dy.masa.malilib.render.GuiContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

/**
 * 缓存配置界面：设置「箱子追踪」的容器缓存有效时间（小时）。
 */
public class ChestCacheConfigScreen extends GuiBase {

    private final GuiBase parent;
    private EditBox hoursField;
    private int fieldX, fieldY, fieldW, fieldH;
    private String status = "";
    private boolean statusError = false;
    private long statusTime = 0L;

    public ChestCacheConfigScreen(GuiBase parent) {
        super();
        this.parent = parent;
        this.title = I18n.tr("litematlist.title.cache_config");
    }

    @Override
    public void initGui() {
        super.initGui();

        this.fieldW = 200;
        this.fieldH = 20;
        this.fieldX = this.width / 2 - this.fieldW / 2;
        this.fieldY = this.height / 2 - 10;

        this.hoursField = new EditBox(this.font, fieldX, fieldY, fieldW, fieldH, Component.empty());
        this.hoursField.setMaxLength(7);
        this.hoursField.setValue(formatHours(ChestCacheHolder.hours));
        this.hoursField.moveCursorToEnd(false);
        this.addRenderableWidget(this.hoursField);

        int buttonY = this.height - 38;
        ButtonGeneric saveBtn = new ButtonGeneric(this.width / 2 - 85, buttonY, 80, 20,
                I18n.tr("litematlist.button.save"));
        saveBtn.setRenderDefaultBackground(true);
        this.addButton(saveBtn, (IButtonActionListener) (b, mb) -> applySetting());

        ButtonGeneric backBtn = new ButtonGeneric(this.width / 2 + 5, buttonY, 80, 20,
                I18n.tr("litematlist.button.back"));
        backBtn.setRenderDefaultBackground(true);
        this.addButton(backBtn, (IButtonActionListener) (b, mb) ->
                Minecraft.getInstance().setScreenAndShow(parent));
    }

    private static String formatHours(double hours) {
        if (hours == Math.floor(hours)) return String.valueOf((long) hours);
        return String.valueOf(hours);
    }

    private void applySetting() {
        String raw = this.hoursField.getValue().trim();
        double value;
        try {
            value = Double.parseDouble(raw);
        } catch (NumberFormatException e) {
            this.status = I18n.tr("litematlist.message.cache_hours_invalid");
            this.statusError = true;
            this.statusTime = System.currentTimeMillis();
            return;
        }
        double clamped = ChestCacheSettings.clamp(value);
        ChestCacheSettings.save(clamped);
        this.hoursField.setValue(formatHours(clamped));
        this.status = I18n.tr("litematlist.message.cache_lifetime_saved", formatHours(clamped));
        this.statusError = false;
        this.statusTime = System.currentTimeMillis();
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == 256) { // ESC：返回上一级菜单
            Minecraft.getInstance().setScreenAndShow(parent);
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor gfx, int mouseX, int mouseY, float partialTicks) {
        GuiContext ctx = GuiContext.fromGuiGraphics(gfx);
        this.extractBackground(gfx, mouseX, mouseY, partialTicks);

        super.extractRenderState(gfx, mouseX, mouseY, partialTicks);

        // 标题画在 super 之后，避免被背景层压暗（保证纯白）
        String label = I18n.tr("litematlist.label.cache_lifetime_hours");
        ctx.drawCenteredString(this.font, label, this.width / 2, this.fieldY - 16, 0xFFFFFFFF);

        // 输入框悬停提示：取值范围
        if (mouseX >= this.fieldX && mouseX <= this.fieldX + this.fieldW
                && mouseY >= this.fieldY && mouseY <= this.fieldY + this.fieldH) {
            ctx.renderTooltip(this.font,
                    Component.literal(I18n.tr("litematlist.tooltip.cache_lifetime_range")), mouseX, mouseY);
        }

        if (!this.status.isEmpty() && System.currentTimeMillis() - this.statusTime < 3000L) {
            int color = this.statusError ? 0xFFFF5555 : 0xFF55FF55;
            ctx.drawCenteredString(this.font, this.status,
                    this.width / 2, this.fieldY + this.fieldH + 10, color);
        }
    }
}
//#else
package com.litematlist.gui;

import com.litematlist.I18n;
import com.litematlist.stocking.ChestCacheHolder;
import com.litematlist.stocking.ChestCacheSettings;
import fi.dy.masa.malilib.gui.GuiBase;
import fi.dy.masa.malilib.gui.button.ButtonGeneric;
import fi.dy.masa.malilib.gui.button.IButtonActionListener;
import fi.dy.masa.malilib.render.GuiContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

/**
 * 缓存配置界面：设置「箱子追踪」的容器缓存有效时间（小时）。
 */
public class ChestCacheConfigScreen extends GuiBase {

    private final GuiBase parent;
    private EditBox hoursField;
    private int fieldX, fieldY, fieldW, fieldH;
    private String status = "";
    private boolean statusError = false;
    private long statusTime = 0L;

    public ChestCacheConfigScreen(GuiBase parent) {
        super();
        this.parent = parent;
        this.title = I18n.tr("litematlist.title.cache_config");
    }

    @Override
    public void initGui() {
        super.initGui();

        this.fieldW = 200;
        this.fieldH = 20;
        this.fieldX = this.width / 2 - this.fieldW / 2;
        this.fieldY = this.height / 2 - 10;

        this.hoursField = new EditBox(this.font, fieldX, fieldY, fieldW, fieldH, Component.empty());
        this.hoursField.setMaxLength(7);
        this.hoursField.setValue(formatHours(ChestCacheHolder.hours));
        this.hoursField.moveCursorToEnd(false);
        this.addRenderableWidget(this.hoursField);

        int buttonY = this.height - 38;
        ButtonGeneric saveBtn = new ButtonGeneric(this.width / 2 - 85, buttonY, 80, 20,
                I18n.tr("litematlist.button.save"));
        saveBtn.setRenderDefaultBackground(true);
        this.addButton(saveBtn, (IButtonActionListener) (b, mb) -> applySetting());

        ButtonGeneric backBtn = new ButtonGeneric(this.width / 2 + 5, buttonY, 80, 20,
                I18n.tr("litematlist.button.back"));
        backBtn.setRenderDefaultBackground(true);
        this.addButton(backBtn, (IButtonActionListener) (b, mb) ->
                Minecraft.getInstance().setScreenAndShow(parent));
    }

    private static String formatHours(double hours) {
        if (hours == Math.floor(hours)) return String.valueOf((long) hours);
        return String.valueOf(hours);
    }

    private void applySetting() {
        String raw = this.hoursField.getValue().trim();
        double value;
        try {
            value = Double.parseDouble(raw);
        } catch (NumberFormatException e) {
            this.status = I18n.tr("litematlist.message.cache_hours_invalid");
            this.statusError = true;
            this.statusTime = System.currentTimeMillis();
            return;
        }
        double clamped = ChestCacheSettings.clamp(value);
        ChestCacheSettings.save(clamped);
        this.hoursField.setValue(formatHours(clamped));
        this.status = I18n.tr("litematlist.message.cache_lifetime_saved", formatHours(clamped));
        this.statusError = false;
        this.statusTime = System.currentTimeMillis();
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == 41) { // ESC（26.3 SDL scancode）：返回上一级菜单
            Minecraft.getInstance().setScreenAndShow(parent);
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
//#if MC == 260400
    public void extractRenderState(GuiGraphicsExtractor gfx) {
        int mouseX = gfx.mouseX();
        int mouseY = gfx.mouseY();
        float partialTicks = gfx.partialTicks();
//#else
    public void extractRenderState(GuiGraphicsExtractor gfx, int mouseX, int mouseY, float partialTicks) {
//#endif
        GuiContext ctx = GuiContext.fromGuiGraphics(gfx);
//#if MC == 260400
        this.extractBackground(gfx);
//#else
        this.extractBackground(gfx, mouseX, mouseY, partialTicks);
//#endif

//#if MC == 260400
        super.extractRenderState(gfx);
//#else
        super.extractRenderState(gfx, mouseX, mouseY, partialTicks);
//#endif

        // 标题画在 super 之后，避免被背景层压暗（保证纯白）
        String label = I18n.tr("litematlist.label.cache_lifetime_hours");
        ctx.drawCenteredString(this.font, label, this.width / 2, this.fieldY - 16, 0xFFFFFFFF);

        // 输入框悬停提示：取值范围
        if (mouseX >= this.fieldX && mouseX <= this.fieldX + this.fieldW
                && mouseY >= this.fieldY && mouseY <= this.fieldY + this.fieldH) {
            ctx.renderTooltip(this.font,
                    Component.literal(I18n.tr("litematlist.tooltip.cache_lifetime_range")), mouseX, mouseY);
        }

        if (!this.status.isEmpty() && System.currentTimeMillis() - this.statusTime < 3000L) {
            int color = this.statusError ? 0xFFFF5555 : 0xFF55FF55;
            ctx.drawCenteredString(this.font, this.status,
                    this.width / 2, this.fieldY + this.fieldH + 10, color);
        }
    }
}
//#endif
