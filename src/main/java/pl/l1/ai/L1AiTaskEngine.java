package pl.l1.ai;

import com.google.gson.JsonObject;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicInteger;

public final class L1AiTaskEngine {
    private static final int MAX_QUEUE_SIZE = 64;
    private static final ConcurrentLinkedQueue<JsonObject> TASKS = new ConcurrentLinkedQueue<>();
    private static final AtomicInteger QUEUE_SIZE = new AtomicInteger();
    private static volatile int movementTicks;
    private static volatile boolean looking;
    private static KeyBinding activeMovementKey;
    private static float targetYaw;
    private static float targetPitch;

    private L1AiTaskEngine() {}

    public static boolean enqueue(JsonObject task) {
        if (task == null || !task.has("action") || !task.get("action").isJsonPrimitive()) return false;
        String action;
        try { action = task.get("action").getAsString(); }
        catch (RuntimeException exception) { return false; }
        if (!action.equals("say") && !action.equals("move") && !action.equals("look") && !action.equals("command") && !action.equals("stop")) return false;

        JsonObject safe = task.deepCopy();
        try {
            switch (action) {
                case "say" -> {
                    if (!safe.has("message") || !safe.get("message").isJsonPrimitive()) return false;
                    String message = safe.get("message").getAsString();
                    if (message.isBlank() || message.length() > 256 || message.indexOf('\n') >= 0 || message.indexOf('\r') >= 0) return false;
                }
                case "move" -> {
                    String direction = safe.has("direction") ? safe.get("direction").getAsString() : "forward";
                    if (!direction.equals("forward") && !direction.equals("back") && !direction.equals("left")
                            && !direction.equals("right") && !direction.equals("jump")) return false;
                    int ticks = safe.has("ticks") ? safe.get("ticks").getAsInt() : 20;
                    if (ticks < 1 || ticks > 100) return false;
                }
                case "look" -> {
                    float yaw = safe.has("yaw") ? safe.get("yaw").getAsFloat() : 0.0F;
                    float pitch = safe.has("pitch") ? safe.get("pitch").getAsFloat() : 0.0F;
                    if (!Float.isFinite(yaw) || !Float.isFinite(pitch) || Math.abs(yaw) > 36000.0F || Math.abs(pitch) > 90.0F) return false;
                }
                case "command" -> {
                    if (!safe.has("command") || !safe.get("command").isJsonPrimitive()) return false;
                    String command = safe.get("command").getAsString().trim();
                    if (command.startsWith("/")) command = command.substring(1);
                    if (command.isBlank() || command.length() > 256 || command.indexOf('\n') >= 0
                            || command.indexOf('\r') >= 0 || command.chars().anyMatch(Character::isISOControl)) return false;
                    safe.addProperty("command", command);
                }
                default -> { }
            }
        } catch (RuntimeException exception) { return false; }

        if (action.equals("stop")) { stop(); return true; }
        if (QUEUE_SIZE.incrementAndGet() > MAX_QUEUE_SIZE) {
            QUEUE_SIZE.decrementAndGet();
            return false;
        }
        TASKS.offer(safe);
        return true;
    }

    public static void stop() {
        TASKS.clear();
        QUEUE_SIZE.set(0);
        movementTicks = 0;
        looking = false;
        MinecraftClient client = MinecraftClient.getInstance();
        if (client != null) client.execute(() -> releaseMovement(client));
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
            if (Math.abs(yawDifference) < 0.18F && Math.abs(pitchDifference) < 0.18F) {
                client.player.setYaw(targetYaw);
                client.player.setPitch(targetPitch);
                looking = false;
            } else {
                client.player.setYaw(client.player.getYaw() + yawDifference * 0.18F);
                client.player.setPitch(client.player.getPitch() + pitchDifference * 0.18F);
            }
        }
        if (movementTicks > 0 && --movementTicks == 0) releaseMovement(client);

        JsonObject task = TASKS.poll();
        if (task == null) return;
        QUEUE_SIZE.updateAndGet(value -> Math.max(0, value - 1));
        String action = task.get("action").getAsString();
        switch (action) {
            case "say" -> client.getNetworkHandler().sendChatMessage(task.get("message").getAsString());
            case "command" -> client.getNetworkHandler().sendChatCommand(task.get("command").getAsString());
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
                    movementTicks = task.has("ticks") ? task.get("ticks").getAsInt() : 20;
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

    public static int queuedTasks() { return QUEUE_SIZE.get(); }
    public static boolean isMoving() { return movementTicks > 0; }
}