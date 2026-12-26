package com.litematlist.preview;

//#if MC < 12001
//$$ import com.mojang.blaze3d.systems.RenderSystem;
//$$ import com.mojang.blaze3d.vertex.PoseStack;
//$$
//#endif
import it.unimi.dsi.fastutil.booleans.BooleanConsumer;

//#if MC == 11701
//$$ import net.minecraft.client.Minecraft;
//#endif
//#if MC >= 12001 && MC < 260102
import net.minecraft.client.gui.GuiGraphics;
//#elseif MC < 12001
//$$ import net.minecraft.client.gui.GuiComponent;
//#else
//$$ import net.minecraft.client.gui.GuiGraphicsExtractor;
//#endif
//#if MC == 260400
//$$ import net.minecraft.client.gui.GuiPipeline;
//#endif
import net.minecraft.client.gui.components.AbstractWidget;
//#if MC == 12101 || MC == 12108 || MC == 12110 || MC == 260102 || MC == 260200 || MC == 260300 || MC == 260400
import net.minecraft.client.gui.components.Tooltip;
//#endif
import net.minecraft.client.gui.narration.NarrationElementOutput;
//#if MC >= 12110
import net.minecraft.client.input.MouseButtonEvent;
//#elseif MC == 12104
//$$ import net.minecraft.client.renderer.RenderType;
//#endif
//#if MC >= 12108 && MC < 260400
import net.minecraft.client.renderer.RenderPipelines;
//#endif
//#if MC >= 11904
import net.minecraft.network.chat.CommonComponents;
//#endif
import net.minecraft.network.chat.Component;
//#if MC == 11701
//$$ import net.minecraft.network.chat.TranslatableComponent;
//#endif
//#if MC < 12111
import net.minecraft.resources.ResourceLocation;
//#else
//$$ import net.minecraft.resources.Identifier;
//#endif

public class OnOffButton extends AbstractWidget {

    private final Component name;
    private final BooleanConsumer listener;
//#if MC < 12111
    private final ResourceLocation onSprite;
    private final ResourceLocation onSpriteFocused;
    private final ResourceLocation offSprite;
    private final ResourceLocation offSpriteFocused;
//#else
    //$$ private final Identifier onSprite;
    //$$ private final Identifier onSpriteFocused;
    //$$ private final Identifier offSprite;
    //$$ private final Identifier offSpriteFocused;
//#endif
    private boolean on;

    public OnOffButton(
            int width,
            int height,
            Component name,
            BooleanConsumer listener,
//#if MC < 12111
            ResourceLocation onSprite,
            ResourceLocation onSpriteFocused,
            ResourceLocation offSprite,
            ResourceLocation offSpriteFocused) {
//#endif
//#if MC == 11701
        //$$ super(0, 0, width, height, Component.nullToEmpty(""));
//#elseif MC >= 12111
            //$$ Identifier onSprite,
            //$$ Identifier onSpriteFocused,
            //$$ Identifier offSprite,
            //$$ Identifier offSpriteFocused) {
//#endif
//#if MC >= 11904
        super(0, 0, width, height, CommonComponents.EMPTY);
//#endif
        this.name = name;
        this.listener = listener;
        this.onSprite = onSprite;
        this.onSpriteFocused = onSpriteFocused;
        this.offSprite = offSprite;
        this.offSpriteFocused = offSpriteFocused;
//#if MC >= 11904
        updateTooltip();
    }

