# L1-AI

L1-AI is a Fabric client mod for a Minecraft companion that is intended to run in a **separate Minecraft game window as a second player**. It does not take control of the user's main character.

## Target platform

- Minecraft Java Edition 1.21.4
- Fabric Loader + Fabric API
- Java 21
- A separate, valid Minecraft account/session for the companion client

## Implemented in prototype 0.2.0

- Right Shift opens the L1-AI control center.
- L1-themed in-game panel with companion name and controller status.
- JSON settings in `config/l1-ai.json`.
- Authenticated local HTTP API bound to loopback only (`127.0.0.1`).
- Random access token generated locally and stored in the config.
- Task queue processed on the Minecraft client tick.
- Supported tasks: send chat, execute a validated Minecraft command, move forward/back/left/right, jump for a bounded number of ticks, adjust camera yaw/pitch, and stop queued movement/tasks.
- Python CLI controller in `controller/l1_controller.py`.
- GitHub Actions build for Java 21.

## Setup

1. Install Fabric for Minecraft 1.21.4 and put the built `l1-ai` JAR in the instance's `mods` folder.
2. Start the game, enter a single-player/LAN world or a server where companion clients are explicitly allowed.
3. Press **Right Shift** and click **Start API**.
4. The panel displays the local API address and a private access token.
5. Run the controller on the same computer:

   ```bash
   python controller/l1_controller.py
   ```

6. Paste the token into the controller. Available CLI commands:

   - `/status`
   - `/say Hello`
   - `/command server survival` (sends `/server survival` if the server provides that command)
   - `/move forward 20` (also `back`, `left`, `right`, `jump`; 1–100 ticks)\n   - `/look 90 0` (yaw and pitch)
   - `/stop`
   - `/quit`

The API accepts authenticated requests:

- `GET /status`
- `POST /heartbeat`
- `POST /task` with JSON such as `{"action":"say","message":"Hello"}`, `{"action":"command","command":"server survival"}`, `{"action":"move","direction":"forward","ticks":20}`, or `{"action":"look","yaw":90,"pitch":0}`
- `POST /stop`

All requests require `Authorization: Bearer YOUR_TOKEN`. The API listens only on the local computer; it is not exposed to the LAN or internet.

## What is not implemented yet

This is an early working control prototype, **not a finished autonomous AI companion**. It does not yet:
- launch a second Minecraft process or authenticate a second account;
- make the companion join a world/server automatically;
- understand natural-language goals or connect to an AI model;
- navigate, mine, fight, gather resources, craft, build, or explore autonomously;
- keep long-term world/task memory or follow the player intelligently.

The second game instance must currently be launched and logged in separately. The Python CLI is a basic manual controller, not an AI brain. These limits are stated explicitly rather than presenting placeholder features as complete.

## Build

Use JDK 21 and Gradle 8.12:

    gradle build

The mod JAR is generated in `build/libs/`. GitHub Actions also builds the JAR on every push and uploads it as an artifact.

## Safety and server compatibility

Use the companion only in single-player/LAN worlds or servers where automated clients are explicitly allowed. L1-AI uses a separate valid Minecraft login and does not bypass Microsoft authentication, server access controls, or anti-cheat systems. Never share the generated controller token publicly.


## Desktop AI assistant (internet chat + mod monitor)

A separate GUI application is available in `desktop-ai/`. It provides a Polish AI chat with live web search, optional push-to-talk voice input with spoken replies, and checks every few seconds whether the local L1-AI mod API is responding.

1. Start Minecraft, open the mod panel with Right Shift, and click **Uruchom API**.
2. Optional voice setup: run `python -m pip install -r desktop-ai/requirements-voice.txt`.
3. Start `desktop-ai/start_windows.bat` on Windows (or run `python desktop-ai/l1_ai_desktop.py`).
4. Paste the mod access token and your own OpenAI API key into the desktop app, then save settings.
5. Chat with L1-AI in the desktop window. Voice mode records only after clicking **VOICE**; recognized Minecraft commands are shown for confirmation before sending. The status indicator reports whether the mod is online.

The desktop app requires an OpenAI API key and internet access. API use may incur charges. Keys and the mod token are stored locally in the user's home folder, not in this repository. See [desktop-ai/README.md](desktop-ai/README.md) for details.
