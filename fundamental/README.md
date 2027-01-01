# Aura Fundamental 1.6.0

Install auracore-1.5.0.jar and aurafundamental-1.6.0.jar in the mods folder on each client and server. Use Minecraft 1.20.1, Forge 47.2.0 and Java 17. Start with a fresh test world. Older Aura Powers builds own overlapping controls and progression.

## 1.6.0 upgrade

Back up your world. Replace the old Fundamental jar on both sides. Keep one copy of Core 1.5.0. Previously spent Durability and Vitality points are added together under Endurance. Existing path decisions are retained without back charges. They count toward the limit and the next price. Existing players above the new limit keep their choices. The six default purchase prices are 25, 40, 55, 70, 85 and 100 points. Only one permanent choice is allowed per technique.

Press G for Aura Flow. Each point of Strength grants 0.5% melee damage and 0.02% mining speed. Each Speed point grants 0.15% movement speed. With Flow off, the melee and movement bonuses stop at 30% and 10% respectively. With Flow on, all invested points count even without a specialization. Endurance gives 0.5% maximum HP and 0.5% existing armor toughness per point in either mode. Above 100 invested points, gains diminish for each of these bonuses except mining. Minecraft attribute limits still apply.

The new defaults apply to existing worlds through new server config keys. To carry forward custom balance settings, copy the desired values into balancedDamagePercentPerPoint, balancedSpeedPercentPerPoint, balancedHealthPercentPerPoint and balancedToughnessPercentPerPoint. The two caps use baseDamageCapPercent and baseSpeedCapPercent. Save a copy of your previous config before launching.

## Awakening

Install the companion aurapowers-1.6.0.jar on both sides for passive powers. Remove older Aura Powers jars. This standalone companion replaces the legacy gameplay implementation and only provides Flow passives. Build it via the powersJar task in Fundamental.

Mastery caps at level 300 (29,900 XP, 4,190 earned points). Older characters above 300 keep their earned points. At level 11 the server saves a random power seed for each character, including existing characters already past 11. Each affinity grants one passive from a pair. Twin affinities get both. Check K → Abilities. Press G to use Flow. Effects apply during combat with living opponents.

## Identity and configuration

Existing saved types stay intact, even before awakening. New worlds make independent draws. Identical ordinary pairs are valid. Only Special + Special is forbidden.

After awakening, use `/aurareroll` to immediately replace your own types and powers. Repeats are possible. Progress and paths stay intact. In single-player or LAN only the host with cheats enabled can reroll. Dedicated servers allow permission level 2 or higher. To open self-rerolls to all players on a dedicated server, set `allowPlayerRerolls = true` in Fundamental's world server config and restart. Default is false. This grants unlimited rerolls while enabled.

Open K → Aura Types. Before awakening the types are hidden. The server assigns an identity randomly once per new player in each world and saves it in Core. Revelation is Mastery level 11. The Abilities page displays only unlocked names supplied by addons. An empty page shows ???. No elemental powers, summons, crafting stations or weapon recipes ship in Fundamental.

With the world stopped, edit its serverconfig/aurafundamental-server.toml and reopen. The server controls techniqueLimit, firstCost, additionalCost, practiceXP, percentage bonuses and four relative weights. Defaults are ordinaryWeight 900, dualWeight 70, specialWeight 25 and specialHybridWeight 5. All-zero weights fall back to ordinary singles. Weight changes only affect new identities. Revealed identities stay revealed. Duplicate ordinary affinities are allowed. Special cannot pair with itself.

For addon authors, use com.yoroshi.fundamental.AuraTypes.awakened(serverPlayer) on the server thread. Identity.affinity(AuraTypes.Type.CREATOR) returns 0, 1 or 2. Future technology, weapon and artifact mods can reward Creator affinity while keeping manufacturing accessible to everyone. AuraTypes.registerAbilities accepts a server-side provider of already unlocked names. Register once and use a cheap lookup during owner synchronization. The provider owns actual powers and activation. No passive type bonuses are applied here.

## Meditation animation

Press M on level ground. In third person the player settles into a seated position over 12 ticks and breathes on a four-second cycle. The HUD shows a breathing pulse in first person. Other players within 64 blocks can see the pose. Moving, taking damage or pressing M again ends it. Camera height and collision remain unchanged. All players and the server must use Fundamental 1.6.0 with Core 1.5.0. GeckoLib 4.7.4 is optional for smoother meditation transitions on the client.

## First lesson

Press K for Aura Mastery. Toggle G and move more than a block between one-second checks. Each active second of movement earns 5 XP. Every 100 XP gives one Mastery level. At zero energy your techniques stop. Press M and stand still to recover 10 aura per second. Movement or damage interrupts meditation. Passive recovery gives 2 per second.

| Key | Technique |
| --- | --- |
| G | Flow. Switch to third person to see your own aura. |
| M | Meditation. Ends sustained techniques. |
| K | Open Aura Mastery. |
| N | Open Technique Paths. |
| H | Sensing, starting at Mastery 10. Sneak while sensing to focus. |
| J | Concealment, starting at Mastery 10. Suppresses flow. |
| B | Burst. Spend 25 aura to push visible non-allied targets within five blocks. Breaks concealment. Five-second cooldown. |
| V | Transfer up to 15 aura to a visible player you face within five blocks. |