    @Override
//#else
    //$$ }
//$$
    //$$ @Override
    //$$ public void renderButton(PoseStack matrices, int mouseX, int mouseY, float delta) {
        //$$ // 1.17.1 无独立 GUI 精灵图集，纹理需手动绑定；ClickableWidget 无 getX()/getY()，用字段 x/y
//#endif
//#if MC == 11904
    //$$ public void renderWidget(PoseStack matrices, int mouseX, int mouseY, float delta) {
        //$$ // MC 1.19.4: the sprite has to be bound manually, DrawableHelper.drawTexture only sets the
        //$$ // shader
//#endif
//#if MC >= 12001 && MC < 260102
    protected void renderWidget(GuiGraphics context, int mouseX, int mouseY, float delta) {
//#elseif MC < 12001
        //$$ RenderSystem.setShaderTexture(
                //$$ 0,
//#endif
//#if MC == 12001
        //$$ context.blit(
//#elseif MC >= 260102 && MC < 260400
    //$$ protected void extractWidgetRenderState(
            //$$ GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
//#elseif MC == 260400
    //$$ protected void extractWidgetRenderState(GuiGraphicsExtractor context) {
//#endif
//#if MC >= 12101
        context.blitSprite(
//#endif
//#if MC >= 12108 && MC < 260400
                RenderPipelines.GUI_TEXTURED,
//#elseif MC == 12104
                //$$ RenderType::guiTextured,
//#elseif MC == 260400
                //$$ GuiPipeline.TEXTURED,
//#endif
                on
                        ? (isHovered() ? offSpriteFocused : offSprite)
//#if MC < 12001
                        //$$ : (isHovered() ? onSpriteFocused : onSprite));
        //$$ GuiComponent.blit(
                //$$ matrices,
//#endif
//#if MC >= 12001
                        : (isHovered() ? onSpriteFocused : onSprite),
//#elseif MC == 11701
                //$$ this.x,
                //$$ this.y,
//#endif
//#if MC >= 11904
                getX(),
                getY(),
//#endif
//#if MC < 12001
                //$$ 0,
//#endif
//#if MC < 12101
                //$$ 0.0F,
                //$$ 0.0F,
                //$$ getWidth(),
                //$$ getHeight(),
//#endif
                getWidth(),
                getHeight());
    }

//#if MC >= 11904
    @Override
    protected void updateWidgetNarration(NarrationElementOutput builder) {
//#else
    //$$ private void renderTooltipText(PoseStack matrices, int mouseX, int mouseY) {
        //$$ Component tooltip =
                //$$ new TranslatableComponent(
                        //$$ on ? "litematlist.preview.disable" : "litematlist.preview.enable", name);
        //$$ Minecraft mc = Minecraft.getInstance();
        //$$ int textWidth = mc.font.width(tooltip);
        //$$ int textX = mouseX + 10;
        //$$ int textY = mouseY - 10;
        //$$ GuiComponent.fill(
                //$$ matrices, textX - 3, textY - 3, textX + textWidth + 3, textY + 9, 0xF0100010);
        //$$ mc.font.drawShadow(matrices, tooltip, (float) textX, (float) textY, 0xFFFFFFFF);
    //$$ }
//$$
    //$$ @Override
    //$$ public void updateNarration(NarrationElementOutput builder) {
//#endif
        defaultButtonNarrationText(builder);
    }

    @Override
//#if MC >= 12110
    public void onClick(MouseButtonEvent click, boolean doubled) {
//#else
    //$$ public void onClick(double mouseX, double mouseY) {
//#endif
        on = !on;
        listener.accept(on);
//#if MC >= 11904
        updateTooltip();
//#endif
    }

    /** 同步开关状态（不触发回调），用于把按钮状态与当前界面状态对齐 */
    public void setOn(boolean on) {
        this.on = on;
//#if MC >= 12104
        updateTooltip();
    }

//#elseif MC == 11701
    //$$ }
//#endif
//#if MC == 12104 || MC == 12111
    //$$ private void updateTooltip() {}
//#endif
//#if MC == 11701 || MC == 12104 || MC == 12111
//$$
    //$$ /** 当前开关状态对应的悬停提示（供全屏预览在面板之上绘制） */
//#elseif MC >= 11904 && MC < 12104
        //$$ updateTooltip();
    //$$ }
//$$
//#endif
//#if MC >= 11904 && MC < 12101
    //$$ private void updateTooltip() {}
//$$
    //$$ /** 当前开关状态对应的悬停提示（在全屏预览面板之上手动绘制） */
//#elseif MC >= 260102
    //$$ /** 悬停提示文本（26.x 的预览按钮为自绘，需要手动绘制 tooltip） */
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12104 || MC == 12111 || MC == 260102 || MC == 260200 || MC == 260300 || MC == 260400
    //$$ public Component getHoverText() {
//#endif
//#if MC == 11701
        //$$ return new TranslatableComponent(
//#elseif MC == 11904 || MC == 12001 || MC == 12104 || MC == 12111 || MC == 260102 || MC == 260200 || MC == 260300 || MC == 260400
        //$$ return Component.translatable(
//#endif
//#if MC == 11701 || MC == 11904 || MC == 12001 || MC == 12104 || MC == 12111 || MC == 260102 || MC == 260200 || MC == 260300 || MC == 260400
                //$$ on ? "litematlist.preview.disable" : "litematlist.preview.enable", name);
//#endif
//#if MC >= 260102
    //$$ }
//$$
//#endif
//#if MC == 12101 || MC == 12108 || MC == 12110 || MC == 260102 || MC == 260200 || MC == 260300 || MC == 260400
    private void updateTooltip() {
//#endif
//#if MC == 12101 || MC == 12108 || MC == 12110
        setTooltip(
                Tooltip.create(
                        Component.translatable(
                                on ? "litematlist.preview.disable" : "litematlist.preview.enable",
                                name)));
//#elseif MC >= 260102
        //$$ setTooltip(Tooltip.create(getHoverText()));
//#endif
    }
}
