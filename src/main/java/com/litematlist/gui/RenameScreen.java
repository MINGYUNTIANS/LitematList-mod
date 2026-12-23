package com.litematlist.gui;
//#if MC == 11701
//$$import net.minecraft.text.LiteralText;
//#endif

import com.litematlist.I18n;
import com.litematlist.LitematListMod;
import fi.dy.masa.malilib.gui.GuiBase;
import fi.dy.masa.malilib.gui.button.ButtonGeneric;
import fi.dy.masa.malilib.gui.button.IButtonActionListener;
import net.minecraft.client.MinecraftClient;
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
import net.minecraft.client.gui.DrawContext;
//#endif
//#if MC == 12111
//$$import net.minecraft.client.input.KeyInput;
//#endif
import net.minecraft.client.gui.widget.TextFieldWidget;
//#if MC == 12110
import net.minecraft.client.input.KeyInput;
//#endif
import net.minecraft.text.Text;
import java.net.URI;
//#if MC == 11701 || MC == 11904
//$$import net.minecraft.client.util.math.MatrixStack;
//#endif

/**
 * 重命名界面 —— 允许玩家修改 txt 材料列表条目的显示名称。
 * 使用原版输入框自身的光标/滚动逻辑，界面打开时输入框自动聚焦并把光标放到末尾。
 */
public class RenameScreen extends GuiBase {

    private final GuiBase parent;
    private final int entryIndex;
    private final String currentName;
    private final java.util.function.Consumer<String> onRename;
    private TextFieldWidget textField;
    private boolean duplicateName = false;
    private int maxNameLength = 256;
    /** 输入框当前内容的完整预览（换行显示，避免长名称被输入框横向滚动截断） */
    private String previewText = "";

    public RenameScreen(GuiBase parent, int entryIndex, String currentName) {
        super();
        this.parent = parent;
        this.entryIndex = entryIndex;
        this.currentName = currentName;
        this.onRename = null;
        this.title = I18n.tr("litematlist.title.rename");
    }

    /** 通用重命名：确认后把新名字交给回调（备货区域使用） */
    public RenameScreen(GuiBase parent, String currentName, java.util.function.Consumer<String> onRename) {
        super();
        this.parent = parent;
        this.entryIndex = -1;
        this.currentName = currentName;
        this.onRename = onRename;
        this.title = I18n.tr("litematlist.title.rename");
    }

    @Override
    public void initGui() {
        super.initGui();

        // 输入框占满可用宽度；完整名称在上方换行预览，避免原版输入框的横向滚动造成“截断”
        int fieldWidth = Math.max(240, this.width - 40);
        int fieldX = this.width / 2 - fieldWidth / 2;
        int fieldY = this.height / 2 - 10;
        this.previewText = this.currentName;

//#if MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
        this.textField = new TextFieldWidget(this.textRenderer, fieldX, fieldY, fieldWidth, 20, Text.empty());
//#elseif MC == 11701
//$$        this.textField = new TextFieldWidget(this.textRenderer, fieldX, fieldY, fieldWidth, 20, LiteralText.EMPTY);
//#endif
        this.textField.setMaxLength(this.maxNameLength);
        this.textField.setText(this.currentName);
        this.textField.setChangedListener(text -> this.previewText = text);
//#if MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
        this.textField.setCursorToEnd(true);
//#elseif MC == 11701 || MC == 11904 || MC == 12001
//$$        this.textField.setCursorToEnd();
//#endif
        this.addSelectableChild(this.textField);
        // 通过 Screen 设置焦点：1.17.1 的 ClickableWidget#setFocused 是 protected
        this.setFocused(this.textField);

        int buttonY = this.height - 38;

        ButtonGeneric confirmBtn = new ButtonGeneric(this.width / 2 - 85, buttonY, 80, 20,
                I18n.tr("litematlist.button.confirm"));
        confirmBtn.setRenderDefaultBackground(true);
        this.addButton(confirmBtn, (IButtonActionListener) (b, mb) -> confirmRename());

        ButtonGeneric cancelBtn = new ButtonGeneric(this.width / 2 + 5, buttonY, 80, 20,
                I18n.tr("litematlist.button.cancel"));
        cancelBtn.setRenderDefaultBackground(true);
        this.addButton(cancelBtn, (IButtonActionListener) (b, mb) ->
                MinecraftClient.getInstance().setScreen(parent));
    }

