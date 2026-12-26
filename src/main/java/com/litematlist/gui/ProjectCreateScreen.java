package com.litematlist.gui;

import com.litematlist.LitematListMod;
import com.litematlist.util.I18n;
//#if MC < 12001
//$$ import com.mojang.blaze3d.vertex.PoseStack;
//#endif

import fi.dy.masa.malilib.gui.GuiBase;
import fi.dy.masa.malilib.gui.button.ButtonGeneric;
import fi.dy.masa.malilib.gui.button.IButtonActionListener;
//#if MC >= 260102
//$$ import fi.dy.masa.malilib.render.GuiContext;
//#endif

import net.minecraft.client.Minecraft;
//#if MC >= 12001 && MC < 260102
import net.minecraft.client.gui.GuiGraphics;
//#elseif MC < 12001
//$$ import net.minecraft.client.gui.GuiComponent;
//#else
//$$ import net.minecraft.client.gui.GuiGraphicsExtractor;
//#endif
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
//#if MC == 11701
//$$ import net.minecraft.network.chat.TextComponent;
//#elseif MC >= 260102
//$$ import net.minecraft.network.chat.Style;
//#endif
//#if MC >= 12101

import java.net.URI;
//#endif

public class ProjectCreateScreen extends GuiBase {

    private final GuiBase parent;
    private EditBox textField;
    private boolean duplicateName = false;

    public ProjectCreateScreen(GuiBase parent) {
        super();
        this.parent = parent;
        this.title = I18n.tr("litematlist.title.new_project");
    }

    @Override
    public void initGui() {
        super.initGui();

        int fieldWidth = 300;
        int fieldX = this.width / 2 - fieldWidth / 2;
        int fieldY = this.height / 2 - 20;

//#if MC != 11701
        this.textField = new EditBox(this.font, fieldX, fieldY, fieldWidth, 20, Component.empty());
//#else
        //$$ this.textField =
                //$$ new EditBox(this.font, fieldX, fieldY, fieldWidth, 20, TextComponent.EMPTY);
//#endif
        this.textField.setMaxLength(50);
        this.textField.setBordered(false);
//#if MC < 260102
        this.addWidget(this.textField);
//#else
        //$$ this.addRenderableWidget(this.textField);
//#endif

        int buttonY = this.height - 38;

        ButtonGeneric confirmBtn =
                new ButtonGeneric(
                        this.width / 2 - 85,
                        buttonY,
                        80,
                        20,
                        I18n.tr("litematlist.button.confirm"));
        confirmBtn.setRenderDefaultBackground(true);
        this.addButton(confirmBtn, (IButtonActionListener) (b, mb) -> confirmCreate());

        ButtonGeneric cancelBtn =
                new ButtonGeneric(
                        this.width / 2 + 5, buttonY, 80, 20, I18n.tr("litematlist.button.cancel"));
        cancelBtn.setRenderDefaultBackground(true);
        this.addButton(
                cancelBtn,
                (IButtonActionListener)
//#if MC < 260102
                        (b, mb) -> Minecraft.getInstance().setScreen(new MaterialListScreen()));
//#else
                        //$$ (b, mb) ->
                                //$$ Minecraft.getInstance().setScreenAndShow(new MaterialListScreen()));
//#endif
    }

