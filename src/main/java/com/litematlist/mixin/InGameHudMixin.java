package com.litematlist.mixin;

import com.litematlist.hud.MaterialListHudRenderer;
//#if MC < 12001
//$$ import com.mojang.blaze3d.vertex.PoseStack;
//#endif
//#if MC >= 12101 && MC < 260400

import net.minecraft.client.DeltaTracker;
//#elseif MC < 12101
//$$
//#endif
//#if MC < 260200
import net.minecraft.client.gui.Gui;
//#endif
//#if MC >= 12001 && MC < 260102
import net.minecraft.client.gui.GuiGraphics;
//#elseif MC == 260400
//$$
//#endif
//#if MC >= 260102
//$$ import net.minecraft.client.gui.GuiGraphicsExtractor;
//#endif
//#if MC >= 260200
//$$ import net.minecraft.client.gui.Hud;
//#endif

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

//#if MC < 260102
/**
 * 在游戏 HUD 渲染完成后绘制本模组的材料列表 HUD。
 */
//#endif
//#if MC < 260200
@Mixin(Gui.class)
//#else
//$$ @Mixin(Hud.class)
//#endif
public class InGameHudMixin {
//#if MC < 260102

    @Inject(method = "render", at = @At("TAIL"))
//#endif
//#if MC < 12001
    //$$ private void litematlist_renderHud(PoseStack matrices, float tickDelta, CallbackInfo ci) {
        //$$ MaterialListHudRenderer.render(matrices);
//#elseif MC == 12001
    //$$ private void litematlist_renderHud(GuiGraphics context, float tickDelta, CallbackInfo ci) {
//#elseif MC >= 260102
    //$$ @Inject(method = "extractRenderState", at = @At("TAIL"))
//#endif
//#if MC >= 12101 && MC < 260400
    private void litematlist_renderHud(
//#endif
//#if MC >= 12101 && MC < 260102
            GuiGraphics context, DeltaTracker tickCounter, CallbackInfo ci) {
//#endif
//#if MC >= 12001 && MC < 260102
        MaterialListHudRenderer.render(context);
//#elseif MC >= 260102 && MC < 260400
            //$$ GuiGraphicsExtractor gfx, DeltaTracker deltaTracker, CallbackInfo ci) {
//#elseif MC == 260400
    //$$ private void litematlist_renderHud(GuiGraphicsExtractor gfx, CallbackInfo ci) {
//#endif
//#if MC >= 260102
        //$$ MaterialListHudRenderer.render(gfx);
//#endif
    }
}