    private void confirmRename() {
        String newName = this.textField.getText().trim();
        if (newName.isEmpty()) return;
        if (newName.equals(currentName)) { MinecraftClient.getInstance().setScreen(parent); return; }
        if (onRename != null) {
            onRename.accept(newName);
            MinecraftClient.getInstance().setScreen(parent);
            return;
        }
        // 阻止重命名为保留名称（项目文件夹）：rawmaterials / project / treetable
        if ("rawmaterials".equalsIgnoreCase(newName) || "project".equalsIgnoreCase(newName) || "treetable".equalsIgnoreCase(newName)) {
            // 检查当前条目是否为项目文件夹
            if (entryIndex >= 0 && entryIndex < MaterialListScreen.getLoadedEntries().size()) {
                MaterialListScreen.LoadedEntry cur = MaterialListScreen.getLoadedEntries().get(entryIndex);
                if (cur.isProject) {
                    MinecraftClient client = MinecraftClient.getInstance();
                    if (client.player != null) {
//#if MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
                        Text msg1 = Text.literal("§cMINGYUNTIANS阻止了你创建此文件夹");
//#elseif MC == 11701
//$$                        Text msg1 = new LiteralText("§cMINGYUNTIANS阻止了你创建此文件夹");
//#endif
//#if MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
                        Text link = Text.literal(" §b§u点击进入我的空间")
//#elseif MC == 11701
//$$                        Text link = new LiteralText(" §b§u点击进入我的空间")
//#endif
                                .styled(style -> style
//#if MC == 12108 || MC == 12110 || MC == 12111
                                        .withClickEvent(new net.minecraft.text.ClickEvent.OpenUrl(URI.create("https://space.bilibili.com/388648945")))
//#elseif MC == 11701 || MC == 11904 || MC == 12001
//$$                                        .withClickEvent(new net.minecraft.text.ClickEvent(net.minecraft.text.ClickEvent.Action.OPEN_URL, "https://space.bilibili.com/388648945"))
//#elseif MC == 12101 || MC == 12104
//$$                                        .withClickEvent(new net.minecraft.text.ClickEvent(net.minecraft.text.ClickEvent.Action.OPEN_URL, URI.create("https://space.bilibili.com/388648945").toString()))
//#endif
                                        .withUnderline(true));
                        client.player.sendMessage(msg1.copy().append(link), false);
                    }
                    LitematListMod.LOGGER.warn("阻止重命名项目文件夹为 'rawmaterials'");
                    return;
                }
            }
        }
        // 检测同名项目文件夹
        for (MaterialListScreen.LoadedEntry entry : MaterialListScreen.getLoadedEntries()) {
            if (entry.isProject && entry.name().equals(newName)) {
                duplicateName = true;
                return;
            }
        }
        duplicateName = false;
        MaterialListScreen.renameEntry(this.entryIndex, newName);
        MinecraftClient.getInstance().setScreen(parent);
    }

    @Override
//#if MC == 12110 || MC == 12111
    public boolean keyPressed(KeyInput keyInput) {
//#elseif MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108
//$$    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
//#endif
//#if MC == 12110 || MC == 12111
        if (keyInput.key() == 256) { // ESC：返回上一级菜单
//#elseif MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108
//$$        if (keyCode == 256) { // ESC：返回上一级菜单
//#endif
            MinecraftClient.getInstance().setScreen(parent);
            return true;
        }
//#if MC == 12110 || MC == 12111
        return super.keyPressed(keyInput);
//#elseif MC == 11701 || MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108
//$$        return super.keyPressed(keyCode, scanCode, modifiers);
//#endif
    }

