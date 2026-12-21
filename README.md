# True Zoom

[![CI](https://github.com/Brendan-Black/TrueZoom/actions/workflows/ci.yml/badge.svg)](https://github.com/Brendan-Black/TrueZoom/actions/workflows/ci.yml)
![Minecraft 26.3](https://img.shields.io/badge/Minecraft-26.3-informational)
![Java 25](https://img.shields.io/badge/Java-25-informational)
[![License: Apache-2.0](https://img.shields.io/badge/license-Apache--2.0-blue)](LICENSE)

The reference mod for [Graft](https://github.com/Brendan-Black/Graft), the pure-JDK Minecraft mod loader. One jar runs
on Graft's own loader, on Fabric through Cambium, and on NeoForge through Rootstock: Graft's adapters for those loaders.

## What it adds

- **Boost.** Hold sprint and you rush the way you're facing, faster every tick, up to 60 blocks a second. Jump during a
  boost and you climb the same way for as long as you hold jump. Mind the landing.
- **Thunderfury, Blessed Blade of the Windseeker.** A fast sword, in the creative Combat tab. Every hit spins up
  cyclones on the creature struck and on the four creatures nearest it. Each cyclone whirls what it catches into the air
  and strikes it every half second. One hit in five, on average, also calls down chain lightning, which slows the
  target. While the sword is held, lightning crackles along its blade and wind swirls around it. A fan tribute to the
  World of Warcraft sword, which is Blizzard's; the texture and effects here are original. The cyclones and lightning spare
  any creature tagged `crew.owner.<uuid>`, such as a villager in a player's crew, unless it is the one struck.
- **A zoom block and a zoom snack.** The smallest examples of a block, a block item and a food.

The boost's top speed is `boost_top_speed` in `config/truezoom-client.properties`.

## Playing

Install Graft for Minecraft 26.3 (see [Graft's README](https://github.com/Brendan-Black/Graft#playing-with-mods)), then
put the True Zoom jar in `mods/`. Clients and servers need the same mods.

## Building

You need JDK 25, or let Gradle download it. Graft's API, loader and Gradle plugin come from JitPack.

```console
$ ./gradlew check       # formatting, compiler warnings, nulls, unit tests and game tests
$ ./gradlew runClient   # play with True Zoom
$ ./gradlew build       # the mod jar, in build/libs
```

The code follows [Black Java](https://github.com/Brendan-Black/black-java), and the build enforces it: `./gradlew
format` formats every Java file.

## License

[Apache-2.0](LICENSE). Minecraft is Mojang's, and Thunderfury's name is Blizzard's. True Zoom isn't affiliated with
Mojang, Microsoft or Blizzard.
