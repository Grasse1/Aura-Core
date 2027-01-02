# Aura Fundamental 1.15.0

Install auracore-1.5.0.jar and aurafundamental-1.15.0.jar in the mods folder on each client and server. Use Minecraft 1.20.1, Forge 47.2.0 and Java 17. Start with a fresh test world. Older Aura Powers builds own overlapping controls and progression.

## Aerial Basics

Open N → Principles. Buying Flight I or Air Step I permanently locks the other technique. Older characters with one rank keep that choice automatically. If both were purchased, neither activates until you confirm Keep this on one of the two pages. Existing purchases remain recorded without a point refund. Test mode temporarily selects your existing technique or defaults to Flight. Use Test this to switch during testing without changing the permanent choice.

Both use the Minecraft Jump binding (Space by default). Double tap Jump to start Flight. Use normal flight controls to rise, descend, hover and stop. Flight costs three aura to launch. Each second, hovering costs 3 aura, travel costs 5 and sprinting while moving costs 7. Control, aptitude and Principles together can save up to 60% on Flight. Land before exhaustion to avoid fall damage. Air Step uses each separate airborne Jump press to dash in your look direction. It costs 7 aura. Economy, Control 50 and Escape while wounded save one each. The base delay is five ticks. Quickstep and Skybound remove one tick each. Passive recovery pauses for 20 ticks after a successful step. A normal ground jump is free. U and I are unbound by Fundamental. Creative and spectator flight remain separate. Protocol 12 requires matching Fundamental versions on client and server.

## Hidden aerial mastery

After Rank III and all permitted path purchases, the chosen aerial technique gains a final training path. It consumes no additional slot or points. Existing characters start this training at zero. The meter in N → Principles reveals its name at the first milestone.

| Path | Tier I | Tier II | Tier III |
|---|---|---|---|
| Endless Sky | 300 moving seconds | 600 moving seconds | 900 moving seconds |
| Phantom Step | 200 successful steps | 400 successful steps | 600 successful steps |
| Additional movement discount | 50% | 75% | 95% |

Only moving Flight samples and successful airborne steps count. The discounts apply after ordinary bonuses. Flight launch costs, other techniques and cooldowns remain unchanged. Step costs carry forward in twentieths of an aura point, including across relogs. At least one aura is required to act. Test mode previews Tier III on the selected technique without awarding permanent progress.

## 1.15.0 upgrade

Back up your world. Replace Fundamental on the server and clients. Press N to buy Flow I with five reserved starting points. Activate G and move to earn more points. Existing players retain their previously unlocked ranks and purchased paths.

Press G for Aura Flow. Each point of Strength grants 0.5% melee damage and 0.02% mining speed. Each Speed point grants 0.15% movement speed. With Flow off, the melee and movement bonuses stop at 30% and 10% respectively. With Flow on, all invested points count even without a specialization. Endurance gives 0.5% maximum HP and 0.5% existing armor toughness per point in either mode. Above 100 invested points, gains diminish for each of these bonuses except mining. Minecraft attribute limits still apply.

The new defaults apply to existing worlds through new server config keys. To carry forward custom balance settings, copy the desired values into balancedDamagePercentPerPoint, balancedSpeedPercentPerPoint, balancedHealthPercentPerPoint and balancedToughnessPercentPerPoint. The two caps use baseDamageCapPercent and baseSpeedCapPercent. Save a copy of your previous config before launching.

## Awakening

Install the companion aurapowers-1.11.0.jar on both sides for combat and passive powers. Remove older Aura Powers jars. This standalone companion replaces the legacy gameplay implementation and provides combat moves, Flow passives and host testing controls. Build it via the powersJar task in Fundamental.

Mastery caps at level 300 (29,900 XP, 4,190 earned points). Older characters above 300 keep their earned points. At level 11 the server saves a random power seed for each character, including existing characters already past 11. Each affinity grants one of seven Flow passives. Twins get two distinct powers. Old power seeds keep their original effects until rerolled. Check K → Abilities. Press G to use Flow. Effects apply during combat with living opponents.

## Identity and configuration

Existing saved types stay intact, even before awakening. New worlds make independent draws. Identical ordinary pairs are valid. Only Special + Special is forbidden.

After awakening, use `/aurareroll` to immediately replace your own types and powers. Types can repeat. Each returning type excludes its previous powers for that roll. Use `/aurareroll power` to keep both types and reroll only powers with the same access rules. Progress and paths stay intact. In single-player or LAN only the host with cheats enabled can reroll. Dedicated servers allow permission level 2 or higher. To open self-rerolls to all players on a dedicated server, set `allowPlayerRerolls = true` in Fundamental's world server config and restart. Default is false. This grants unlimited rerolls while enabled.

