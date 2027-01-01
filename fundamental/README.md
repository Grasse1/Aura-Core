# Aura Fundamental 1.0.1

Install auracore-1.0.0.jar and aurafundamental-1.0.1.jar in the mods folder on each client and server. Use Minecraft 1.20.1, Forge 47.2.0 and Java 17. Start with a fresh test world. Older Aura Powers builds own overlapping controls and progression.

## Meditation animation

Press M on level ground. In third person the player settles into a seated position over 12 ticks and breathes on a four-second cycle. The HUD shows a breathing pulse in first person. Other players within 64 blocks can see the pose. Moving, taking damage or pressing M again ends it. Camera height and collision remain unchanged. All players and the server must use Fundamental 1.0.1 due to the new pose packet format. Core stays at 1.0.0.

## First lesson

Press K for your practice panel. Toggle G and move more than a block between one-second checks. Each active second of movement earns 5 XP. Every 100 XP gives one Control level. At zero energy your techniques stop. Press M and stand still to recover 10 aura per second. Movement or damage interrupts meditation. Passive recovery gives 2 per second.

| Key | Technique |
| --- | --- |
| G | Flow. Switch to third person to see your own aura. |
| M | Meditation. Ends sustained techniques. |
| K | Toggle the principles panel. |
| H | Sensing, starting at Control 10. Sneak while sensing to focus. |
| J | Concealment, starting at Control 10. Suppresses flow. |
| B | Burst. Spend 25 aura to push visible non-allied targets within five blocks. Breaks concealment. Five-second cooldown. |
| V | Transfer up to 15 aura to a visible player you face within five blocks. |

## Reading the field

Forward is up in focus view. Distance is compressed to keep nearby signals separate. The white caret marks you. A large violet presence signals greater relative strength. Green marks peers and blue marks weaker signatures. Outside focus, look for rising wisps and the direction and distance of a stronger presence.

Moving with sensing or concealment active trains each independently. Each sustained technique costs one aura per second. Every 120 active movement seconds grants a rank, up to rank 5. Sensing scans 25 blocks per rank, capped at 48 traces and limited by client entity tracking. Concealment hides you from equal or lower sensing ranks. It does not make your body invisible.

Basic sensing warns of danger within eight blocks. Rank 2 identifies incoming projectiles within sixteen. Warnings estimate the next twelve ticks of straight-line motion. Walls, gravity and sudden turns can affect accuracy. You still have to dodge.

Control is local to this addon. Player pressure uses Control and active flow, while mob pressure uses maximum health. These are initial balancing choices. No elemental powers or permanent affinities are assigned.

## Development

From the repository root on Windows, run these separately.

```bat
gradlew.bat -p fundamental -PfundamentalTests runGameTestServer
gradlew.bat -p fundamental clean build
```

Install the production jar from fundamental/build/libs alongside Core. The Core source set uses the parent project for compilation and development runs. The production jar excludes both Core classes and GameTests.

For a client check, compare signatures at close range and past 20 blocks. Try an approaching arrow and a near miss. With a second player, compare equal and unequal concealment ranks, share energy into a nearly full pool and check that bursting reveals the sender.
