# L1-AI

**L1-AI is designed to be a second Minecraft player running in its own game client.** It will have its own session, window, controls and saved memory; it will not take over the user's main character.

## Target platform

- Minecraft Java Edition 1.21.4
- Fabric Loader + Fabric API
- Java 21
- A separate, valid Minecraft account/session for the companion client

## Current prototype (0.1.0)

- Fabric client entrypoint
- Right Shift opens the L1-AI control panel
- L1-themed control panel with companion-name setting
- JSON configuration saved to config/l1-ai.json
- Initial status model and GitHub Actions build workflow

**Important:** the current buttons are prototype UI/state only. The separate-client launcher, controller network connection, AI provider, autonomous gameplay and persistent world memory are not implemented yet. The panel does not currently log a second player into a server.

## Architecture plan

- mod/ — in-game client integration, status and controls
- controller/ — separate process that owns the companion game session
- ai/ — planning, dialogue and decision making
- connection/ — authenticated local communication between the mod and controller
- memory/ — saved tasks, notes and known locations
- gui/ — L1 control interface

## Build

Use JDK 21 and Gradle 8.12:

    gradle build

The mod JAR is generated in build/libs/.

## Safety and server compatibility

Use the companion only in single-player/LAN worlds or servers where automated clients are explicitly allowed. L1-AI will use a separate valid Minecraft login and will not bypass Microsoft authentication, server access controls or anti-cheat systems.
