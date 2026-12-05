# Anime Powers (Minecraft 1.20.1, Forge 47.4.10)

Erste Fähigkeit: **Fire Wings** (Rasengan und Kamehameha folgen in späteren Updates).

- Taste: **G** (in den Minecraft-Steuerungseinstellungen unter "Anime Powers" änderbar)
- Nochmal drücken schaltet die Flügel aus, danach 3 Sekunden Cooldown
- Mit aktiven Flügeln kann man fliegen (Leertaste hoch, Shift runter, Strg = schneller)
- Beim Fliegen neigt sich der Körper nach vorn (je schneller, desto stärker), auch bei anderen Spielern sichtbar

## JAR über GitHub bauen

1. Neues Repository auf GitHub erstellen.
2. Den **Inhalt** dieses Ordners hochladen (inkl. des versteckten Ordners `.github`).
3. Tab **Actions** öffnen: der Workflow "Build Anime Powers" startet automatisch (sonst: "Run workflow").
4. Wenn er grün ist: Workflow-Lauf anklicken, unten bei **Artifacts** `animepowers-jar` herunterladen.
5. ZIP entpacken: `animepowers-1.1.0.jar` in den `mods`-Ordner von Minecraft 1.20.1 mit Forge 47.4.10 legen.

## Lokal bauen

Java 17 und Gradle 8.1.1 installieren, dann: `gradle build`. Die JAR liegt in `build/libs/`.
