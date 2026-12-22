package pl.l1.ai;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

public final class L1AiScreen extends Screen {
    private TextFieldWidget nameField;
    private TextFieldWidget tokenField;
    private long openedAt;
    private float animationTime;
    private boolean revealToken;

    private static final int PANEL_WIDTH = 360;
    private static final int PANEL_HEIGHT = 330;
    private static final int CYAN = 0xFF35C9FF;
    private static final int WHITE = 0xFFF2F7FF;

    public L1AiScreen() {
        super(Text.literal("L1-AI - Centrum sterowania"));
    }

    @Override
    protected void init() {
        openedAt = System.currentTimeMillis();
        int left = (width - PANEL_WIDTH) / 2;
        int top = Math.max(12, (height - PANEL_HEIGHT) / 2);

        nameField = new TextFieldWidget(textRenderer, left + 20, top + 76, 320, 22,
                Text.literal("Nazwa kompana"));
        nameField.setMaxLength(24);
        nameField.setText(L1AiConfig.get().companionName);
        addDrawableChild(nameField);

        tokenField = new TextFieldWidget(textRenderer, left + 20, top + 270, 320, 20,
                Text.literal("Token API"));
        tokenField.setMaxLength(64);
        tokenField.setEditable(false);
        tokenField.setVisible(false);
        tokenField.setText(L1AiConfig.get().controllerToken);
        addDrawableChild(tokenField);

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

        addDrawableChild(ButtonWidget.builder(Text.literal("Pokaż / ukryj token API"), button -> {
            revealToken = !revealToken;
            tokenField.setText(L1AiConfig.get().controllerToken);
            tokenField.setVisible(revealToken);
            if (revealToken) tokenField.setFocused(true);
        }).dimensions(left + 20, top + 168, 320, 20).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Kopiuj token"), button ->
                client.keyboard.setClipboard(L1AiConfig.get().controllerToken))
                .dimensions(left + 20, top + 296, 155, 20).build());
    }

    private float easeOutCubic(float value) {
        float inverse = 1.0F - value;
        return 1.0F - inverse * inverse * inverse;
    }

    private int withAlpha(int color, float alpha) {
        int a = Math.max(0, Math.min(255, Math.round(alpha * 255.0F)));
        return (a << 24) | (color & 0x00FFFFFF);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context, mouseX, mouseY, delta);

        animationTime += Math.max(0.0F, delta) / 20.0F;
        float elapsed = (System.currentTimeMillis() - openedAt) / 520.0F;
        float entrance = easeOutCubic(Math.max(0.0F, Math.min(1.0F, elapsed)));
        float pulse = 0.5F + 0.5F * (float) Math.sin(animationTime * 3.2F);
        float slowPulse = 0.5F + 0.5F * (float) Math.sin(animationTime * 1.35F);

        int left = (width - PANEL_WIDTH) / 2;
        int top = Math.max(12, (height - PANEL_HEIGHT) / 2);

        // Soft ambient frame and layered panel.
        context.fill(left - 4, top - 4, left + PANEL_WIDTH + 4, top + PANEL_HEIGHT + 4,
                withAlpha(0x173A72, entrance * (0.45F + pulse * 0.18F)));
        context.fill(left, top, left + PANEL_WIDTH, top + PANEL_HEIGHT,
                withAlpha(0x101426, entrance));
        context.fill(left, top, left + PANEL_WIDTH, top + 2, withAlpha(CYAN, entrance));
        context.fill(left, top + 2, left + PANEL_WIDTH, top + 3,
                withAlpha(0x67DFFF, entrance * (0.35F + pulse * 0.65F)));

        // Animated light sweep along the top edge.
        int sweepWidth = 54;
        int sweepRange = PANEL_WIDTH + sweepWidth;
        int sweepX = left - sweepWidth
                + (int) ((animationTime * 115.0F) % sweepRange);
        context.fill(sweepX, top, sweepX + sweepWidth, top + 2,
                withAlpha(0xFFFFFF, entrance * 0.78F));

        // Subtle animated scan line inside the panel.
        int scanY = top + 30 + (int) ((animationTime * 24.0F) % 205.0F);
        context.fill(left + 1, scanY, left + PANEL_WIDTH - 1, scanY + 1,
                withAlpha(0x35C9FF, entrance * 0.10F));

        int textAlpha = Math.round(entrance * 255.0F);
        context.drawCenteredTextWithShadow(textRenderer,
                Text.literal("L1-AI  /  CENTRUM STEROWANIA"),
                width / 2, top + 18, withAlpha(0x67DFFF, entrance));

        context.drawTextWithShadow(textRenderer, Text.literal("Nazwa kompana"),
                left + 20, top + 60, withAlpha(WHITE, entrance));

        boolean running = L1AiControllerServer.isRunning();
        int statusColor = running ? 0xFF70E6A1 : 0xFFFF9A9A;
        int dotColor = running ? 0xFF70E6A1 : 0xFFFF7777;
        int dotSize = running ? 5 + Math.round(pulse * 2.0F) : 5;
        context.fill(left + 20, top + 198, left + 20 + dotSize, top + 198 + dotSize,
                withAlpha(dotColor, entrance));
        context.drawTextWithShadow(textRenderer,
                Text.literal("API: " + (running ? "DZIAŁA" : "WYŁĄCZONE")),
                left + 34, top + 196, withAlpha(statusColor, entrance));

        // Animated status meter.
        int meterLeft = left + 20;
        int meterTop = top + 209;
        context.fill(meterLeft, meterTop, meterLeft + 320, meterTop + 2,
                withAlpha(0x34415D, entrance));
        int meterWidth = running ? 320 : Math.round(70.0F + slowPulse * 38.0F);
        context.fill(meterLeft, meterTop, meterLeft + meterWidth, meterTop + 2,
                withAlpha(running ? 0x70E6A1 : 0x66809F, entrance));

        context.drawTextWithShadow(textRenderer, Text.literal("Status: " + L1AiState.getStatus()),
                left + 20, top + 218, withAlpha(0xB8C7E8, entrance));
        context.drawTextWithShadow(textRenderer, Text.literal(L1AiState.getDetail()),
                left + 20, top + 233, withAlpha(0x8F9BB8, entrance));

        context.drawTextWithShadow(textRenderer, Text.literal("Adres kontrolera"),
                left + 20, top + 251, withAlpha(WHITE, entrance));
        context.drawTextWithShadow(textRenderer,
                Text.literal("http://127.0.0.1:" + L1AiConfig.get().controllerPort),
                left + 132, top + 251, withAlpha(0x67DFFF, entrance));

        context.drawTextWithShadow(textRenderer, Text.literal("Token API"),
                left + 20, top + 257, withAlpha(0xFFD580, entrance));

        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
