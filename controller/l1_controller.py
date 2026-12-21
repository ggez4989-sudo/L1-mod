#!/usr/bin/env python3
"""Local command-line controller for the L1-AI Fabric mod."""
import json
import urllib.error
import urllib.request

BASE = "http://127.0.0.1:38761"


def request(path, token, method="GET", payload=None):
    data = None if payload is None else json.dumps(payload).encode("utf-8")
    req = urllib.request.Request(
        BASE + path, data=data, method=method,
        headers={"Authorization": "Bearer " + token, "Content-Type": "application/json"},
    )
    try:
        with urllib.request.urlopen(req, timeout=3) as response:
            return json.loads(response.read().decode("utf-8"))
    except urllib.error.HTTPError as exc:
        detail = exc.read().decode("utf-8", errors="replace")
        raise RuntimeError(f"HTTP {exc.code}: {detail}") from exc
    except OSError as exc:
        raise RuntimeError(f"Cannot reach L1-AI at {BASE}: {exc}") from exc


def main():
    global BASE
    address = input("API address [http://127.0.0.1:38761]: ").strip()
    if address:
        BASE = address.rstrip("/")
    token = input("Access token (visible in the in-game panel): ").strip()
    if not token:
        print("Token is required.")
        return
    try:
        print("Connected:", request("/heartbeat", token, "POST"))
        print("Commands: /status, /say TEXT, /command COMMAND, /move DIRECTION [TICKS], /look YAW PITCH, /stop, /quit")
        while True:
            try:
                line = input("L1> ").strip()
            except (EOFError, KeyboardInterrupt):
                print()
                break
            if not line:
                continue
            if line == "/quit":
                break
            try:
                parts = line.split()
                if line == "/status":
                    print(json.dumps(request("/status", token), indent=2))
                elif parts[0] == "/say" and len(parts) > 1:
                    print(request("/task", token, "POST", {"action": "say", "message": line[5:]}))
                elif parts[0] == "/command" and len(parts) > 1:
                    command = line[len("/command"):].strip()
                    print(request("/task", token, "POST", {"action": "command", "command": command}))
                elif parts[0] == "/move" and len(parts) in (2, 3):
                    direction = parts[1].lower()
                    ticks = int(parts[2]) if len(parts) == 3 else 20
                    if direction not in {"forward", "back", "left", "right", "jump"}:
                        raise ValueError("Direction must be forward/back/left/right/jump.")
                    if not 1 <= ticks <= 100:
                        raise ValueError("Ticks must be from 1 to 100.")
                    print(request("/task", token, "POST", {
                        "action": "move", "direction": direction, "ticks": ticks,
                    }))
                elif parts[0] == "/look" and len(parts) == 3:
                    print(request("/task", token, "POST", {
                        "action": "look", "yaw": float(parts[1]), "pitch": float(parts[2]),
                    }))
                elif line == "/stop":
                    print(request("/stop", token, "POST"))
                else:
                    print("Unknown command or invalid arguments.")
            except (ValueError, RuntimeError) as exc:
                print("Error:", exc)

    except (RuntimeError, OSError) as exc:
        print("Connection error:", exc)


if __name__ == "__main__":
    main()
