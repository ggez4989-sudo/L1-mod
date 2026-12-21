package pl.l1.ai;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class L1AiClient implements ClientModInitializer {
    public static final String MOD_ID = "l1ai";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
    private static KeyBinding openPanelKey;

    @Override
    public void onInitializeClient() {
        L1AiConfig.load();
        openPanelKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.l1ai.open_panel", InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_SHIFT, KeyBinding.MISC_CATEGORY));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openPanelKey.wasPressed()) {
                if (client.currentScreen == null) client.setScreen(new L1AiScreen());
            }
            L1AiState.updateGameState(client.player != null && client.getNetworkHandler() != null);
            L1AiTaskEngine.tick(client);
        });
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> {
            L1AiControllerServer.stop();
            L1AiTaskEngine.stop();
        });
        LOGGER.info("L1-AI initialized. Press Right Shift to open the control center.");
    }
}