Open K → Aura Types. Before awakening the types are hidden. The server assigns an identity randomly once per new player in each world and saves it in Core. Revelation is Mastery level 11. The Abilities page displays only unlocked names supplied by addons. An empty page shows ???. No elemental powers, summons, crafting stations or weapon recipes ship in Fundamental.

With the world stopped, edit its serverconfig/aurafundamental-server.toml and reopen. The server controls firstCost, additionalCost, practiceXP, percentage bonuses and four relative weights. Defaults are ordinaryWeight 900, dualWeight 70, specialWeight 25 and specialHybridWeight 5. All-zero weights fall back to ordinary singles. Weight changes only affect new identities. Revealed identities stay revealed. Duplicate ordinary affinities are allowed. Special cannot pair with itself.

For addon authors, use com.yoroshi.fundamental.AuraTypes.awakened(serverPlayer) on the server thread. Identity.affinity(AuraTypes.Type.CREATOR) returns 0, 1 or 2. Future technology, weapon and artifact mods can reward Creator affinity while keeping manufacturing accessible to everyone. AuraTypes.registerAbilities accepts a server-side provider of already unlocked names. Register once and use a cheap lookup during owner synchronization. The provider owns actual powers and activation. No passive type bonuses are applied here.

## Meditation animation

Press M on level ground. In third person the player settles into a seated position over 12 ticks and breathes on a four-second cycle. The HUD shows a breathing pulse in first person. Other players within 64 blocks can see the pose. Moving, taking damage or pressing M again ends it. Camera height and collision remain unchanged. All players and the server must use Fundamental 1.15.0 with Core 1.5.0. GeckoLib 4.7.4 is optional for smoother meditation transitions on the client.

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

Sense and Concealment require level 10. Purchase I, II and III sequentially with attribute points. Sense ranges are 25, 50 and 125 blocks, limited by client tracking. When the veil is intact, equal or higher concealment defeats sensing.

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

## Aura Mastery in 1.15.0

Press K for Attributes and Aura Types. Press N for Basics and Principles. Escape cancels a confirmation or closes the menu. Each level after 1 grants 10 points. Multiples of five grant 30 total instead. Existing levels count retroactively. Stamina affects passive recovery and meditation, Control reduces ongoing drain, Output strengthens Burst and Capacity adds five reserve units per point. Strength affects melee damage and mining speed. Speed affects movement. Endurance affects health and armor toughness.

Each technique has 3–8 options including its new Principle. Existing discoveries stay in place. Purchase I, II and III for 5, 10 and 15 attribute points. At III, practice reveals hidden options. Permanent purchases cost 25, 40, 55 and 70 points per technique. Three or four options allow two purchases, five or six allow three, and seven or more allow four. All purchased effects apply together.

## Technique rework in 1.15.0

The original six Basics now have clearer rank progression and new cross-technique Principles:

| Basic | Rank progression | New eighth Principle |
| --- | --- | --- |
| Flow | Each rank adds reinforcement while Flow is active. | Adaptive Flow improves efficiency when sustaining techniques. |
| Meditation | Each rank increases recovery. | Mobile Meditation tolerates slow walking but ends on sprinting. |
| Sensing | Ranks expand sensing range. | Threat Mapping extends detection and projectile-warning range. |
| Concealment | Ranks increase veil strength. | Veiled Flow permits simultaneous Flow and Concealment. |
| Burst | Ranks improve shockwave force. | Aftershock expands the release radius. |
| Transfer | Ranks increase transfer amount. | Long Tether extends transfer reach. |

Control reduces sustained drain by up to 70% with diminishing returns. Flow, Sensing and Concealment each have an 85% total discount cap. Flight has its own 60% cap. Adaptive Flow applies only while combining techniques. Its contribution combines with Aura aptitude and purchased Principles, with a hard upper bound on the drain reduction. Fractional savings carry forward correctly, and sustained techniques can never become completely free. The HUD lists all simultaneously active techniques instead of hiding Flow when Concealment is also active.

Existing characters receive the eighth hidden Principle slot on migration. Previously discovered paths and purchased paths are preserved. The new slot is hidden until discovered through normal technique practice.

The code treats a successful transfer, a paid burst, recovery during meditation and active movement with sustained techniques as practice. The choices change the base values above. These are first-pass balance settings. No additional library is required.

## Local testing in 1.15.0

