# Aura Core 1.5.0

Shared storage for Forge 47.2.0 on Minecraft 1.20.1, Java 17. Install on both sides.
Core alone has no keybinds, powers, sensing, concealment or regeneration.

## Addon contract

Use the server thread for mutations. Player capacity is allocated by Fundamental. Mob capacity is initialized on first join.
Coordinate capacity changes across addons since reducing capacity discards excess energy.
For example, after capacity has been assigned, spend five units atomically on the server.

```java
AuraDataAccess.withData(player, data -> {
    var energy = data.getEnergyStorage();
    if (energy.extract(5, true) == 5) {
        energy.extract(5, false);
        var stats = data.getExtensionData("examplemod");
        stats.putInt("uses", stats.getInt("uses") + 1);
    }
});
```

Use your mod ID for the namespace. Fetch data again after a player replacement.
All namespaces and energy persist through saves and player cloning.
Only the owning player receives energy and capacity at the end of the first
server player tick and when values change. Addons handle their own client views.
Treat client state as read-only.

## Verification

On Windows run `gradlew.bat -PcoreTests runGameTestServer` for Forge tests.
Use `gradlew.bat clean build` without the test property for the distribution.
For a multiplayer check, use two clients with distinct capacities, spend energy on one,
then respawn, change dimensions and reconnect. Check each local player's capability
against the matching server values and verify addon namespaces remain server-side.

## Health display in 1.3.0

In Survival and Adventure the fixed 81 by 12 gauge shows five display units per Minecraft HP, including absorption. A normal player starts at 100/100. With ten Endurance and no other modifiers, full health reads 105/105. Additional maximum health does not heal the player. Test damage, healing, absorption and respawn in a copy of your world.

## Addon APIs

`AuraAttributes.calculate` takes invested points, Flow state and percentages. It returns fractional modifiers for Minecraft MULTIPLY_TOTAL. Fundamental applies these once per attribute. Reuse the calculation for previews without stacking modifiers. Above 100 points each stat uses 20 × sqrt(points) − 100 effective points.

`AuraMotion.ease` accepts progress from 0 to 1. Install GeckoLib 4.7.4 for Forge 1.20.1 on the client to use sine easing for meditation. Without it, Core uses smoothstep. Both paths keep the same duration and gameplay.

## Biological profiles in 1.4.0

On the logical server, call `AuraProfile.scan(data)` after join to obtain an immutable measurement. The signature UUID identifies the individual. RGB and frequency can coincide between individuals. Density uses 100 as the reference value. Volume is reserve × 100 / density in game units. Mob storage starts full at five units per maximum HP when no storage exists. Empty tanks stay empty on reload.

Fundamental supplies player affinities. A single or matching pair has a fraction of 1. Mixed pairs split equally. Before awakening, treat the composition as private. Never send aptitude, hidden composition or the signature to other players. Only RGB travels with visible traces. Rerolling replaces affinities and powers while retaining the biological signature.

Natural aptitude ranges from 1 to 100. Developed aptitude approaches 100 as active training accumulates and reaches 50 after 3,600 qualifying seconds. Combined efficiency reduces sustained costs by up to 10 percent before other discounts. Neither value restricts levels.

## Compatibility 1.5.0

Use one copy of GeckoLib for Forge 1.20.1 (tested with 4.7.4). The client can also run without it. AuraMotion switches to smoothstep if GeckoLib easing fails to link or returns invalid data. Forge may still reject incompatible mod files before loading Core.

AuraPanel supplies the animated frame and controls used by Fundamental 1.6.0 on K and N. Both client and server must use matching Fundamental networking versions.
