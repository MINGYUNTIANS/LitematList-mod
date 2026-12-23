package com.litematlist.gui;

import com.litematlist.I18n;
import fi.dy.masa.malilib.gui.GuiBase;
import fi.dy.masa.malilib.gui.button.ButtonGeneric;
import fi.dy.masa.malilib.gui.button.IButtonActionListener;
import net.minecraft.client.MinecraftClient;

/**
 * 新建入口界面：选择新建项目文件夹或新建空的普通材料列表。
 */
public class NewEntryScreen extends GuiBase {

    private final GuiBase parent;

    public NewEntryScreen(GuiBase parent) {
        super();
        this.parent = parent;
        this.title = I18n.tr("litematlist.title.new_entry");
    }

    @Override
    public void initGui() {
        super.initGui();

        String projectLabel = I18n.tr("litematlist.button.new_project_folder");
        String listLabel = I18n.tr("litematlist.button.new_material_list");
        int projectW = Math.max(160, this.textRenderer.getWidth(projectLabel) + 24);
        int listW = Math.max(160, this.textRenderer.getWidth(listLabel) + 24);
        int buttonW = Math.max(projectW, listW);
        int centerX = (this.width - buttonW) / 2;
        int buttonY = this.height / 2 - 30;

        ButtonGeneric projectBtn = new ButtonGeneric(centerX, buttonY, buttonW, 20, projectLabel);
        projectBtn.setRenderDefaultBackground(true);
        this.addButton(projectBtn, (IButtonActionListener) (b, mb) ->
                MinecraftClient.getInstance().setScreen(new ProjectCreateScreen(this)));

        ButtonGeneric listBtn = new ButtonGeneric(centerX, buttonY + 26, buttonW, 20, listLabel);
        listBtn.setRenderDefaultBackground(true);
        this.addButton(listBtn, (IButtonActionListener) (b, mb) ->
                MinecraftClient.getInstance().setScreen(new ManualListCreateScreen(this)));

        ButtonGeneric backBtn = new ButtonGeneric(this.width / 2 - 40, this.height - 38, 80, 20,
                I18n.tr("litematlist.button.back"));
        backBtn.setRenderDefaultBackground(true);
        this.addButton(backBtn, (IButtonActionListener) (b, mb) ->
                MinecraftClient.getInstance().setScreen(this.parent));
    }
}