The single-player host can use these commands with or without cheats, including after opening to LAN. A guest, even an operator, has no access. Dedicated servers have no eligible player. Commands affect only the host and save immediately to the normal progression data. Use a test world.

- `/aura xp 100` adds 100 Mastery XP. Each call accepts 1 through 100000.
- `/aura points 100` grants 100 spendable points without XP. Range 1–100000 per grant, 1000000 lifetime bonus points per character.
- `/aura unlockall` enables all eight Rank III techniques and every path for the local host, even below level 10. `/aura restore` turns testing off. Death, spectator mode and logout also end it. Normal XP, aura costs and attribute purchases still apply. Test paths never overwrite saved choices.
- `/aura status` or `/aura points` shows level, XP, unspent points and aura.
- `/aura level 10` raises Mastery to level 10 while preserving progress toward the next level. The maximum target for this command is 300.
- `/aura refill` fills the current aura reserve.

Neither XP nor level grants technique practice, changes discovered paths or resets spending. Normal milestone points apply. The local host is recognized by the integrated server connection. This is not tied to a specific username.

## Biology compatibility

Use Core 1.5.0 and Fundamental 1.15.0 on both sides. Protocol 9 adds a faint-trace flag to each visible trace. Threat colors in focus view remain separate. Moving with Flow, Sensing or Concealment active trains developed aptitude even after level 300. Rerolls keep training and personal color.

## Addon compatibility
Register a provider once via AuraTypes.registerAbilities. Remove it with AuraTypes.unregisterAbilities. A callback that throws a runtime or linkage error is logged and removed for the session. Other providers continue to supply ability names. The two meditation rendering hooks are optional if another renderer changes the target methods.

## Sensing in 1.15.0

Glow intensity reflects absolute strength. Focus colors and warnings compare strength with the observer. Mob strength is maximum health divided by 20, with a minimum of 4 for charged creepers. Player strength is 1 + 0.05 × level + 0.001 × level², increased by half during Flow. These are sensing scores only. Damage, health and concealment are unchanged.

Strong auras receive a pulsing white-centered halo and get priority among the 48 available traces. Visibility still requires a tracked living target within sensing range. Test in third person with Flow and compare ordinary and charged creepers at equal distance. Use a second client to check another player's signature.

## Recognition and migration

Look toward an unobstructed living target within 16 blocks for half a second. The last 256 distinct observed signatures persist privately. At Sense II, hold Shift while sensing to see names for familiar signatures. Two individual mobs can share the same display name. Perception extends learning distance to 32 blocks. Concealed players cannot be learned while concealed.

Migration prioritizes existing purchased and revealed paths. An old four-slot tree can change size once. Previously earned stages remain available. The global path limit has been retired.

## Concealment in 1.15.0

Press J after buying Concealment I at Mastery 10 or above. By default, activating Concealment suppresses Flow. At Concealment rank III, discover and purchase the hidden Veiled Flow Principle to maintain both simultaneously. Activating either technique then preserves the other. The combination consumes energy for both techniques, with Control and efficiency Principles reducing (but never eliminating) the drain. Sensing can remain active. The five segments show current protection. Concealment affects aura detection only: the character remains visible and vanilla mobs can still target them.

* Ranks I, II and III provide 1, 2 and 3 base protection. Crouching adds one. Sprinting costs an additional aura per second before discounts and lowers protection by one. Up to two conditional path bonuses stack. Low Profile reduces drain separately.
* Veiled Flow is an eighth discoverable Principle. It allows Flow and Concealment to remain active together. It does not grant extra protection, and the two techniques continue to drain Aura separately.
* A stronger sensor sees a muted trace within eight blocks per excess sensing rank. It carries no personal color, threat reading or familiar name. The client still uses a tracked entity ID to position it. This is gameplay concealment, not a privacy guarantee against modified clients.
* Dealing damage or releasing Burst exposes your signature for three seconds. Receiving damage exposes it for 1.5 seconds. A successful transfer exposes it for one second. The longest remaining timer wins. Toggling J cannot clear it. Burst drops the veil, so activate J again to resume concealment.
* At rank III, crouching in place while concealed can reveal hidden paths. It does not award idle Mastery XP. Exposed players earn no concealment practice.

For a LAN check, compare Sense II against Concealment I at 7 and 9 blocks. Expect a faint trace at 7 only. Crouching should hide it at both distances. Test damage, expiration, rapid toggling and exhaustion.

## Host testing in Fundamental 1.15.0 and Powers 1.11.0

