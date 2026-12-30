# Smart Mobs

A Fabric mod for Minecraft 26.4.1 that makes hostile mobs smarter and survival much harder.

## Smarter mobs

- **Zombies** break blocks, dig down, pillar up and surround you.
- **Skeletons** lead their shots, back away when you get close and ride spiders.
- **Creepers** sneak up from behind, hide and blow through walls.
- **Spiders** leap at you and trap you in cobwebs.
- **Witches** heal and buff their allies.
- Mobs hear noise, follow light, remember where they saw you and alert others.
- Mobs see through glass, and skeletons shoot it out. Tinted glass protects you.
- Mobs knock down torches and lanterns, break doors and destroy beds.

## Difficulty

- **Blood night** every 5th day: mob waves, darkness, a witch, a leader and no sleeping.
- **Progression** up to day 50: more health, damage, armor and tools.
- **Air raids:** stay 5 minutes on a base 30+ blocks above the terrain, with a bed and a chest or barrel nearby, and phantoms will come at night. On blood nights they drop mobs, and TNT may fall. The TNT chance grows up to 25% by day 50.

## Elites and boss

In-game names are in Ukrainian.

| Elite | In game | Trait |
|---|---|---|
| Fast zombie | Швидкий зомбі | Quick and small |
| Tank | Танк | Big and heavily armored |
| Sniper | Снайпер | Accurate skeleton |
| Leader (boss) | Вожак | Health bar, roar, reinforcements |

Elites drop useful vanilla items. The leader drops better loot and, rarely (8–15%), a relic.

## Relics

Put one relic into the special slot above the offhand slot.

| Relic | Effect |
|---|---|
| Leader’s Heart | +4 hearts |
| Mask of Silence | Mobs can’t hear you |
| Pack Crown | Regular zombies won’t attack first (except on blood nights) |
| Phantom Feather | No fall damage |
| Spider Claw | Climb walls |

## Installation

1. Install [Fabric Loader](https://fabricmc.net/use/installer/) for Minecraft 26.4.1 (Java 25).
2. Put [Fabric API](https://modrinth.com/mod/fabric-api) and the mod `.jar` into the `mods` folder.
3. For multiplayer, both the server and every player need the mod.

## Building

```
./gradlew build
```

The `.jar` appears in `build/libs`. To start a test client, run `./gradlew runClient`.
