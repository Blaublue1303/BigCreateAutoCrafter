# Big Create Auto Crafter

**English:** An addon for [Create](https://www.curseforge.com/minecraft/mc-mods/create) 6.0.10+ on NeoForge 1.21.1 (21.1.219 or newer). It lets big Mechanical Crafter setups (e.g. 21 crafters for the Crushing Wheel) work with Create's logistics: order recipes larger than 3×3 from the Stock Keeper with JEI's "+", or let a Factory Gauge keep them in stock. Register a crafter group with Ctrl + right-click; choose it on a tag at the Stock Keeper window. Since 0.5.0 recipes with more than 9 different ingredients can be ordered, and several crafts per order work without a Repackager when all ingredients come from one packager. Since 0.4.0 you can share profiles with all players on the server, outline your setups in the world while holding Ctrl, find a region again from the profile menu, check a setup with `/bcac check`, and let equal regions take turns. Ingredients may come from several storages without a Repackager: the recipe is shared within an order. Install on client and server; JEI is optional. License: MIT. **Made with the help of AI** (Claude by Anthropic); tested and published by Blaublue1303. Player documentation: [`curseforge/description.md`](curseforge/description.md). The developer documentation below is in German.

---

> **Hinweis zu KI:** Diese Mod wurde mit KI-Unterstützung (Claude von Anthropic) erstellt. Analyse, Code und Texte stammen zu großen Teilen von der KI und werden von Blaublue1303 getestet und veröffentlicht.

NeoForge-Mod (MC 1.21.1, NeoForge ab 21.1.219) für das Modpack **Create Exta+ 2.0**: erweitert den Create-Stock-Keeper-Crafting-Ablauf auf größere Mechanical-Crafter-Anlagen.

**Status: Version 0.5.0.** Strg + Rechtsklick registriert Crafter-Anlagen mit mehreren Bereichen. Im Stock Keeper wählst du die Anlage über einen Anhänger am Fenster und verwaltest Profile in einem eigenen Fenster (umbenennen, löschen, Adressen), beides im Stil von Creates Stock Keeper. JEIs „+“ und Factory Gauges craften damit auch große Rezepte, z. B. das Crushing Wheel mit 21 Zutaten.

Neu in 0.5.0:
- **Mehr als 9 Itemsorten pro Bestellung** für Rezepte auf deinen Bereichen. Fahre über „[+n]“ unter der Bestellung, um die übrigen Items zu sehen.
- **Mehrere Crafts pro Auftrag ohne Repackager**, wenn alle Zutaten aus einem Packager kommen: Er packt Craft für Craft. Serverseite: `maxCraftsWithoutRepackager` (Standard 64, 0 = aus).
- **Das Rezept steht auf jedem Paket** eines Auftrags für einen Bereich, Pakete aus anderen Lagern müssen nicht mehr warten.
- **Fixes:** Kleine Bereiche (bis 9 Crafter) starten nicht mehr mit halb vollem Raster. Liegen noch fremde Items in den Craftern, wartet das Paket und der Besitzer bekommt eine Meldung.

Neu in 0.4.0 (Server und Client brauchen mindestens 0.4.0):
- **Geteilte Profile:** Klick auf das Symbol eines Profils im Profilmenü (oder `/bcac share <p>`). Alle Spieler auf dem Server dürfen dann auf dessen Bereichen craften, im Stock Keeper und mit Factory Gauges. Nur der Besitzer ändert das Profil. Serverseite: `allowSharing`.
- **Anlagen in der Welt sehen:** Ctrl halten und einen Mechanical Crafter anschauen. Die ganze verbundene Gruppe wird umrandet, dazu Profil, Bereich und Adresse. Grün = deins, blau = von jemand anderem geteilt, gelb = noch nicht registriert. Clientseitig: `highlightRegions`.
- **Bereich wiederfinden:** Rechtsklick auf eine Karte im Profilmenü. Das Menü schließt sich, die Crafter werden 15 Sekunden umrandet, und du siehst die Entfernung.
- **„Alle Profile · Auto“** am Stock Keeper: nimmt den kleinsten passenden Bereich aus allen deinen Profilen.
- **Gleich große Anlagen wechseln sich ab:** Bei automatischer Wahl bekommen gleich große Bereiche mit Adresse die Aufträge abwechselnd. Clientseitig: `alternateRegions`.
- **Bereiche umbenennen:** Klick auf den Namen im Profilmenü. Ein leerer Name setzt die Größe als Namen.
- Der Menü-Tooltip zeigt die Form eines Bereichs und den Crafter, an dem das Ergebnis herauskommt (gold).
- **`/bcac check`** nennt die üblichen Gründe, warum eine Anlage nicht craftet (keine Rotation, Pfeile ohne gemeinsamen Ausgang, Items in den Crafters, keine Adresse, Crafter fehlen). Strg + Rechtsklick auf eine registrierte Gruppe zeigt dasselbe.
- Die Wahl am Stock Keeper wird pro Welt und Server gemerkt.

**Fix in 0.4.0:** Zwei Rezepte für verschiedene Bereiche konnten in einem Auftrag landen. Jetzt nutzen alle Rezepte eines Auftrags denselben Bereich; passt ein Rezept nicht dorthin, sagt das „+“, dass du den Auftrag zuerst abschicken sollst. Anleitung und Grenzen stehen in `docs/07-prototyp-1.md`, die CurseForge-Seite (Logo, Beschreibung, Screenshots) in `curseforge/`.

- Kontext für neue (KI-)Sessions: `CLAUDE.md`
- Englische Spieler-Beschreibung (auch für CurseForge): `curseforge/description.md`
- Analyse: `docs/01-phase1-analysis.md`, `docs/02-phase2-flow-analysis.md`
- Plan, Risiken, Umgebung, TODO: `docs/03…06`
- Bedienung, Test im Spiel, Grenzen: `docs/07-prototyp-1.md`
- Befehle: `/bcac list | check | share <p> | unshare <p> | select <p> | region <p> <r> <name> | rename <p> <name> | address <p> <r> <adresse> | delete <p>` (ab 0.4.0 mit `check`, `share`, `unshare`, `region`)
- Einstellungen: Server `allowSharing` (ab 0.4.0, Standard an), `maxCraftsWithoutRepackager` (ab 0.5.0, Standard 64), `splitOrderWaitSeconds`; Client `tagOffsetY`, `highlightRegions` und `alternateRegions` (ab 0.4.0, Standard an)
- Build: `./gradlew build` (JDK 21)
- Tests: `./gradlew runGameTestServer` (44 GameTests, headless) und `xvfb-run ./gradlew runClientSmokeTest` (Client). Beides läuft bei jedem Push in GitHub Actions, die GameTests zusätzlich mit NeoForge 21.1.219.
- Veröffentlichen: `mod_version` erhöhen, Abschnitt in `CHANGELOG.md`, nach `main` mergen. `auto-release.yml` legt Tag und GitHub-Release an; der CurseForge-Upload läuft über `queue.json` im Repo `curseforge_upload`.
- Details zur Umgebung: `docs/05-dev-environment.md`

## Lizenz

Der Code dieser Mod steht unter der **MIT-Lizenz** (`LICENSE`). Die Build-Dateien aus der NeoForge-Vorlage stehen unter deren MIT-Lizenz (`TEMPLATE_LICENSE.txt`).

Create und JEI sind nicht enthalten, der Build lädt sie herunter. Die Menüs lesen Creates Texturen zur Laufzeit aus dem installierten Create. Creates Grafiken sind „All Rights Reserved“ und fallen nicht unter diese Lizenz.

Die Mojang-Mappings (Parchment) unterliegen eigenen Lizenzen: https://github.com/NeoForged/NeoForm/blob/main/Mojang.md
