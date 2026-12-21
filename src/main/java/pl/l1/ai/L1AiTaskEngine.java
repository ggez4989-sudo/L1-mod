package pl.l1.ai;

import com.google.gson.JsonObject;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;

import java.util.concurrent.ConcurrentLinkedQueue;

public final class L1AiTaskEngine {
    private static final ConcurrentLinkedQueue<JsonObject> TASKS = new ConcurrentLinkedQueue<>();
    private static int movementTicks = 0;
    private static KeyBinding activeMovementKey;
    private static boolean looking;
    private static float targetYaw;
    private static float targetPitch;

    private L1AiTaskEngine() {}

    public static boolean enqueue(JsonObject task) {
        if (task == null || !task.has("action") || !task.get("action").isJsonPrimitive()) return false;
        String action = task.get("action").getAsString();
        if (!action.equals("say") && !action.equals("move") && !action.equals("look") && !action.equals("stop")) {
            return false;
        }
        TASKS.offer(task.deepCopy());
        return true;
    }

    public static void stop() {
        TASKS.clear();
        movementTicks = 0;
        looking = false;
        MinecraftClient client = MinecraftClient.getInstance();
        if (client != null) {
            client.execute(() -> releaseMovement(client));
        }
    }

    private static void releaseMovement(MinecraftClient client) {
        if (activeMovementKey != null) activeMovementKey.setPressed(false);
        activeMovementKey = null;
        if (client.options != null) {
            client.options.forwardKey.setPressed(false);
            client.options.backKey.setPressed(false);
            client.options.leftKey.setPressed(false);
            client.options.rightKey.setPressed(false);
            client.options.jumpKey.setPressed(false);
        }
    }

    public static void tick(MinecraftClient client) {
        if (client.player == null || client.getNetworkHandler() == null) {
            movementTicks = 0;
            looking = false;
            releaseMovement(client);
            return;
        }

        if (looking) {
            float yawDifference = wrapDegrees(targetYaw - client.player.getYaw());
            float pitchDifference = targetPitch - client.player.getPitch();
            if (Math.abs(yawDifference) < 0.25F && Math.abs(pitchDifference) < 0.25F) {
                client.player.setYaw(targetYaw);
                client.player.setPitch(targetPitch);
                looking = false;
            } else {
                // Tick-based easing prevents abrupt camera snaps.
                client.player.setYaw(client.player.getYaw() + yawDifference * 0.22F);
                client.player.setPitch(client.player.getPitch() + pitchDifference * 0.22F);
            }
        }

        if (movementTicks > 0) {
            movementTicks--;
            if (movementTicks == 0) releaseMovement(client);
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
            case "move" -> {
                String direction = task.has("direction") ? task.get("direction").getAsString() : "forward";
                KeyBinding key = switch (direction) {
                    case "forward" -> client.options.forwardKey;
                    case "back" -> client.options.backKey;
                    case "left" -> client.options.leftKey;
                    case "right" -> client.options.rightKey;
                    case "jump" -> client.options.jumpKey;
                    default -> null;
                };
                if (key != null) {
                    releaseMovement(client);
                    int ticks = task.has("ticks") ? task.get("ticks").getAsInt() : 20;
                    movementTicks = Math.max(1, Math.min(100, ticks));
                    activeMovementKey = key;
                    activeMovementKey.setPressed(true);
                }
            }
            case "look" -> {
                targetYaw = task.has("yaw") ? task.get("yaw").getAsFloat() : client.player.getYaw();
                targetPitch = task.has("pitch") ? task.get("pitch").getAsFloat() : client.player.getPitch();
                targetPitch = Math.max(-90.0F, Math.min(90.0F, targetPitch));
                looking = true;
            }
            case "stop" -> stop();
            default -> { }
        }
    }

    private static float wrapDegrees(float degrees) {
        degrees %= 360.0F;
        if (degrees >= 180.0F) degrees -= 360.0F;
        if (degrees < -180.0F) degrees += 360.0F;
        return degrees;
    }

    public static int queuedTasks() { return TASKS.size(); }
    public static boolean isMoving() { return movementTicks > 0; }
}
