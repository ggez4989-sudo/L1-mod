package pl.l1.ai;

public final class L1AiState {
    public enum Status { OFFLINE, WAITING_FOR_CONTROLLER, CONNECTED, ERROR }
    private static volatile Status status = Status.OFFLINE;
    private static volatile String detail = "Controller API stopped";
    private static volatile boolean inGame;
    private static volatile long lastControllerContact;

    private L1AiState() {}

    public static Status getStatus() { return status; }
    public static String getDetail() { return detail; }
    public static boolean isInGame() { return inGame; }
    public static long getLastControllerContact() { return lastControllerContact; }

    public static void updateGameState(boolean active) { inGame = active; }

    public static void controllerHeartbeat() {
        lastControllerContact = System.currentTimeMillis();
        if (status != Status.ERROR && status != Status.OFFLINE) {
            status = Status.CONNECTED;
            detail = "Controller connected";
        }
    }

    public static void setStatus(Status next, String message) {
        status = next;
        detail = message == null ? "" : message;
    }
}