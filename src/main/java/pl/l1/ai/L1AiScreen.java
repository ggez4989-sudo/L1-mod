package pl.l1.ai;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

public final class L1AiScreen extends Screen {
    private TextFieldWidget nameField;
    private long openedAt;
    private float pulse;

    public L1AiScreen() { super(Text.literal("L1-AI - Centrum sterowania")); }

    @Override
    protected void init() {
        openedAt = System.currentTimeMillis();
        int left = (width - 360) / 2;
        int top = Math.max(12, (height - 260) / 2);
        nameField = new TextFieldWidget(textRenderer, left + 20, top + 76, 320, 22,
                Text.literal("Nazwa kompana"));
        nameField.setMaxLength(24);
        nameField.setText(L1AiConfig.get().companionName);
        addDrawableChild(nameField);

        addDrawableChild(ButtonWidget.builder(Text.literal("Zapisz ustawienia"), button -> {
            String name = nameField.getText().trim();
            L1AiConfig.get().companionName = name.isEmpty() ? "L1-AI" : name;
            L1AiConfig.save();
            L1AiState.setStatus(L1AiState.getStatus(), "Ustawienia zapisane");
        }).dimensions(left + 20, top + 111, 155, 22).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Uruchom API"), button ->
                L1AiControllerServer.start())
                .dimensions(left + 185, top + 111, 155, 22).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Zatrzymaj API"), button ->
                L1AiControllerServer.stop())
                .dimensions(left + 20, top + 140, 155, 22).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Gotowe"), button -> close())
                .dimensions(left + 185, top + 140, 155, 22).build());
    }

    private float easeOutCubic(float value) {
        float inverse = 1.0F - value;
        return 1.0F - inverse * inverse * inverse;
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context, mouseX, mouseY, delta);

        float elapsed = (System.currentTimeMillis() - openedAt) / 420.0F;
        float entrance = easeOutCubic(Math.max(0.0F, Math.min(1.0F, elapsed)));
        pulse += delta * 0.045F;
        float glow = 0.5F + 0.5F * (float) Math.sin(pulse);

        int panelWidth = 360;
        int panelHeight = 260;
        int left = (width - panelWidth) / 2;
        int top = Math.max(12, (height - panelHeight) / 2);
        int alpha = Math.round(entrance * 255.0F);

        // Subtle animated ambient light behind the panel.
        int glowAlpha = Math.round((18.0F + glow * 20.0F) * entrance);
        context.fill(left - 5, top - 5, left + panelWidth + 5, top + panelHeight + 5,
                (glowAlpha << 24) | 0x0035C9FF);

        context.fill(left, top, left + panelWidth, top + panelHeight,
                (alpha << 24) | 0x00101426);
        context.fill(left, top, left + panelWidth, top + 3,
                (alpha << 24) | 0x0035C9FF);
        context.fill(left, top + 3, left + panelWidth, top + 4,
                (Math.round(glow * alpha) << 24) | 0x0067DFFF);

        // Moving accent segments give the header a restrained loading-light effect.
        int segmentWidth = 46;
        int travel = panelWidth + segmentWidth;
        int segmentX = left - segmentWidth + (int) ((System.currentTimeMillis() / 12L) % travel);
        context.fill(segmentX, top, segmentX + segmentWidth, top + 3,
                (alpha << 24) | 0x00FFFFFF);

        int textAlpha = Math.round(entrance * 255.0F);
        context.drawCenteredTextWithShadow(textRenderer,
                Text.literal("L1-AI  /  CENTRUM STEROWANIA"),
                width / 2, top + 18, (textAlpha << 24) | 0x0067DFFF);

        context.drawTextWithShadow(textRenderer, Text.literal("Nazwa kompana"),
                left + 20, top + 60, (textAlpha << 24) | 0x00FFFFFF);

        boolean running = L1AiControllerServer.isRunning();
        int statusColor = running ? 0xFF70E6A1 : 0xFFFF9A9A;
        int dotColor = running ? 0xFF70E6A1 : 0xFFFF7777;
        int dotSize = running ? 5 + Math.round(glow * 2.0F) : 5;
        context.fill(left + 20, top + 179, left + 20 + dotSize, top + 179 + dotSize, dotColor);
        context.drawTextWithShadow(textRenderer,
                Text.literal("API: " + (running ? "DZIAŁA" : "WYŁĄCZONE")),
                left + 34, top + 177, statusColor);
        context.drawTextWithShadow(textRenderer, Text.literal("Status: " + L1AiState.getStatus()),
                left + 20, top + 195, (textAlpha << 24) | 0x00B8C7E8);
        context.drawTextWithShadow(textRenderer, Text.literal(L1AiState.getDetail()),
                left + 20, top + 210, (textAlpha << 24) | 0x008F9BB8);

        context.drawTextWithShadow(textRenderer, Text.literal("Adres kontrolera"),
                left + 20, top + 232, (textAlpha << 24) | 0x00FFFFFF);
        context.drawTextWithShadow(textRenderer,
                Text.literal("http://127.0.0.1:" + L1AiConfig.get().controllerPort),
                left + 132, top + 232, (textAlpha << 24) | 0x0067DFFF);
        context.drawTextWithShadow(textRenderer,
                Text.literal("Token dostępu: " + L1AiConfig.get().controllerToken),
                left + 20, top + 248, (textAlpha << 24) | 0x00FFD580);

        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public boolean shouldPause() { return false; }
}
