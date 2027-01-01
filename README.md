# Aura Core 1.3.0

Shared storage for Forge 47.2.0 on Minecraft 1.20.1, Java 17. Install on both sides.
Core alone has no keybinds, powers, sensing, concealment or regeneration.

## Addon contract

Use the server thread for mutations. New living entities start with zero capacity.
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
