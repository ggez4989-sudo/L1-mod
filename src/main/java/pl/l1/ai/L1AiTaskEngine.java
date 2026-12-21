package pl.l1.ai;

import com.google.gson.JsonObject;
import net.minecraft.client.MinecraftClient;

import java.util.concurrent.ConcurrentLinkedQueue;

public final class L1AiTaskEngine {
    private static final ConcurrentLinkedQueue<JsonObject> TASKS = new ConcurrentLinkedQueue<>();
    private static int forwardTicks = 0;

    private L1AiTaskEngine() {}

    public static boolean enqueue(JsonObject task) {
        if (task == null || !task.has("action") || !task.get("action").isJsonPrimitive()) return false;
        String action = task.get("action").getAsString();
        if (!action.equals("say") && !action.equals("forward") && !action.equals("stop")) return false;
        TASKS.offer(task.deepCopy());
        return true;
    }

    public static void stop() {
        TASKS.clear();
        forwardTicks = 0;
        MinecraftClient client = MinecraftClient.getInstance();
        if (client != null) {
            client.execute(() -> {
                if (client.options != null) {
                    client.options.forwardKey.setPressed(false);
                    client.options.jumpKey.setPressed(false);
                }
            });
        }
    }

    public static void tick(MinecraftClient client) {
        if (client.player == null || client.getNetworkHandler() == null) {
            forwardTicks = 0;
            return;
        }

        if (forwardTicks > 0) {
            client.options.forwardKey.setPressed(true);
            forwardTicks--;
            if (forwardTicks == 0) client.options.forwardKey.setPressed(false);
        }

        JsonObject task = TASKS.poll();
        if (task == null) return;

        String action = task.get("action").getAsString();
        switch (action) {
            case "say" -> {
                String message = task.has("message") ? task.get("message").getAsString() : "";
                if (!message.isBlank() && message.length() <= 256) {
                    client.getNetworkHandler().sendChatMessage(message);
                }
            }
            case "forward" -> {
                int ticks = task.has("ticks") ? task.get("ticks").getAsInt() : 20;
                forwardTicks = Math.max(1, Math.min(100, ticks));
                client.options.forwardKey.setPressed(true);
            }
            case "stop" -> stop();
            default -> { }
        }
    }

    public static int queuedTasks() { return TASKS.size(); }
    public static boolean isMoving() { return forwardTicks > 0; }
}