## Reading the field

Forward is up in focus view. Distance is compressed to keep nearby signals separate. The white caret marks you. A large violet presence signals greater relative strength. Green marks peers and blue marks weaker signatures. Outside focus, look for rising wisps and the direction and distance of a stronger presence.

Moving with sensing or concealment active trains each independently. Each sustained technique costs one aura per second. Every 120 active movement seconds improves proficiency. Sense I, II and III have base ranges of 25, 50 and 125 blocks respectively, normally capped at 48 traces and limited by client entity tracking. Concealment hides you from equal or lower sensing ranks. It does not make your body invisible.

Basic sensing warns of danger within eight blocks. Rank 2 identifies incoming projectiles within sixteen. Warnings estimate the next twelve ticks of straight-line motion. Walls, gravity and sudden turns can affect accuracy. You still have to dodge.

Mastery is local to this addon. Player pressure uses Mastery and active flow, while mob pressure uses maximum health. These are initial balancing choices. No elemental powers are assigned.

## Development

From the repository root on Windows, run these separately.

```bat
gradlew.bat -p fundamental -PfundamentalTests runGameTestServer
gradlew.bat -p fundamental clean build
```

Install the production jar from fundamental/build/libs alongside Core. The Core source set uses the parent project for compilation and development runs. The production jar excludes both Core classes and GameTests.

For a client check, compare signatures at close range and past 20 blocks. Try an approaching arrow and a near miss. With a second player, compare equal and unequal concealment ranks, share energy into a nearly full pool and check that bursting reveals the sender.

## Aura Mastery in 1.6.0

Press K for Attributes and Aura Types. Press N for Basics and Principles. Escape cancels a confirmation or closes the menu. Each level after 1 grants 10 points. Multiples of five grant 30 total instead. Existing levels count retroactively. Stamina affects passive recovery and meditation, Control reduces ongoing drain, Output strengthens Burst and Capacity adds five reserve units per point. Strength affects melee damage and mining speed. Speed affects movement. Endurance affects health and armor toughness.

A player's UUID determines their initial set of four paths per technique. All six techniques can be specialized by default. The server saves the order, practice history, discoveries and decisions with Core. Hidden slots display question marks. Each technique develops through use. Reaching III opens discovery and continued practice can reveal more choices. The three stages in the menu show progression toward specialization. Sensing and concealment proficiency can continue to rank five. Review an unlocked effect before committing. A permanent selection closes all remaining slots in that technique alone.

The code treats a successful transfer, a paid burst, recovery during meditation and active movement with sustained techniques as practice. The choices change the base values above. These are first-pass balance settings. No additional library is required.

## Local testing in 1.6.0

The single-player host can use these commands with or without cheats, including after opening to LAN. A guest, even an operator, has no access. Dedicated servers have no eligible player. Commands affect only the host and save immediately to the normal progression data. Use a test world.

- `/aura xp 100` adds 100 Mastery XP. Each call accepts 1 through 100000.
- `/aura points 100` grants 100 spendable points without XP. Range 1–100000 per grant, 1000000 lifetime bonus points per character.
- `/aura status` or `/aura points` shows level, XP, unspent points and aura.
- `/aura level 10` raises Mastery to level 10 while preserving progress toward the next level. The maximum target for this command is 300.
- `/aura refill` fills the current aura reserve.

Neither XP nor level grants technique practice, changes discovered paths or resets spending. Normal milestone points apply. The local host is recognized by the integrated server connection. This is not tied to a specific username.

## Biology compatibility

Use Core 1.5.0 and Fundamental 1.6.0 on both sides. Protocol 7 adds brightness and the personal RGB value to each visible trace. Threat colors in focus view remain separate. Moving with Flow, Sensing or Concealment active trains developed aptitude even after level 300. Rerolls keep training and personal color.

## Addon compatibility
Register a provider once via AuraTypes.registerAbilities. Remove it with AuraTypes.unregisterAbilities. A callback that throws a runtime or linkage error is logged and removed for the session. Other providers continue to supply ability names. The two meditation rendering hooks are optional if another renderer changes the target methods.

## Sensing in 1.6.0

Glow intensity reflects absolute strength. Focus colors and warnings compare strength with the observer. Mob strength is maximum health divided by 20, with a minimum of 4 for charged creepers. Player strength is 1 + 0.05 × level + 0.001 × level², increased by half during Flow. These are sensing scores only. Damage, health and concealment are unchanged.

Strong auras receive a pulsing white-centered halo and get priority among the 48 available traces. Visibility still requires a tracked living target within sensing range. Test in third person with Flow and compare ordinary and charged creepers at equal distance. Use a second client to check another player's signature.

## Recognition and migration

Look toward an unobstructed living target within 16 blocks for half a second. The last 256 distinct observed signatures persist privately. At Sense II, hold Shift while sensing to see names for familiar signatures. Two individual mobs can share the same display name. Perception extends learning distance to 32 blocks. Concealed players cannot be learned while concealed. Effective sensing versus veil continues to improve beyond III.

On upgrade, each tree keeps its chosen branch first, followed by discovered options and other existing options up to four. Surplus choices are dropped. Short trees gain hidden options. Discovery progress follows the retained IDs. The default global limit is now six. Use techniqueLimit to restore a lower limit if desired.