    private void confirmCreate() {
        String name = this.textField.getValue().trim();
        if (name.isEmpty()) return;
        // 阻止保留名称（与导出目录重名）：rawmaterials / project / treetable
        if ("rawmaterials".equalsIgnoreCase(name)
                || "project".equalsIgnoreCase(name)
                || "treetable".equalsIgnoreCase(name)) {
            Minecraft client = Minecraft.getInstance();
            if (client.player != null) {
//#if MC != 11701
                Component msg1 = Component.literal("§cMINGYUNTIANS阻止了你创建此文件夹");
//#else
                //$$ Component msg1 = new TextComponent("§cMINGYUNTIANS阻止了你创建此文件夹");
//#endif
                Component link =
//#if MC != 11701
                        Component.literal(" §b§u点击进入我的空间")
//#else
                        //$$ new TextComponent(" §b§u点击进入我的空间")
//#endif
//#if MC < 260102
                                .withStyle(
                                        style ->
                                                style.withClickEvent(
//#endif
//#if MC < 12106
                                                                //$$ new ClickEvent(
                                                                        //$$ ClickEvent.Action.OPEN_URL,
//#endif
//#if MC >= 12106 && MC < 260102
                                                                new ClickEvent.OpenUrl(
//#elseif MC < 12101
                                                                        //$$ "https://space.bilibili.com/388648945"))
//#endif
//#if MC >= 12101 && MC < 260102
                                                                        URI.create(
//#endif
//#if MC >= 12106 && MC < 260102
                                                                                "https://space.bilibili.com/388648945")))
//#elseif MC >= 12101 && MC < 12106
                                                                                        //$$ "https://space.bilibili.com/388648945")
                                                                                //$$ .toString()))
//#endif
//#if MC < 260102
                                                        .withUnderlined(true));
                client.player.displayClientMessage(msg1.copy().append(link), false);
//#else
                                //$$ .copy()
                                //$$ .setStyle(
                                        //$$ Style.EMPTY
                                                //$$ .withClickEvent(
                                                        //$$ new ClickEvent.OpenUrl(
                                                                //$$ URI.create(
                                                                        //$$ "https://space.bilibili.com/388648945")))
                                                //$$ .withUnderlined(true));
                //$$ client.player.sendSystemMessage(msg1.copy().append(link));
//#endif
            }
            LitematListMod.LOGGER.warn("阻止创建名为 'rawmaterials' 的项目文件夹");
            return;
        }

        for (MaterialListScreen.LoadedEntry entry : MaterialListScreen.getLoadedEntries()) {
            if (entry.isProject && entry.name().equals(name)) {
                duplicateName = true;
                return; // 已存在同名项目，不创建，下次渲染显示红字提示
            }
        }
        duplicateName = false;
        MaterialListScreen.createProject(name);
//#if MC < 260102
        Minecraft.getInstance().setScreen(new MaterialListScreen());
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
        //$$ Minecraft.getInstance().setScreenAndShow(new MaterialListScreen());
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

        String hint = I18n.tr("litematlist.title.enter_project_name");
//#if MC >= 12001 && MC < 260102
        drawContext.drawCenteredString(
                this.font, hint, this.width / 2, this.height / 2 - 40, 0xFFFFFFFF);
//#elseif MC < 12001
        //$$ this.font.drawShadow(
                //$$ matrices,
                //$$ hint,
                //$$ this.width / 2 - this.font.width(hint) / 2,
                //$$ this.height / 2 - 40,
                //$$ 0xFFFFFFFF);
//#else
        //$$ ctx.drawCenteredString(this.font, hint, this.width / 2, this.height / 2 - 40, 0xFFFFFFFF);
//#endif

        if (duplicateName) {
//#if MC >= 12001 && MC < 260102
            drawContext.drawCenteredString(
//#elseif MC < 12001
            //$$ this.font.drawShadow(
                    //$$ matrices,
                    //$$ "该文件夹名称已存在",
                    //$$ this.width / 2 - this.font.width("该文件夹名称已存在") / 2,
                    //$$ this.height / 2 - 52,
                    //$$ 0xFFFF5555);
//#else
            //$$ ctx.drawCenteredString(
//#endif
//#if MC >= 12001
                    this.font, "该文件夹名称已存在", this.width / 2, this.height / 2 - 52, 0xFFFF5555);
//#endif
        }

        if (this.textField != null) {
//#if MC != 11701
            int x1 = this.textField.getX() - 2;
            int y1 = this.textField.getY() - 2;
            int x2 = this.textField.getX() + this.textField.getWidth() + 2;
            int y2 = this.textField.getY() + this.textField.getHeight() + 2;
//#else
            //$$ int x1 = this.textField.x - 2;
            //$$ int y1 = this.textField.y - 2;
            //$$ int x2 = this.textField.x + this.textField.getWidth() + 2;
            //$$ int y2 = this.textField.y + this.textField.getHeight() + 2;
//#endif

//#if MC < 12001
            //$$ GuiComponent.fill(matrices, x1, y1, x2, y1 + 1, 0xFFFFFFFF);
            //$$ GuiComponent.fill(matrices, x1, y2 - 1, x2, y2, 0xFFFFFFFF);
            //$$ GuiComponent.fill(matrices, x1, y1, x1 + 1, y2, 0xFFFFFFFF);
            //$$ GuiComponent.fill(matrices, x2 - 1, y1, x2, y2, 0xFFFFFFFF);
//$$
            //$$ GuiComponent.fill(matrices, x1 + 1, y1 + 1, x2 - 1, y2 - 1, 0x4D000000);
            //$$ GuiComponent.fill(
                    //$$ matrices,
//#endif
//#if MC >= 12001 && MC < 260102
            drawContext.fill(x1, y1, x2, y1 + 1, 0xFFFFFFFF);
            drawContext.fill(x1, y2 - 1, x2, y2, 0xFFFFFFFF);
            drawContext.fill(x1, y1, x1 + 1, y2, 0xFFFFFFFF);
            drawContext.fill(x2 - 1, y1, x2, y2, 0xFFFFFFFF);

            drawContext.fill(x1 + 1, y1 + 1, x2 - 1, y2 - 1, 0x4D000000);
            drawContext.fill(
//#elseif MC == 11701
                    //$$ this.textField.x,
                    //$$ this.textField.y,
                    //$$ this.textField.x + this.textField.getWidth(),
                    //$$ this.textField.y + this.textField.getHeight(),
//#elseif MC >= 260102
            //$$ ctx.fill(x1, y1, x2, y1 + 1, 0xFFFFFFFF);
            //$$ ctx.fill(x1, y2 - 1, x2, y2, 0xFFFFFFFF);
            //$$ ctx.fill(x1, y1, x1 + 1, y2, 0xFFFFFFFF);
            //$$ ctx.fill(x2 - 1, y1, x2, y2, 0xFFFFFFFF);
//$$
            //$$ ctx.fill(x1 + 1, y1 + 1, x2 - 1, y2 - 1, 0x4D000000);
            //$$ ctx.fill(
//#endif
//#if MC != 11701
                    this.textField.getX(),
                    this.textField.getY(),
                    this.textField.getX() + this.textField.getWidth(),
                    this.textField.getY() + this.textField.getHeight(),
//#endif
                    0x4D333333);

            String text = this.textField.getValue();
//#if MC != 11701
            int textX = this.textField.getX() + 4;
            int textY = this.textField.getY() + (this.textField.getHeight() - 8) / 2;
//#else
            //$$ int textX = this.textField.x + 4;
            //$$ int textY = this.textField.y + (this.textField.getHeight() - 8) / 2;
//#endif
//#if MC >= 12001 && MC < 260102
            drawContext.drawString(this.font, text, textX, textY, 0xFFFFFFFF, false);
//#elseif MC < 12001
            //$$ this.font.draw(matrices, text, textX, textY, 0xFFFFFFFF);
//#else
            //$$ ctx.drawString(this.font, text, textX, textY, 0xFFFFFFFF);
//#endif

            if (this.textField.isFocused() && System.currentTimeMillis() % 1000 < 500) {
                int cursorPos = this.textField.getCursorPosition();
                String beforeCursor = text.substring(0, Math.min(cursorPos, text.length()));
                int cursorX = textX + this.font.width(beforeCursor);
//#if MC >= 12001 && MC < 260102
                drawContext.fill(
//#elseif MC < 12001
                //$$ GuiComponent.fill(
                        //$$ matrices,
//#else
                //$$ ctx.fill(
//#endif
                        cursorX,
//#if MC != 11701
                        this.textField.getY() + 2,
//#else
                        //$$ this.textField.y + 2,
//#endif
                        cursorX + 1,
//#if MC != 11701
                        this.textField.getY() + this.textField.getHeight() - 2,
//#else
                        //$$ this.textField.y + this.textField.getHeight() - 2,
//#endif
                        0xFFFFFFFF);
            }
        }
    }

    @Override
    public void removed() {
        super.removed();
        if (this.textField != null) {
//#if MC != 11701
            this.textField.setFocused(false);
//#else
            //$$ this.setFocused(null);
//#endif
        }
    }
}
