package pl.l1.ai;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

public final class L1AiScreen extends Screen {
    private TextFieldWidget nameField;

    public L1AiScreen() { super(Text.literal("L1-AI - Centrum sterowania")); }

    @Override
    protected void init() {
        int left = (width - 340) / 2;
        int top = Math.max(12, (height - 246) / 2);
        nameField = new TextFieldWidget(textRenderer, left + 18, top + 67, 304, 20,
                Text.literal("Nazwa kompana"));
        nameField.setMaxLength(24);
        nameField.setText(L1AiConfig.get().companionName);
        addDrawableChild(nameField);

        addDrawableChild(ButtonWidget.builder(Text.literal("Zapisz ustawienia"), button -> {
            String name = nameField.getText().trim();
            L1AiConfig.get().companionName = name.isEmpty() ? "L1-AI" : name;
            L1AiConfig.save();
            L1AiState.setStatus(L1AiState.getStatus(), "Settings saved");
        }).dimensions(left + 18, top + 96, 145, 20).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Uruchom API"), button ->
                L1AiControllerServer.start())
                .dimensions(left + 177, top + 96, 145, 20).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Zatrzymaj API"), button ->
                L1AiControllerServer.stop())
                .dimensions(left + 18, top + 122, 145, 20).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Gotowe"), button -> close())
                .dimensions(left + 177, top + 122, 145, 20).build());
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context, mouseX, mouseY, delta);
        int left = (width - 340) / 2;
        int top = Math.max(12, (height - 246) / 2);
        context.fill(left, top, left + 340, top + 246, 0xF0101426);
        context.fill(left, top, left + 340, top + 3, 0xFF35C9FF);
        context.drawCenteredTextWithShadow(textRenderer, Text.literal("L1-AI  /  CENTRUM STEROWANIA"),
                width / 2, top + 13, 0xFF67DFFF);
        context.drawTextWithShadow(textRenderer, Text.literal("Nazwa kompana"),
                left + 18, top + 52, 0xFFFFFFFF);
        context.drawTextWithShadow(textRenderer, Text.literal("API: " +
                (L1AiControllerServer.isRunning() ? "DZIAŁA" : "WYŁĄCZONE")),
                left + 18, top + 153, L1AiControllerServer.isRunning() ? 0xFF70E6A1 : 0xFFFF9A9A);
        context.drawTextWithShadow(textRenderer, Text.literal("Status: " + L1AiState.getStatus()),
                left + 18, top + 168, 0xFFB8C7E8);
        context.drawTextWithShadow(textRenderer, Text.literal(L1AiState.getDetail()),
                left + 18, top + 182, 0xFF8F9BB8);
        context.drawTextWithShadow(textRenderer, Text.literal("Adres kontrolera"),
                left + 18, top + 202, 0xFFFFFFFF);
        context.drawTextWithShadow(textRenderer, Text.literal("http://127.0.0.1:" +
                L1AiConfig.get().controllerPort), left + 130, top + 202, 0xFF67DFFF);
        context.drawTextWithShadow(textRenderer, Text.literal("Token dostępu: " +
                L1AiConfig.get().controllerToken), left + 18, top + 218, 0xFFFFD580);
        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public boolean shouldPause() { return false; }
}
