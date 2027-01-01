# Aura Core 1.2.0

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

## Health display in 1.2.0

In Survival and Adventure the fixed 81 by 12 gauge tracks current health divided by actual maximum health. Full health reads 100/100, 98% reads 98/100 and zero reads 0/100. A living injured player always reads between 1 and 99. Gold absorption remains separate. The display does not alter health or healing. Test with armor, poison, Wither, freezing, absorption, F1 and spectator mode. Other mods that replace the player health overlay may conflict.
