package pl.l1.ai;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

public final class L1AiScreen extends Screen {
    private TextFieldWidget nameField;

    public L1AiScreen() { super(Text.literal("L1-AI Control Center")); }

    @Override
    protected void init() {
        int left = (width - 300) / 2;
        int top = Math.max(28, (height - 210) / 2);
        nameField = new TextFieldWidget(textRenderer, left + 18, top + 78, 264, 20,
                Text.literal("Companion name"));
        nameField.setMaxLength(24);
        nameField.setText(L1AiConfig.get().companionName);
        addDrawableChild(nameField);

        addDrawableChild(ButtonWidget.builder(Text.literal("Save settings"), button -> {
            String name = nameField.getText().trim();
            L1AiConfig.get().companionName = name.isEmpty() ? "L1-AI" : name;
            L1AiConfig.save();
            L1AiState.setStatus(L1AiState.getStatus(), "Settings saved");
        }).dimensions(left + 18, top + 108, 128, 20).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Start controller"), button ->
                L1AiState.setStatus(L1AiState.Status.WAITING_FOR_CONTROLLER,
                        "Waiting for separate L1-AI controller"))
                .dimensions(left + 154, top + 108, 128, 20).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Stop"), button ->
                L1AiState.setStatus(L1AiState.Status.OFFLINE, "Controller stopped"))
                .dimensions(left + 18, top + 134, 128, 20).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Done"), button -> close())
                .dimensions(left + 154, top + 134, 128, 20).build());
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context, mouseX, mouseY, delta);
        int left = (width - 300) / 2;
        int top = Math.max(28, (height - 210) / 2);
        context.fill(left, top, left + 300, top + 190, 0xEE101426);
        context.fill(left, top, left + 300, top + 3, 0xFF35C9FF);
        context.drawCenteredTextWithShadow(textRenderer, Text.literal("L1-AI  /  CONTROL CENTER"),
                width / 2, top + 14, 0xFF67DFFF);
        context.drawTextWithShadow(textRenderer, Text.literal("Companion name"),
                left + 18, top + 62, 0xFFFFFFFF);
        context.drawTextWithShadow(textRenderer, Text.literal("Status: " + L1AiState.getStatus()),
                left + 18, top + 163, 0xFFB8C7E8);
        context.drawTextWithShadow(textRenderer, Text.literal(L1AiState.getDetail()),
                left + 18, top + 177, 0xFF8F9BB8);
        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public boolean shouldPause() { return false; }
}
