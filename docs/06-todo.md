# Umsetzungsliste

Status: ✅ erledigt · 🟡 teilweise · ⬜ offen

0. 🟡 **Nutzer:** Stock-Keeper-Ablauf mit 0.0.2 im Spiel bestätigt. Factory Gauge mit 0.1.0/0.1.1 im Spiel getestet: forderte 1 / 1 / 1 an, in 0.1.2 behoben. *Offen:* Test von 0.1.2 (Gauge-Crafting mit Paketwegen, Oberfläche), JEI-Dateiname aus `mods/`.
   *Entschieden:* Profile per Strg + Rechtsklick, mehrere Bereiche pro Profil.
1. ✅ **Gerüst und Umgebung:** Create 6.0.10 (Build 280), Ponder, Flywheel, Registrate, JEI; GameTests in der CI; Client-Smoke-Test lokal (`xvfb-run ./gradlew runClientSmokeTest`).
2. ✅ **Prototyp-Tests:**
   - T2 (JEI-Priorität): aus JEI-Code geklärt und im Client bestätigt. Handler für konkrete Rezepttypen schlagen Creates universellen Handler.
   - T3 (Muster > 9 über Netzwerk): GameTest `largePatternSurvivesNetwork`.
   - T4 (Entpacken in große Gruppe, Teilpakete): GameTests `unpacksRecipeIntoRightCrafters` und `splitPackagesFillGridBeforeStart`.
   - T5 (kleines Rezept in großer Gruppe): aus Create-Code geklärt. Der Entpack-Handler startet wie mit Redstone, leere Crafter sind erlaubt.
   - 🟡 T1 (Farbe des Buttons): nur im Spiel prüfbar.
3. ✅ Entscheidung: Variante B (Mixins) für L4/L5 und den Startzeitpunkt, eigener JEI-Handler für L1. Ein Bereich ist eine ganze Create-Gruppe.
4. ✅ Datenmodell, Speicherung, Sync (auch nach jeder Änderung).
5. ✅ Profilerstellung per Strg + Rechtsklick (Shift = entfernen/neu), `/bcac`-Befehle, Limits aus `Config`, Fenster „Crafter-Profile“ (umbenennen, löschen, Adressen, Bereiche entfernen). Adresse wird beim Registrieren vom Frogport auf dem Packager übernommen (0.2.0).
6. ✅ `GridRecipe`, `RegionPlacer` (Auto = kleinster passender Bereich), `PatternBuilder`.
7. ✅ Paketierung großer Muster nach Itemtyp (`LargePatternPackaging`), Start erst bei vollem Raster.
8. ⬜ Eigene Servervalidierung (R6). Create vertraut dem Client-Muster bereits, deshalb nicht Teil von Prototyp 1.
9. ✅ JEI-Transfer-Handler für `minecraft:crafting`, `create:automatic_shaped` und `create:mechanical_crafting`, Fehlertooltips, Standard leitet an Create weiter.
10. ✅ Auswahl am Stock Keeper als Papier-Anhänger mit Holz-Panel und „Profile verwalten…“ im Stil von Creates Stock Keeper (JEI-Sperrzone, Scrollen zum Wechseln).
10b. ✅ Factory Gauge auf Crafter-Bereichen (Bereich über die Gauge-Adresse oder automatisch der kleinste passende, Mengen im Gauge-Fenster, Mechanical-Crafting-Rezepte). 🟡 Craften mit Paketwegen im Spiel testen.
11. 🟡 Config (Server). Client-Config `tagOffsetY` für die Anhänger-Position und Server-Config `splitOrderWaitSeconds` (0.2.0). *Offen:* Datapack-Profile (optional).
12. 🟡 Tests: 29 GameTests und ein Client-Smoke-Test (inklusive echter Factory Gauge). *Offen:* echter Crafting-Durchlauf mit Rotation und Paketwegen im Spiel, Test im vollständigen Modpack (Mixin-Konflikte R7).
13. 🟡 Release: CurseForge-Seite vorbereitet (`curseforge/`: Logo, Beschreibung, Screenshots). Lizenz: MIT (ab 0.1.4). *Offen:* 0.1.7 hochladen, sobald der Nutzer sie im Spiel bestätigt hat.
14. ✅ 0.5.0: mehr als 9 Itemtypen pro Auftrag für Bereichs-Rezepte (L3, das Limit steckte nur in `StockKeeperRequestScreen.requestCraftable`), Rezept auf jedem Paket, mehrere Crafts ohne Repackager bei einem Packager (`order/RegionOrders`), Start-Sperre auch für kleine registrierte Bereiche, kein Mischen mit liegengebliebenen Items. 🟡 Im Spiel bestätigen.
14b. 🟡 R14: Pakete mehrerer Crafts aus **mehreren** Packagern brauchen weiter einen Repackager.
15b. ✅ 0.2.1: Servercheck der Muster, kaputte Profile bleiben erhalten, kleine Review-Fixes. Datapack-Profile und R14 bleiben offen (brauchen Spieltest bzw. größeren Umbau).
15c. ✅ 0.4.0: geteilte Profile (`allowSharing`), Umrandung der Anlagen in der Welt (`highlightRegions`), Bereich wiederfinden, „Alle Profile · Auto“, abwechselnde Bereiche (`alternateRegions`), Bereiche umbenennen, `/bcac check`, `/bcac share|unshare|region`, Auswahl pro Welt merken; Fix: alle Rezepte eines Auftrags nutzen denselben Bereich.
15a. ✅ 0.2.0: Fail-soft-Mixins (`BcacMixinPlugin`), NeoForge ab 21.1.219, Client-Test in CI, Release-Workflow.
15. ✅ Zutaten aus mehreren Packagern ohne Repackager (0.1.7, Rezept pro Auftragsnummer gemerkt). 🟡 Im Spiel bestätigen.
