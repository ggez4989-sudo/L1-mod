# L1-AI

L1-AI is a Minecraft Java companion that runs as a **separate Minecraft client and player**. It is not an entity spawned inside your own client and it does not take control of your main character.

## Initial target

- Minecraft Java Edition 1.21.4
- Fabric Loader
- Java 21
- A separate, legitimate Minecraft account/session for the AI player
- Runs in its own game window and connects to the same world/server as you

## Planned architecture

- `mod/`: Fabric client integration, in-game status and controls
- `ai/`: decision-making and task planning
- `connection/`: communication between the mod and the AI controller
- `memory/`: saved tasks, notes and known locations
- `gui/`: L1-themed control panel

## First milestone

Create a buildable Fabric client mod foundation. The next milestones are a connection layer, a visible status screen, then safe basic companion actions in a private test world.

> Use the bot only in worlds/servers where automated clients are allowed. The bot needs its own valid Minecraft login; this project will not bypass Microsoft authentication.
