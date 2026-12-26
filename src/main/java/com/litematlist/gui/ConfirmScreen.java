package com.litematlist.gui;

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
//#elseif MC >= 260102
//$$ import net.minecraft.client.gui.GuiGraphicsExtractor;
//#endif

public class ConfirmScreen extends GuiBase {

    private final GuiBase parent;
    private final String message;
    private final Runnable onConfirm;

    public ConfirmScreen(GuiBase parent, String title, String message, Runnable onConfirm) {
        super();
        this.parent = parent;
        this.message = message;
        this.onConfirm = onConfirm;
        this.title = title;
    }

    @Override
    public void initGui() {
        super.initGui();

        int buttonY = this.height - 38;

        ButtonGeneric confirmBtn =
                new ButtonGeneric(
                        this.width / 2 - 85,
                        buttonY,
                        80,
                        20,
                        I18n.tr("litematlist.button.confirm"));
        confirmBtn.setRenderDefaultBackground(true);
        this.addButton(
                confirmBtn,
                (IButtonActionListener)
                        (b, mb) -> {
                            onConfirm.run();
//#if MC < 260102
                            Minecraft.getInstance().setScreen(this.parent);
//#else
                            //$$ Minecraft.getInstance().setScreenAndShow(this.parent);
//#endif
                        });

        ButtonGeneric cancelBtn =
                new ButtonGeneric(
                        this.width / 2 + 5, buttonY, 80, 20, I18n.tr("litematlist.button.cancel"));
        cancelBtn.setRenderDefaultBackground(true);
        this.addButton(
                cancelBtn,
//#if MC < 260102
                (IButtonActionListener) (b, mb) -> Minecraft.getInstance().setScreen(this.parent));
    }

    @Override
//#endif
//#if MC >= 12001 && MC < 260102
    public void render(GuiGraphics drawContext, int mouseX, int mouseY, float partialTicks) {
//#elseif MC < 12001
    //$$ public void render(PoseStack matrices, int mouseX, int mouseY, float partialTicks) {
        //$$ this.renderBackground(matrices);
        //$$ super.render(matrices, mouseX, mouseY, partialTicks);
//$$
        //$$ this.font.drawShadow(
                //$$ matrices,
                //$$ this.title,
                //$$ this.width / 2 - this.font.width(this.title) / 2,
                //$$ this.height / 2 - 30,
                //$$ 0xFFFF5555);
        //$$ this.font.drawShadow(
                //$$ matrices,
                //$$ this.message,
                //$$ this.width / 2 - this.font.width(this.message) / 2,
                //$$ this.height / 2 - 10,
                //$$ 0xFFFFFFFF);
//#endif
//#if MC >= 12101 && MC < 260102
        this.renderBackground(drawContext, mouseX, mouseY, partialTicks);
//#elseif MC == 12001
        //$$ this.renderBackground(drawContext);
//#endif
//#if MC >= 12001 && MC < 260102
        super.render(drawContext, mouseX, mouseY, partialTicks);

        drawContext.drawCenteredString(
//#elseif MC >= 260102
                //$$ (IButtonActionListener)
                        //$$ (b, mb) -> Minecraft.getInstance().setScreenAndShow(this.parent));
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
//#if MC >= 260102
//$$
        //$$ ctx.drawCenteredString(
//#endif
//#if MC >= 12001
                this.font, this.title, this.width / 2, this.height / 2 - 30, 0xFFFF5555);
//#endif
//#if MC >= 12001 && MC < 260102
        drawContext.drawCenteredString(
//#elseif MC >= 260102
        //$$ ctx.drawCenteredString(
//#endif
//#if MC >= 12001
                this.font, this.message, this.width / 2, this.height / 2 - 10, 0xFFFFFFFF);
//#endif
    }
}
