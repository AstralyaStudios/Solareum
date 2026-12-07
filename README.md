# Solareum 1.20.1

Solareum 0.0.1-beta targets Minecraft 1.20.1 on Fabric and Forge with Java 17.

The development client starts with no recipe viewer by default. Select one with
`-Precipe_viewer=jei`, `-Precipe_viewer=rei`, or `-Precipe_viewer=emi`.
Both mod JARs contain the Solareum integrations. Players can install any supported
viewer separately.

## Data generation

The Forge data run is the generator for both loaders. It writes to
`common/src/generated/resources`, which ships in both JARs. The providers cover
the Press blockstate, generated item models, crafting and Press recipes with
their unlock advancements, block drops, the item tag, and English localization.
Multipart states, detailed block models, textures, sounds, and Spanish
translations are maintained in `common/src/main/resources`. Fabric consumes the
same generated resources.

## Verification

Run with Java 17.

```sh
./gradlew :common:spotlessApply :fabric:spotlessApply :forge:spotlessApply
./gradlew :common:spotlessCheck :fabric:spotlessCheck :forge:spotlessCheck
./gradlew :common:compileJava :fabric:compileJava :forge:compileJava
./gradlew :fabric:build :forge:build
./gradlew :common:stabilizationCheck
```

The Moss Capacitor uses the vanilla lever click at the original volume and pitch
because Minecraft 1.20.1 lacks the copper bulb sound event.

## Solar Journal

Craft the Solar Journal from a vanilla Book and one Bio-Fiber, or find it in the
Solareum creative tab. Install Patchouli to open the journal. It covers
fabrication, Lux infrastructure, and machine controls in English, Spanish
(Spain), and Spanish (Mexico).

Use `-Ppatchouli_runtime=true` to add Patchouli to a local development run.
The `recipe_viewer` setting controls recipe viewers independently.
