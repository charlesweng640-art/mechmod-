# Mech Armour (Minecraft Java 1.20.1, Forge 47)

## Build
1. Install JDK 17.
2. Download the **MDK** for Minecraft 1.20.1 (recommended version) from files.minecraftforge.net and unzip it.
3. Delete the MDK's `src` folder and copy this `src` folder in its place.
4. In the MDK's `gradle.properties`, set `mod_id=mecharmor`, `mod_name=Mech Armour`, `mod_group_id=com.example.mecharmor`.
5. Run `gradlew build` (Windows) or `./gradlew build` (Mac/Linux). The first build takes a while.
6. Put the jar from `build/libs` into the `mods` folder of a Forge 1.20.1 install.

To test without installing: `gradlew runClient`.

## Play
Recipe (also in the Combat creative tab):

    Iron block | Piston         | Iron block
    Diamond    | Redstone block | Diamond
    Iron block | Dispenser      | Iron block

* Place the box and right-click it. Stay within 6 blocks while boots, leggings, chestplate and helmet go on. The box is used up.
* Your old armour goes to your inventory (items with Curse of Binding are left on).
* The turret is on the chestplate. It shoots hostile mobs within 16 blocks that you can see, using 1 iron nugget per shot (free in creative).
