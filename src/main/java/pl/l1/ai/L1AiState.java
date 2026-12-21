package pl.l1.ai;

public final class L1AiState {
    public enum Status { OFFLINE, WAITING_FOR_CONTROLLER, CONNECTED, ERROR }
    private static Status status = Status.OFFLINE;
    private static String detail = "Controller not connected";
    private L1AiState() {}
    public static Status getStatus() { return status; }
    public static String getDetail() { return detail; }
    public static void setStatus(Status next, String message) {
        status = next;
        detail = message;
    }
}