    @Override
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
    public void render(DrawContext drawContext, int mouseX, int mouseY, float partialTicks) {
//#elseif MC == 11701 || MC == 11904
//$$    public void render(MatrixStack matrices, int mouseX, int mouseY, float partialTicks) {
//#endif
//#if MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
        this.renderBackground(drawContext, mouseX, mouseY, partialTicks);
//#elseif MC == 11701 || MC == 11904
//$$        this.renderBackground(matrices);
//#elseif MC == 12001
//$$        this.renderBackground(drawContext);
//#endif
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
        super.render(drawContext, mouseX, mouseY, partialTicks);
//#elseif MC == 11701 || MC == 11904
//$$        super.render(matrices, mouseX, mouseY, partialTicks);
//#endif

        // 完整名称预览：按输入框宽度换行，确保任何长度的名称都能完整看到
        if (this.textField != null) {
            java.util.List<String> previewLines = wrapText(this.previewText, this.textField.getWidth() - 4);
//#if MC == 11701
//$$            int previewX = this.textField.x;
//$$            int previewY = this.textField.y - 8 - previewLines.size() * 10;
//#else
            int previewX = this.textField.getX();
            int previewY = this.textField.getY() - 8 - previewLines.size() * 10;
//#endif
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
            for (String line : previewLines) {
                drawContext.drawText(this.textRenderer, line, previewX, previewY, 0xFFBBBBBB, false);
                previewY += 10;
            }
//#elseif MC == 11701 || MC == 11904
//$$            for (String line : previewLines) {
//$$                this.textRenderer.draw(matrices, line, previewX, previewY, 0xFFBBBBBB);
//$$                previewY += 10;
//$$            }
//#endif
        }

        // 输入框只注册为 selectable，需要手动渲染（含边框、文字、光标与滚动）
        if (this.textField != null) {
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
            this.textField.render(drawContext, mouseX, mouseY, partialTicks);
//#elseif MC == 11701 || MC == 11904
//$$            this.textField.render(matrices, mouseX, mouseY, partialTicks);
//#endif
        }

        // 重名提示
        if (duplicateName) {
//#if MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
            drawContext.drawCenteredTextWithShadow(this.textRenderer, "该文件夹名称已存在",
                    this.width / 2, this.height / 2 + 22, 0xFFFF5555);
//#elseif MC == 11701 || MC == 11904
//$$            this.textRenderer.drawWithShadow(matrices, "该文件夹名称已存在",
//$$                    this.width / 2 - this.textRenderer.getWidth("该文件夹名称已存在") / 2,
//$$                    this.height / 2 + 22, 0xFFFF5555);
//#endif
        }
    }

    /** 按最大像素宽度把文本拆成多行（最多 4 行，超出部分以 ... 结尾） */
    private java.util.List<String> wrapText(String text, int maxWidth) {
        java.util.List<String> lines = new java.util.ArrayList<>();
        if (text == null || text.isEmpty()) {
            lines.add("");
            return lines;
        }
        StringBuilder current = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '\n') {
                lines.add(current.toString());
                current.setLength(0);
                continue;
            }
            current.append(c);
            if (this.textRenderer.getWidth(current.toString()) > maxWidth && current.length() > 1) {
                current.setLength(current.length() - 1);
                lines.add(current.toString());
                current.setLength(0);
                current.append(c);
            }
        }
        lines.add(current.toString());
        if (lines.size() > 4) {
            java.util.List<String> trimmed = new java.util.ArrayList<>(lines.subList(0, 4));
            trimmed.set(3, trimmed.get(3) + "...");
            return trimmed;
        }
        return lines;
    }

    @Override
    public void removed() {
        super.removed();
        if (this.textField != null) {
//#if MC == 11904 || MC == 12001 || MC == 12101 || MC == 12104 || MC == 12108 || MC == 12110 || MC == 12111
            this.textField.setFocused(false);
//#elseif MC == 11701
//$$            this.setFocused(null);
//#endif
        }
    }
}
