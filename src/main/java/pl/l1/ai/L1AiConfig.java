package pl.l1.ai;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public final class L1AiConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("l1-ai.json");
    private static L1AiConfig instance = new L1AiConfig();

    public String companionName = "L1-AI";
    public String language = "pl";
    public boolean showStatusOverlay = true;
    public boolean allowAutomaticReconnect = false;

    private L1AiConfig() {}

    public static L1AiConfig get() { return instance; }

    public static void load() {
        try {
            if (Files.exists(FILE)) {
                L1AiConfig loaded = GSON.fromJson(Files.readString(FILE), L1AiConfig.class);
                if (loaded != null) instance = loaded;
            } else save();
        } catch (IOException | RuntimeException exception) {
            L1AiClient.LOGGER.error("Could not load L1-AI config; using defaults.", exception);
            instance = new L1AiConfig();
        }
    }

    public static void save() {
        try {
            Files.createDirectories(FILE.getParent());
            Files.writeString(FILE, GSON.toJson(instance));
        } catch (IOException exception) {
            L1AiClient.LOGGER.error("Could not save L1-AI config.", exception);
        }
    }
}
