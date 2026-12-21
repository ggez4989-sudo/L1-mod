#!/usr/bin/env python3
"""Small local CLI for the L1-AI Fabric mod controller API.

The script never handles Minecraft credentials. Start the mod API in-game,
then paste the local access token shown in the L1-AI control panel.
"""
import json
import urllib.error
import urllib.request

BASE = "http://127.0.0.1:38761"


def request(path, token, method="GET", payload=None):
    data = None if payload is None else json.dumps(payload).encode("utf-8")
    req = urllib.request.Request(
        BASE + path,
        data=data,
        method=method,
        headers={
            "Authorization": "Bearer " + token,
            "Content-Type": "application/json",
        },
    )
    try:
        with urllib.request.urlopen(req, timeout=3) as response:
            return json.loads(response.read().decode("utf-8"))
    except urllib.error.HTTPError as exc:
        try:
            detail = exc.read().decode("utf-8")
        except Exception:
            detail = str(exc)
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
        print("Commands: /status, /say TEXT, /forward TICKS, /stop, /quit")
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
                if line == "/status":
                    print(json.dumps(request("/status", token), indent=2))
                elif line.startswith("/say "):
                    print(request("/task", token, "POST", {
                        "action": "say", "message": line[5:],
                    }))
                elif line.startswith("/forward"):
                    parts = line.split()
                    ticks = int(parts[1]) if len(parts) > 1 else 20
                    print(request("/task", token, "POST", {
                        "action": "forward", "ticks": ticks,
                    }))
                elif line == "/stop":
                    print(request("/stop", token, "POST"))
                else:
                    print("Unknown command.")
            except (ValueError, RuntimeError) as exc:
                print("Error:", exc)


if __name__ == "__main__":
    main()