In your own single-player world, type `/aura develop bind` once. The first local host to bind stores their current Java profile UUID in config/aura-creator.uuid under the game directory. A different UUID cannot overwrite the file through this command. Protect the installation and its files. A fresh installation is unbound. This does not grant access on other computers or dedicated servers.

Type `/aura develop` to toggle, or use `/aura develop on` and `/aura develop off`. The old developer spelling also works. These commands stay out of autocomplete. The client may color them red. Send them directly in player chat. Console and command blocks do not qualify as the local host.

Mode starts with Flow active, continuous aura refill, preview ranks and all combat passives. Special + Special is a runtime identity available only in this mode. The saved character stays unchanged. Creator HP is an extra 1,000,000-point reserve against damage reaching the Forge LivingDamageEvent. It does not rewrite Minecraft health or prevent forced death. Use `/aura power restorehp` to refill the reserve or `/aura power all` to restore the full power set after testing individual types.

Use `/aura power freeze` to pause nearby hostile mobs for five seconds or `/aura power gravity` to attempt three seconds of levitation. Both target hostile mobs within 16 blocks. Levitation can cause fall damage. `/aura power blink` searches along your aim up to 12 blocks for a clear, supported destination. It checks collisions and liquids but cannot rule out harmful floors.

Test with a second LAN client. Check that neither client sees developer in autocomplete. Toggle on at level 1 and check that only the host sees power under aura. Verify direct entries from the guest have no effect. Enable Flow with G. Try `/aura power add fire` (Emberform increases damage against burning targets) and `/aura power add gravity` (pull on hit). Check `/aura power remove gravity`, `/aura power type creator`, and `/aura power unlimited` (toggle continuous refill). Damage scales outgoing Flow combat, range scales Gravity, Burst and Transfer, and cooldown scales new Burst and Air Step cooldowns. Each multiplier defaults to 1. Type selection previews both associated passives and clears exclusions. Added passives remain until removed.

Disable mode and verify power disappears, test ranks close and the original classification and paths remain. Death, spectator mode and disconnect end the session. Normal experience, item changes, combat results and spending persist. Hidden suggestions do not prevent local command history or server logging.

## Aura Powers 1.11.0 combat

Requires Fundamental 1.15.0 and Core 1.5.0. Equip matching versions on both sides. Activate Flow after awakening at 11, or use developer mode and activate Flow. The three keyboard bindings in Controls → Aura Powers each have an alternate while Control is held. Rebind conflicting keys in other mods. Vanilla sprint can still activate while Control is held.

| Key | Move | Aura | Cooldown |
| --- | --- | ---: | ---: |
| Z | Jab | 5 | 0.6 s |
| X | Sweep up to five targets in front | 12 | 2 s |
| C | Uppercut | 14 | 2.75 s |
| Ctrl + Z | Driving Strike with knockback | 18 | 3.25 s |
| Ctrl + X | Backstep | 8 | 1.5 s |
| Ctrl + C | Hook with sideways knockback | 9 | 1.25 s |

Test at close range with separate, unarmored targets. An empty attack spends no aura. Sweep can hit neutral creatures. Hold a key and check that it fires once. Repeat with each Ctrl key. Confirm chat and inventory input never fires a move. Check ally protection, disabled PvP, obstruction and cooldowns from a LAN guest. Developer damage, range, cooldown and unlimited settings apply to these moves.

### Movesets and universal guard

Open K → Aura Types → Movesets. Select a slot on the left, then a replacement on the right. The server saves it on your character. Empty clears a slot. Repeated moves share a cooldown. Lunge moves forward for 10 aura, and Crush deals a heavy close-range hit for 22. These attacks require Flow and awakening or developer access.

Hold Use (default right mouse) with empty hands, or a sword or axe and an empty offhand. No aura, rank or awakening is required. Normal item and block use remains available. A shield, food or any other offhand item reserves Use for Minecraft. Release to lower guard. Attacking and casting slotted moves are blocked while guarding. Other players see the raised-arm pose and the defender sees a stamina meter.

The first four ticks can parry one frontal hit, with a 24-tick delay before the next parry window. Normal blocks reduce frontal damage from living attackers by 40%, plus 20 percentage points with Flow and up to 15 with Endurance. Blocking consumes guard stamina. At zero, the breaking hit deals full damage and guard is disabled for two seconds. Lower your guard to recover. Environmental damage remains unaffected.

Check guard on a fresh level-one player, then with Flow. Compare front and back hits, shield behavior, menu opening, logout, and releasing Use. Check slot persistence after relog and confirm Ctrl+C triggers the saved move instead of guarding.
