<div align="center">

<img src="https://cdn.jsdelivr.net/gh/twitter/twemoji@14.0.2/assets/svg/1f1e9-1f1ea.svg" width="18" alt="DE"> <b>Deutsch</b> &nbsp;·&nbsp; <img src="https://cdn.jsdelivr.net/gh/twitter/twemoji@14.0.2/assets/svg/1f1ec-1f1e7.svg" width="18" alt="GB"> <a href="CHANGELOG.en.md">English</a>

<img src="docs/icon.png" width="72" alt="Gimbo Launcher">

# Änderungen

**Alle Neuerungen im Gimbo Launcher, die neueste Version zuerst.**

[Download](../../releases/latest) · [README](README.md)

</div>

## 2.1.8

- Auch die Einrichtung per Handy-App oder PC installiert nur noch Dateien mit gültiger Gimbo-Signatur und entfernt eine vorhandene App nie für eine fremde Datei

<details>
<summary><picture><img align="absmiddle" src="https://cdn.jsdelivr.net/gh/Hiarni/Gimbo-Launcher@main/docs/badges/fix-de-6.svg" alt="6 Fehlerbehebungen – Liste anzeigen"></picture></summary>

<br>

| Bereich | Was jetzt besser ist |
|:--|:--|
| <picture><img src="https://img.shields.io/badge/Updates-3B82F6?style=flat-square" alt="Updates"></picture> | Beim Abruf-Limit von GitHub steht jetzt „GitHub-Limit erreicht“ statt „Keine Verbindung“, und Gimbo wartet bis zu dessen Ende, statt alle 20 Minuten neu zu fragen |
| <picture><img src="https://img.shields.io/badge/Updates-3B82F6?style=flat-square" alt="Updates"></picture> | Eine zurückgestellte Uhr hält die Suche nach Updates nicht mehr tagelang an |
| <picture><img src="https://img.shields.io/badge/Home--Br%C3%BCcke-8B5CF6?style=flat-square" alt="Home-Brücke"></picture> | Die Brücke gibt ihren Schlüssel nur noch einem Stick, der ihn noch nie bestätigt hat, nicht jedem Gerät, das sich mit dessen Kennung meldet; neu koppeln über „Home an den Stick schicken“ |
| <picture><img src="https://img.shields.io/badge/Plex-E5A00D?style=flat-square" alt="Plex"></picture> | War der Fire TV nach einem Stromausfall vor dem Router da, sucht Gimbo den Plex-Server gleich danach wieder statt erst nach einer Stunde |
| <picture><img src="https://img.shields.io/badge/Plex-E5A00D?style=flat-square" alt="Plex"></picture> | Eine Fehlerseite statt einer Plex-Antwort leert die Weiterschauen-Reihe nicht mehr |
| <picture><img src="https://img.shields.io/badge/Plex-E5A00D?style=flat-square" alt="Plex"></picture> | „Anmeldung abgelaufen“ erscheint nicht mehr nach einer Abmeldung von Hand und nicht mehr doppelt |

</details>

## 2.1.7

- Updates nur noch mit gültiger Gimbo-Signatur: Gimbo prüft die Unterschrift und die Prüfsumme der APK, bevor es sich aktualisiert, ein übernommenes GitHub-Konto allein kann kein falsches Update verteilen

## 2.1.6

- Neues App-Icon ohne das kleine G, passend zu den anderen Gimbo-Apps

## 2.1.5

- Der Update-Knopf oben rechts verschwindet sofort, wenn sich eine App wie SmartTube selbst aktualisiert
- Der Ruhemodus zeigt auch nach einem langen Filmabend wieder das aktuelle Wetter

<details>
<summary><picture><img align="absmiddle" src="https://cdn.jsdelivr.net/gh/Hiarni/Gimbo-Launcher@main/docs/badges/fix-de-13.svg" alt="13 Fehlerbehebungen – Liste anzeigen"></picture></summary>

<br>

| Bereich | Was jetzt besser ist |
|:--|:--|
| <picture><img src="https://img.shields.io/badge/Updates-3B82F6?style=flat-square" alt="Updates"></picture> | Aktualisiert sich eine App selbst (z. B. SmartTube) oder wird sie entfernt, verschwindet ihr Update-Knopf sofort |
| <picture><img src="https://img.shields.io/badge/Updates-3B82F6?style=flat-square" alt="Updates"></picture> | Eine Installation bleibt nicht mehr bei „Installiert …“ hängen, wenn Android kein Bestätigungsfenster mitschickt |
| <picture><img src="https://img.shields.io/badge/Hintergr%C3%BCnde-8B5CF6?style=flat-square" alt="Hintergründe"></picture> | Liegt der Wetter-Ort in einer anderen Zeitzone, passen Morgenrot, Sonne und Mond jetzt zu dessen Uhrzeit |
| <picture><img src="https://img.shields.io/badge/Plex-E5A00D?style=flat-square" alt="Plex"></picture> | Plex meldet sich nicht mehr ab, wenn plex.tv den Server kennt, er aber gerade nicht erreichbar ist |
| <picture><img src="https://img.shields.io/badge/Plex-E5A00D?style=flat-square" alt="Plex"></picture> | Ist der Plex-Server aus (NAS nachts aus), fragt Gimbo plex.tv nur noch einmal pro Stunde statt alle 5 Minuten |
| <picture><img src="https://img.shields.io/badge/Medienserver-14B8A6?style=flat-square" alt="Medienserver"></picture> | Wer sich neu anmeldet, während noch ein Abruf mit dem alten Zugang läuft, bleibt angemeldet (Jellyfin, Emby, Plex, Kodi) |
| <picture><img src="https://img.shields.io/badge/Medienserver-14B8A6?style=flat-square" alt="Medienserver"></picture> | Plex: „Erneut versuchen“ nach einem kurzen Netzfehler verlangt keinen neuen Code auf plex.tv/link |
| <picture><img src="https://img.shields.io/badge/Medienserver-14B8A6?style=flat-square" alt="Medienserver"></picture> | Kodi nimmt keinen Port über 65535 an; Quick Connect sagt nach fehlgeschlagener Anmeldung nicht mehr „Code abgelaufen“ |
| <picture><img src="https://img.shields.io/badge/Startseite-0EA5E9?style=flat-square" alt="Startseite"></picture> | Eine installierte App, die sich gerade nicht starten lässt, heißt nicht mehr „nicht installiert“ |
| <picture><img src="https://img.shields.io/badge/Sicherung-10B981?style=flat-square" alt="Sicherung"></picture> | Lässt sich die neueste Sicherung nicht öffnen, nimmt Gimbo die nächstältere |
| <picture><img src="https://img.shields.io/badge/Wetter-F59E0B?style=flat-square" alt="Wetter"></picture> | Der Ruhemodus über einer App lädt das Wetter selbst nach, statt es nach einigen Stunden auszublenden; die 5-Tage-Balken bleiben in ihrer Spur |
| <picture><img src="https://img.shields.io/badge/Home--Br%C3%BCcke-EF4444?style=flat-square" alt="Home-Brücke"></picture> | Ein im WLAN mitgeschnittener Home-Befehl lässt sich später nicht wiederholen (Home-Brücke 1.12) |
| <picture><img src="https://img.shields.io/badge/Kleinigkeiten-64748B?style=flat-square" alt="Kleinigkeiten"></picture> | Tests für Home-Taste, Zeitzone, Himmel, Wort-Uhr und Plex-Abmeldung; Fokus bleibt in der richtigen Auswahlreihe; ungenutzte Schrift und toter Code entfernt |

</details>

## 2.1.4

- Updates anderer Apps (z. B. SmartTube oder Jellyfin) erscheinen jetzt wie Gimbos eigenes Update als Knopf oben rechts auf der Startseite, auch wenn die App keine Kachel hat

## 2.1.3

- Die Einrichtung unter Windows erkennt die Sicherung auch, wenn ihr Name ein Leerzeichen hat („Sicherung (1).json“), und bleibt beim Umstieg auf den neuen Schlüssel nicht mehr bei „erst sichern“ hängen
- Die Home-Brücke schickt ihren Schlüssel nur noch an den Stick, der gerade selbst geantwortet hat, nie an eine alte Adresse (Home-Brücke 1.11)

<details>
<summary><picture><img align="absmiddle" src="https://cdn.jsdelivr.net/gh/Hiarni/Gimbo-Launcher@main/docs/badges/fix-de-8.svg" alt="8 Fehlerbehebungen – Liste anzeigen"></picture></summary>

<br>

| Bereich | Was jetzt besser ist |
|:--|:--|
| <picture><img src="https://img.shields.io/badge/Kodi-14B8A6?style=flat-square" alt="Kodi"></picture> | Nach einer Passwortänderung meldet Gimbo die Kodi-Anmeldung ab und sagt Bescheid, statt die alte Reihe für immer zu zeigen |
| <picture><img src="https://img.shields.io/badge/Jellyfin-8B5CF6?style=flat-square" alt="Jellyfin"></picture> | Eine IPv6-Adresse ohne eckige Klammern (z. B. fd00::5) funktioniert jetzt auch bei Jellyfin und Emby |
| <picture><img src="https://img.shields.io/badge/Leistung-F59E0B?style=flat-square" alt="Leistung"></picture> | Ist das Wetter ausgeschaltet, fragt Gimbo die Medienserver nur noch alle 5 statt alle 2 Minuten ab |
| <picture><img src="https://img.shields.io/badge/Leistung-F59E0B?style=flat-square" alt="Leistung"></picture> | „Zuletzt benutzt“ liest meist nur noch zwei Tage Verlauf statt vierzehn |
| <picture><img src="https://img.shields.io/badge/Updates-3B82F6?style=flat-square" alt="Updates"></picture> | Enthält ein Update-Hinweis selbst ein „·“, zeigt der Dialog trotzdem nur die eigene Sprache |
| <picture><img src="https://img.shields.io/badge/Handy--App-EC4899?style=flat-square" alt="Handy-App"></picture> | Ein Schritt, bei dem die Verbindung abreißt, wird rot statt grün abgehakt |
| <picture><img src="https://img.shields.io/badge/Handy--App-EC4899?style=flat-square" alt="Handy-App"></picture> | Heruntergeladene Dateien werden auch nach Abbruch oder Fehler wieder gelöscht |
| <picture><img src="https://img.shields.io/badge/Kleinigkeiten-64748B?style=flat-square" alt="Kleinigkeiten"></picture> | Ein Release erscheint nur noch, wenn alle Tests bestehen; neue Tests für Serveradressen, Wetterstunden und Update-Hinweise |

</details>

## 2.1.2

- Die Home-Brücke findet den Stick nach einer Neuinstallation von Gimbo von selbst wieder (Home-Brücke 1.10)
- Home vom Fernseher besser geschützt: Der Schlüssel der Brücke geht nicht mehr offen ins ganze WLAN, und ein Stick nimmt Home nur noch mit Schlüssel an. Die neue Home-Brücke kommt mit der Einrichtung auf den Fernseher

<details>
<summary><picture><img align="absmiddle" src="https://cdn.jsdelivr.net/gh/Hiarni/Gimbo-Launcher@main/docs/badges/fix-de-8.svg" alt="8 Fehlerbehebungen – Liste anzeigen"></picture></summary>

<br>

| Bereich | Was jetzt besser ist |
|:--|:--|
| <picture><img src="https://img.shields.io/badge/Plex-E5A00D?style=flat-square" alt="Plex"></picture> | Wurde das Gerät auf plex.tv entfernt, meldet Gimbo die Plex-Anmeldung ab, statt die alte Reihe für immer zu zeigen |
| <picture><img src="https://img.shields.io/badge/Jellyfin-8B5CF6?style=flat-square" alt="Jellyfin"></picture> | Eine von Hand eingegebene IPv6-Adresse bekommt den richtigen Port 8096 |
| <picture><img src="https://img.shields.io/badge/Handy--App-EC4899?style=flat-square" alt="Handy-App"></picture> | Lädt nur Dateien mit Gimbos Schlüssel, bevor sie beim Schlüsselwechsel die alte App entfernt |
| <picture><img src="https://img.shields.io/badge/Leistung-F59E0B?style=flat-square" alt="Leistung"></picture> | Kacheln und Karten bauen sich bei der Fokus-Animation und beim Navigieren nicht mehr in jedem Bild neu auf |
| <picture><img src="https://img.shields.io/badge/Leistung-F59E0B?style=flat-square" alt="Leistung"></picture> | Mond und Teilchen im Hintergrund legen nicht mehr in jedem Bild neue Objekte an |
| <picture><img src="https://img.shields.io/badge/Startseite-0EA5E9?style=flat-square" alt="Startseite"></picture> | Ohne Internet bleibt nach dem Ausblenden des alten Wetters kein leerer Platz mehr frei |
| <picture><img src="https://img.shields.io/badge/HDMI-EF4444?style=flat-square" alt="HDMI"></picture> | Meldet der Fernseher einen Eingang nicht mehr, schließt sich dessen Einstellungsseite, statt leer zu bleiben |
| <picture><img src="https://img.shields.io/badge/Kleinigkeiten-64748B?style=flat-square" alt="Kleinigkeiten"></picture> | Doppelte Formen im Wetter-Symbol und ein unbenutzter Schalter im PC-Skript entfernt |

</details>

## 2.1.1

- Umstieg auf den neuen Schlüssel jetzt auch auf Fire OS 5 und 6: Die Einrichtung fand dort die frische Sicherung nicht

<details>
<summary><picture><img align="absmiddle" src="https://cdn.jsdelivr.net/gh/Hiarni/Gimbo-Launcher@main/docs/badges/fix-de-1.svg" alt="1 Fehlerbehebung – Liste anzeigen"></picture></summary>

<br>

| Bereich | Was jetzt besser ist |
|:--|:--|
| <picture><img src="https://img.shields.io/badge/Einrichtung-F59E0B?style=flat-square" alt="Einrichtung"></picture> | Handy-App und PC-Einrichtung prüfen das Alter der Sicherung ohne „find -mmin“, das Fire OS 5 und 6 nicht kennen |

</details>

## 2.1.0

- Neuer, geheimer Signierschlüssel (der alte lag öffentlich im Repo): Gimbo, Home-Brücke, Stick-Kachel und Handy-App einmal neu installieren. Vorher in Gimbo „Zahnrad › System › Einstellungen sichern“, dann die Einrichtung erneut starten (siehe README)
- Nach einer Neuinstallation holt Gimbo eine vorhandene Sicherung beim ersten Start von selbst zurück
- Der Stick nimmt Home nur noch von der eigenen Home-Brücke an (koppelt sich mit der ersten, vergessen unter „Einrichtung prüfen“)

<details>
<summary><picture><img align="absmiddle" src="https://cdn.jsdelivr.net/gh/Hiarni/Gimbo-Launcher@main/docs/badges/fix-de-9.svg" alt="9 Fehlerbehebungen – Liste anzeigen"></picture></summary>

<br>

| Bereich | Was jetzt besser ist |
|:--|:--|
| <picture><img src="https://img.shields.io/badge/Weiterschauen-0EA5E9?style=flat-square" alt="Weiterschauen"></picture> | Titelbilder und Karten laden nicht mehr alle 5 Minuten grundlos neu, wenn ein einzelnes Bild dauerhaft fehlt |
| <picture><img src="https://img.shields.io/badge/Updates-3B82F6?style=flat-square" alt="Updates"></picture> | Wechsel zur GitHub-Version: Wird Gimbo während der Rückfrage beendet, installiert es die schon geladene Datei trotzdem |
| <picture><img src="https://img.shields.io/badge/Updates-3B82F6?style=flat-square" alt="Updates"></picture> | Ein gemeinsamer, getesteter Versionsvergleich für Gimbo und die anderen Apps |
| <picture><img src="https://img.shields.io/badge/Leistung-F59E0B?style=flat-square" alt="Leistung"></picture> | Bewegte Hintergründe bauen ihre Farbverläufe nicht mehr in jedem Bild neu (weniger Speicherdruck auf schwachen Sticks) |
| <picture><img src="https://img.shields.io/badge/Leistung-F59E0B?style=flat-square" alt="Leistung"></picture> | Das große Titelbild wird nach dem Verlassen der Reihe freigegeben (bis 8 MB weniger Speicher) |
| <picture><img src="https://img.shields.io/badge/HDMI-EF4444?style=flat-square" alt="HDMI"></picture> | Der HDMI-Knopf erscheint auch, wenn der Fernseher seine Eingänge erst spät meldet |
| <picture><img src="https://img.shields.io/badge/Einrichtung-F59E0B?style=flat-square" alt="Einrichtung"></picture> | Skripte und Handy-App erkennen den alten Schlüssel und installieren nur mit frischer Sicherung neu |
| <picture><img src="https://img.shields.io/badge/Handy--App-EC4899?style=flat-square" alt="Handy-App"></picture> | Fire OS 5: Die Installation wartet nicht mehr 30 Sekunden umsonst |
| <picture><img src="https://img.shields.io/badge/Kleinigkeiten-64748B?style=flat-square" alt="Kleinigkeiten"></picture> | Weniger Arbeit beim Navigieren, Release-Bau mit fest angehefteten GitHub-Bausteinen, aufgeräumter Code |

</details>

## 2.0.8

- Hintergründe bewegen sich beim Bedienen ruhig weiter, statt bei jedem Tastendruck kurz stehenzubleiben

<details>
<summary><picture><img align="absmiddle" src="https://cdn.jsdelivr.net/gh/Hiarni/Gimbo-Launcher@main/docs/badges/fix-de-1.svg" alt="1 Fehlerbehebung – Liste anzeigen"></picture></summary>

<br>

| Bereich | Was jetzt besser ist |
|:--|:--|
| <picture><img src="https://img.shields.io/badge/Hintergrund-D946EF?style=flat-square" alt="Hintergrund"></picture> | Kein feines Gitter mehr in den Hintergründen: das kleine Himmelsbild wird nicht mehr gedithert, bevor es auf den Bildschirm hochgerechnet wird |

</details>

## 2.0.7

- Neuer Hintergrund „Tageszeit & Wetter“: der Himmel der Tageszeit, dazu das Wetter vor Ort mit ziehenden Wolken, Regen, Schnee, Nebel und sanftem Wetterleuchten bei Gewitter; bei klarem Himmel wandert die Sonne über den Tag, nachts der Mond in seiner echten Phase

## 2.0.6

- Titelbild im Hintergrund (Weiterschauen, Neu hinzugefügt) in voller Bildschirmauflösung, wenn die Weichzeichnung aus ist: scharf statt aufgezogen

## 2.0.5

- Findet die Home-Brücke, die Handy-App oder die PC-Einrichtung den Stick nicht, nennen sie jetzt die häufige Ursache: Der Router lässt WLAN-Geräte nicht untereinander sprechen (bei der FRITZ!Box „Aktive WLAN-Geräte dürfen untereinander kommunizieren“)

## 2.0.4

- App-Updates: Apps aus dem Amazon Appstore (z. B. Jellyfin) lassen sich mit einem Klick auf die GitHub-Version umstellen, danach kommen ihre Updates über Gimbo; ein Update darüber lässt Android wegen der anderen Signatur nicht zu

<details>
<summary><picture><img align="absmiddle" src="https://cdn.jsdelivr.net/gh/Hiarni/Gimbo-Launcher@main/docs/badges/fix-de-1.svg" alt="1 Fehlerbehebung – Liste anzeigen"></picture></summary>

<br>

| Bereich | Was jetzt besser ist |
|:--|:--|
| <picture><img src="https://img.shields.io/badge/Updates-3B82F6?style=flat-square" alt="Updates"></picture> | Apps aus dem Appstore zeigten ein Update, das nach dem Download mit „anders signiert“ scheiterte: jetzt kein Update-Abzeichen mehr, stattdessen der Wechsel mit Hinweis |

</details>

## 2.0.3

- Neues App-Icon: eigene Farbe und großes Motiv (Violett mit vier Kacheln), auch als Kachel auf der Fire-TV-Startseite und auf der Einrichtungsseite

## 2.0.2

- Gründliche Fehlersuche: Home-Taste, Menüs und Anmeldung bei Jellyfin, Emby und Plex verlässlicher; nach dem Schließen eines Menüs steht der Fokus wieder auf dem Knopf oben rechts
- Updates kommen auch an, wenn GitHub „zu viele Abrufe“ meldet; Strg+C in der PC-Einrichtung gibt den Fernseher jetzt auch unter Windows wirklich frei

<details>
<summary><picture><img align="absmiddle" src="https://cdn.jsdelivr.net/gh/Hiarni/Gimbo-Launcher@main/docs/badges/fix-de-22.svg" alt="22 Fehlerbehebungen – Liste anzeigen"></picture></summary>

<br>

| Bereich | Was jetzt besser ist |
|:--|:--|
| <picture><img src="https://img.shields.io/badge/Home-8B5CF6?style=flat-square" alt="Home"></picture> | Home gleich nachdem Gimbo von selbst nach vorne kam (Zurück aus Jellyfin, Home über die Brücke) wurde manchmal verschluckt, man blieb auf der Amazon-Startseite |
| <picture><img src="https://img.shields.io/badge/Home-8B5CF6?style=flat-square" alt="Home"></picture> | Startete die Home-Erkennung im Hintergrund neu, konnte ein früheres Home ein zweites Mal auslösen |
| <picture><img src="https://img.shields.io/badge/Bedienung-EF4444?style=flat-square" alt="Bedienung"></picture> | Nach dem Schließen von Einstellungen, Alle Apps, Eingängen oder Update steht der Fokus wieder auf dem Knopf oben rechts statt unten auf einer Kachel |
| <picture><img src="https://img.shields.io/badge/Bedienung-EF4444?style=flat-square" alt="Bedienung"></picture> | Kachel mit gehaltener Taste verschieben: Auf langsamen Sticks gingen Schritte verloren |
| <picture><img src="https://img.shields.io/badge/Bedienung-EF4444?style=flat-square" alt="Bedienung"></picture> | Dasselbe Menü gleich noch einmal geöffnet (z. B. Alle Apps aus der Einblendung) beginnt frisch oben statt mit dem alten Zustand |
| <picture><img src="https://img.shields.io/badge/Hintergrund-D946EF?style=flat-square" alt="Hintergrund"></picture> | „Eigenes Bild“ gewählt und die Bildauswahl abgebrochen: Der bisherige Hintergrund bleibt, statt ohne Bild auf „Bild“ zu stehen |
| <picture><img src="https://img.shields.io/badge/Hintergrund-D946EF?style=flat-square" alt="Hintergrund"></picture> | Läuft eine andere App, weckt der bewegte Hintergrund Gimbo nicht mehr viermal pro Sekunde |
| <picture><img src="https://img.shields.io/badge/Weiterschauen-14B8A6?style=flat-square" alt="Weiterschauen"></picture> | Ist nur „Neu hinzugefügt“ an, wird eine abgelaufene Jellyfin- oder Emby-Anmeldung erkannt, statt für immer den alten Stand zu zeigen |
| <picture><img src="https://img.shields.io/badge/Anmeldung-E5A00D?style=flat-square" alt="Anmeldung"></picture> | Zurück während der Anmeldung bei Jellyfin, Emby oder Plex: Die Reihe geht trotzdem an, statt angemeldet, aber leer zu bleiben |
| <picture><img src="https://img.shields.io/badge/Anmeldung-E5A00D?style=flat-square" alt="Anmeldung"></picture> | Passwortfelder melden sich der Tastatur als Passwort: Sie merkt es sich nicht und schlägt es nicht vor |
| <picture><img src="https://img.shields.io/badge/Anmeldung-E5A00D?style=flat-square" alt="Anmeldung"></picture> | Eine Serveradresse mit großem Anfangsbuchstaben („Http://…“) wird erkannt |
| <picture><img src="https://img.shields.io/badge/Updates-3B82F6?style=flat-square" alt="Updates"></picture> | Das Gimbo-Update kommt auch an, wenn GitHub „zu viele Abrufe“ meldet (häufig an DS-Lite-Anschlüssen), dann eben ohne Notizen |
| <picture><img src="https://img.shields.io/badge/Updates-3B82F6?style=flat-square" alt="Updates"></picture> | App-Updates: Eine App ohne Release auf GitHub meldete ständig „Keine Verbindung zu GitHub“ und ließ alle 20 Minuten neu suchen |
| <picture><img src="https://img.shields.io/badge/Wetter_%26_Uhr-0EA5E9?style=flat-square" alt="Wetter & Uhr"></picture> | Stundenvorhersage in der Nacht der Zeitumstellung nicht mehr um eine Stunde verschoben |
| <picture><img src="https://img.shields.io/badge/Wetter_%26_Uhr-0EA5E9?style=flat-square" alt="Wetter & Uhr"></picture> | Wetter-Ort: Eine schnelle zweite Suche zeigt nicht mehr die Treffer der ersten |
| <picture><img src="https://img.shields.io/badge/Wetter_%26_Uhr-0EA5E9?style=flat-square" alt="Wetter & Uhr"></picture> | Uhr: Die Zeitzone des Wetter-Orts gilt nur noch, wenn das System sicher auf seiner Werkseinstellung steht; Fotos im Ruhemodus zeigen westlich von UTC den richtigen Monat |
| <picture><img src="https://img.shields.io/badge/PC--Einrichtung-F59E0B?style=flat-square" alt="PC-Einrichtung"></picture> | Windows: Strg+C gibt die Verbindung zum Fernseher jetzt wirklich frei, auch während der Gerätesuche |
| <picture><img src="https://img.shields.io/badge/PC--Einrichtung-F59E0B?style=flat-square" alt="PC-Einrichtung"></picture> | Mac und Linux: Strg+C bricht die Einrichtung ab, statt beim nächsten Gerät weiterzumachen, und gibt alle Verbindungen frei |
| <picture><img src="https://img.shields.io/badge/Handy--App-EC4899?style=flat-square" alt="Handy-App"></picture> | Fire OS 5: Nach der Übertragung meldete die Handy-App fälschlich „Installation fehlgeschlagen“ |
| <picture><img src="https://img.shields.io/badge/Home--Br%C3%BCcke-10B981?style=flat-square" alt="Home-Brücke"></picture> | Ab Android 11 sieht die Brücke auch Apps aus dem Play Store: Wird vom Stick-Eingang direkt eine App geöffnet, geht Home nicht mehr an den Stick |
| <picture><img src="https://img.shields.io/badge/Home--Br%C3%BCcke-10B981?style=flat-square" alt="Home-Brücke"></picture> | Der angezeigte adb-Befehl für die Bedienungshilfe klappt in der Eingabeaufforderung, in PowerShell und in bash |
| <picture><img src="https://img.shields.io/badge/Kleinigkeiten-64748B?style=flat-square" alt="Kleinigkeiten"></picture> | Wurde ein Release gelöscht, legt der Ablauf es auf dem vorhandenen Tag neu an; Speicher für Bildgrößen wächst nicht mehr über Monate; Neustart-Zähler der Home-Erkennung am Boot-Zähler |

</details>

## 2.0.1

- Einrichtung zuverlässiger: Handy-App und PC-Skripte geben die Verbindung zum Fire TV bei jedem Abbruch frei und laden Gimbo auch dann, wenn GitHub „zu viele Abrufe“ meldet
- Einrichtungsseite läuft auch im alten Silk-Browser (Fire OS 5) und sagt am iPhone oder iPad, welcher Weg stattdessen geht

<details>
<summary><picture><img align="absmiddle" src="https://cdn.jsdelivr.net/gh/Hiarni/Gimbo-Launcher@main/docs/badges/fix-de-12.svg" alt="12 Fehlerbehebungen – Liste anzeigen"></picture></summary>

<br>

| Bereich | Was jetzt besser ist |
|:--|:--|
| <picture><img src="https://img.shields.io/badge/Einrichtung-F59E0B?style=flat-square" alt="Einrichtung"></picture> | Fehlte nur „Updates aus der App“ (auf manchem alten Fire OS gar nicht freigebbar), öffnete sich die Einrichtung immer wieder und meldete nie „Fertig“ |
| <picture><img src="https://img.shields.io/badge/Handy--App-EC4899?style=flat-square" alt="Handy-App"></picture> | „Abbrechen“ beendete die Verbindung zum Fernseher nicht: Sie lief unsichtbar weiter und blockierte ihn, denn Fire OS erlaubt nur eine |
| <picture><img src="https://img.shields.io/badge/Handy--App-EC4899?style=flat-square" alt="Handy-App"></picture> | Antwortete der Fernseher nicht mehr (eingeschlafen, WLAN weg), wartete jeder weitere Schritt noch einmal die volle Zeit |
| <picture><img src="https://img.shields.io/badge/Handy--App-EC4899?style=flat-square" alt="Handy-App"></picture> | Ein schon aktuelles Gimbo wird nicht noch einmal installiert |
| <picture><img src="https://img.shields.io/badge/Handy--App-EC4899?style=flat-square" alt="Handy-App"></picture> | Beim Warten auf „Zulassen“ gibt es „Abbrechen“; antwortet unter einer eingegebenen IP nichts, kommt eine klare Meldung und die IP bleibt stehen |
| <picture><img src="https://img.shields.io/badge/Handy--App-EC4899?style=flat-square" alt="Handy-App"></picture> | Drehen des Handys oder Wechsel in den Dunkelmodus brach die laufende Einrichtung ab; ein beschädigter ADB-Schlüssel wird neu erzeugt |
| <picture><img src="https://img.shields.io/badge/Downloads-0EA5E9?style=flat-square" alt="Downloads"></picture> | Handy-App und PC-Skripte laden ohne GitHub-API: kein Abbruch mehr, wenn GitHub „zu viele Abrufe“ meldet (häufig an DS-Lite-Anschlüssen) |
| <picture><img src="https://img.shields.io/badge/PC--Einrichtung-3B82F6?style=flat-square" alt="PC-Einrichtung"></picture> | Strg+C oder ein Fehler ließ die Verbindung zum Fernseher offen; gefundene Geräte, die nicht passen, blieben verbunden |
| <picture><img src="https://img.shields.io/badge/PC--Einrichtung-3B82F6?style=flat-square" alt="PC-Einrichtung"></picture> | Installationsfehler werden mit Grund angezeigt; am Mac hängt die Gerätesuche nicht mehr an Adressen ohne Antwort |
| <picture><img src="https://img.shields.io/badge/Einrichtungsseite-10B981?style=flat-square" alt="Einrichtungsseite"></picture> | Lief im alten Silk-Browser (Fire OS 5) nicht; der Fokusrahmen ist mit der Fernbedienung sichtbar, „Kopieren“ klappt auch ohne Zugriff auf die Zwischenablage |
| <picture><img src="https://img.shields.io/badge/Einrichtungsseite-10B981?style=flat-square" alt="Einrichtungsseite"></picture> | Am iPhone oder iPad stand der Terminal-Befehl für den Mac, jetzt ein klarer Hinweis; unter Windows ein Hinweis zur Download-Warnung des Browsers („Beibehalten“) |
| <picture><img src="https://img.shields.io/badge/Downloads-0EA5E9?style=flat-square" alt="Downloads"></picture> | Scheiterte beim Release kurz das Hochladen, fehlten Dateien; jetzt bis zu drei Versuche, und alte Releases werden auch beim Nachreichen entfernt |

</details>

## 2.0.0

- Einrichten ohne PC: Die neue Handy-App „Gimbo Einrichtung“ findet den Fire TV im WLAN und richtet alles ein
- Einrichtungsseite hiarni.github.io/Gimbo-Launcher: zeigt am Handy, PC oder Fire TV gleich den passenden Weg, am Fire TV (Downloader) lädt sie Gimbo direkt
- Gimbo führt selbst durch die Einrichtung: drei Schritte mit QR-Code, Knopf zu den Entwickleroptionen und Stand, der sich laufend aktualisiert; beim ersten Start öffnet sie sich von selbst
- Einrichtung am PC ohne Rückfrage: Sie sucht weiter, bis der Fire TV auftaucht, und sagt dabei, was zu tun ist
- Meldung „Fertig eingerichtet“, sobald die Home-Taste zu Gimbo führt

## 1.24.3

- „Nebeneinander“: Von Weiterschauen nach rechts geht es wieder immer zum ersten Eintrag von „Neu hinzugefügt“

<details>
<summary><picture><img align="absmiddle" src="https://cdn.jsdelivr.net/gh/Hiarni/Gimbo-Launcher@main/docs/badges/fix-de-1.svg" alt="1 Fehlerbehebung – Liste anzeigen"></picture></summary>

<br>

| Bereich | Was jetzt besser ist |
|:--|:--|
| <picture><img src="https://img.shields.io/badge/Weiterschauen-0EA5E9?style=flat-square" alt="Weiterschauen"></picture> | War man in „Neu hinzugefügt“ am Ende und dann bei den Kacheln, sprang der nächste Wechsel von Weiterschauen nach rechts wieder ans Ende statt zum ersten Eintrag |

</details>

## 1.24.2

- Gründlich durchgeprüft: Fehler bei Fokus, Updates, Meldungen, Sicherung und Einrichtung behoben, weniger Speicherverbrauch auf schwachen Sticks
- „Nebeneinander“: Zwischen Weiterschauen und „Neu hinzugefügt“ hin und zurück bleibt jede Reihe, wo sie war

<details>
<summary><picture><img align="absmiddle" src="https://cdn.jsdelivr.net/gh/Hiarni/Gimbo-Launcher@main/docs/badges/fix-de-17.svg" alt="17 Fehlerbehebungen – Liste anzeigen"></picture></summary>

<br>

| Bereich | Was jetzt besser ist |
|:--|:--|
| <picture><img src="https://img.shields.io/badge/Weiterschauen-0EA5E9?style=flat-square" alt="Weiterschauen"></picture> | „Nebeneinander“: Beim Wechsel nach rechts sprang die linke Reihe an den Anfang; jetzt bleibt sie stehen, und zurück geht es zur zuletzt gewählten Karte |
| <picture><img src="https://img.shields.io/badge/Weiterschauen-0EA5E9?style=flat-square" alt="Weiterschauen"></picture> | Fällt die gewählte Karte beim Aktualisieren weg (fertig gesehen), bleibt der Fokus auf der Nachbarkarte statt zu den Kacheln zu springen |
| <picture><img src="https://img.shields.io/badge/Einstellungen-F59E0B?style=flat-square" alt="Einstellungen"></picture> | Uhr- und Wetter-Stil: Von „Flächen“ nach unten ging es zu Stil 1, der sofort als Vorschau erschien; jetzt zum eingestellten Stil |
| <picture><img src="https://img.shields.io/badge/Home-8B5CF6?style=flat-square" alt="Home"></picture> | Fire-TV-Einstellungen per Alexa oder über die Startseite (Fire OS 8): Auf langsamen Geräten legte sich Gimbo manchmal darüber |
| <picture><img src="https://img.shields.io/badge/Updates-3B82F6?style=flat-square" alt="Updates"></picture> | App-Updates, die anders signiert sind als die installierte App (z. B. aus dem Amazon Appstore), wurden täglich angeboten und vergeblich geladen |
| <picture><img src="https://img.shields.io/badge/Updates-3B82F6?style=flat-square" alt="Updates"></picture> | Nach dem Installieren bleibt keine APK-Kopie mehr im Speicher; abgebrochene Installationen werden beim nächsten Versuch weggeräumt |
| <picture><img src="https://img.shields.io/badge/Updates-3B82F6?style=flat-square" alt="Updates"></picture> | Stand die Uhr beim letzten Prüfen vor, setzte die automatische Update-Suche aus, bis die Zeit aufgeholt hatte |
| <picture><img src="https://img.shields.io/badge/Jellyfin-8B5CF6?style=flat-square" alt="Jellyfin"></picture> | Scheitert „Nächste Folge“ am Server dauerhaft (z. B. eine kaputte Serie), aktualisiert sich Weiterschauen trotzdem |
| <picture><img src="https://img.shields.io/badge/Jellyfin-8B5CF6?style=flat-square" alt="Jellyfin"></picture> | Abgelaufene Anmeldung: Die Meldung kam doppelt, bei Emby zusätzlich ein falsches „Jellyfin-Anmeldung abgelaufen“; eine fehlerhafte Antwort bricht die Serversuche nicht mehr ab |
| <picture><img src="https://img.shields.io/badge/Kodi-3B82F6?style=flat-square" alt="Kodi"></picture> | Meldet Kodi einen Fehler (z. B. gemeinsame Bibliothek offline), bleibt die bisherige Reihe statt einer leeren |
| <picture><img src="https://img.shields.io/badge/Sicherung-10B981?style=flat-square" alt="Sicherung"></picture> | Nach dem Wiederherstellen erscheinen Reihen und Sprache sofort (statt nach bis zu 5 Minuten), die Zeitzone wird wie beim Einstellen angepasst |
| <picture><img src="https://img.shields.io/badge/Leistung-F59E0B?style=flat-square" alt="Leistung"></picture> | Fotos im Ruhemodus und das scharfe Zwischenbild hinter weichen Hintergründen verdrängen die Kartenbilder nicht mehr aus dem Speicher |
| <picture><img src="https://img.shields.io/badge/Leistung-F59E0B?style=flat-square" alt="Leistung"></picture> | „Zuletzt genutzt“ prüft nur so viele Apps, wie die Reihe zeigt; beim Aufwachen wird zuerst nur die letzte Viertelstunde abgefragt |
| <picture><img src="https://img.shields.io/badge/Einrichtung-F59E0B?style=flat-square" alt="Einrichtung"></picture> | Skript für macOS/Linux: Fehlte die Launcher-APK im Release, konnte die Home-Brücke auf dem Fire TV landen; jetzt zählt nur der genaue Dateiname |
| <picture><img src="https://img.shields.io/badge/Einrichtung-F59E0B?style=flat-square" alt="Einrichtung"></picture> | Die Freigabe für den Bildschirmschoner steht in der Prüfung und in der Anleitung von Hand; vorhandene Bedienungshilfen bleiben beim Einrichten der Brücke sicher erhalten |
| <picture><img src="https://img.shields.io/badge/Kleinigkeiten-64748B?style=flat-square" alt="Kleinigkeiten"></picture> | „1 Foto gefunden“ statt „1 Fotos gefunden“; bei „Neu hinzugefügt“ von Emby nennt „… ist nicht installiert“ jetzt Emby |
| <picture><img src="https://img.shields.io/badge/Kleinigkeiten-64748B?style=flat-square" alt="Kleinigkeiten"></picture> | Ein kurzer Ausfall eines Paket-Servers lässt den Release-Build nicht mehr scheitern; README-Pfade und Datenschutz ergänzt |

</details>

## 1.24.1

- Geht der Fokus in die Reihen, rücken Kacheln und Reihen unter die kleine Uhr nach, statt eine Lücke zu lassen; Uhr klein/groß gleitet flüssiger
- Weiterschauen in den Einstellungen nach Diensten gegliedert: „Neu hinzugefügt“ steht eingerückt unter Jellyfin, die Dienste sind durch feine Linien getrennt

<details>
<summary><picture><img align="absmiddle" src="https://cdn.jsdelivr.net/gh/Hiarni/Gimbo-Launcher@main/docs/badges/fix-de-4.svg" alt="4 Fehlerbehebungen – Liste anzeigen"></picture></summary>

<br>

| Bereich | Was jetzt besser ist |
|:--|:--|
| <picture><img src="https://img.shields.io/badge/Startseite-0EA5E9?style=flat-square" alt="Startseite"></picture> | Mit Fokus in Weiterschauen blieb unter der verkleinerten Uhr eine große Lücke; Kacheln und Reihen gleiten jetzt mit nach oben, Größen bleiben gleich |
| <picture><img src="https://img.shields.io/badge/Startseite-0EA5E9?style=flat-square" alt="Startseite"></picture> | Die Uhr wird beim Verkleinern nicht mehr in jedem Bild neu gesetzt, sondern als Ebene skaliert: flüssiger auf schwachen Sticks, am Ende wieder scharf |
| <picture><img src="https://img.shields.io/badge/Einstellungen-F59E0B?style=flat-square" alt="Einstellungen"></picture> | Der Regler für die Anzahl von „Neu hinzugefügt“ stand doppelt; jetzt nur noch unter „Einträge je Reihe“ neben dem für Weiterschauen |
| <picture><img src="https://img.shields.io/badge/Einstellungen-F59E0B?style=flat-square" alt="Einstellungen"></picture> | Die Auswahl von Hintergrund, Uhr- und Wetter-Stil beginnt beim eingestellten Eintrag statt beim zuletzt angesehenen (der sofort als Vorschau erschien) |

</details>

## 1.24.0

- **Neu hinzugefügt:** neue, noch nicht gesehene Filme und Folgen aus Jellyfin (oder Emby), wahlweise neben Weiterschauen, als eigene Reihe oder per Umschalter; als Plakate oder Querformat; die Anzahl für Weiterschauen und Neu hinzugefügt getrennt per Schieberegler (1–30)
- **Eigene Fotos im Ruhemodus:** aus der Fotobibliothek von Jellyfin oder den Bildern am Fire TV, mit Album und Datum
- **Gimbo als Bildschirmschoner von Fire OS:** der Ruhemodus erscheint dann auch über Apps, zum Beispiel bei einem pausierten Film
- **App-Updates:** SmartTube und Jellyfin aus ihren GitHub-Releases aktuell halten, mit Hinweis auf der Kachel und Installation per Klick
- **Speicher im Blick:** *Einrichtung prüfen* zeigt freien Platz und die Apps, die am meisten belegen; einstellbare Fläche hinter den Reihen
- Einstellungen nach Wichtigkeit geordnet (Kacheln, Weiterschauen, Aussehen, Ruhemodus, Updates, System, Sicherung); schnellerer Start auf dem Stick (1,3 statt 4 Sekunden), Zurück aus Apps führt sofort zu Gimbo

<details>
<summary><picture><img align="absmiddle" src="https://cdn.jsdelivr.net/gh/Hiarni/Gimbo-Launcher@main/docs/badges/fix-de-4.svg" alt="4 Fehlerbehebungen – Liste anzeigen"></picture></summary>

<br>

| Bereich | Was jetzt besser ist |
|:--|:--|
| <picture><img src="https://img.shields.io/badge/Zur%C3%BCck--Taste-3B82F6?style=flat-square" alt="Zurück-Taste"></picture> | Manche Apps (z. B. Jellyfin) und die Fire-TV-Einstellungen kehren mit Zurück zur Amazon-Startseite zurück, ohne dass Fire OS einen Start meldet; Gimbo erkennt das jetzt und ist in einer halben Sekunde da (ohne 5-Sekunden-Sperre) |
| <picture><img src="https://img.shields.io/badge/Fl%C3%BCssig-10B981?style=flat-square" alt="Flüssig"></picture> | Der bewegte Hintergrund rechnet auf kleinerer Fläche (knapp halbe Last), der Kaltstart auf dem Stick dauert 1,3 statt rund 4 Sekunden |
| <picture><img src="https://img.shields.io/badge/Weiterschauen-0EA5E9?style=flat-square" alt="Weiterschauen"></picture> | Nebeneinander stehende Reihen enden sauber an der Trennlinie, ohne angeschnittene oder überlappende Karten |
| <picture><img src="https://img.shields.io/badge/Ruhemodus-EC4899?style=flat-square" alt="Ruhemodus"></picture> | Ohne Fotos (keine Fotobibliothek, kein Zugriff) zeigt der Ruhemodus die Weiterschauen-Bilder statt eines schwarzen Bildschirms; die Einstellungen sagen, wie viele Fotos gefunden wurden |

</details>

## 1.23.5

- Deutlich flüssiger auf Fire-TV-Fernsehern: Der bewegte Hintergrund wird nicht mehr auf dem Haupt-Thread gerechnet (auf dem Xiaomi vorher jedes Bild ruckelig, jetzt keines)
- Gründliche Fehlersuche: Apps per Fernbedienungstaste oder Alexa bleiben offen, Weiterschauen verliert bei Netzproblemen keine Einträge mehr, Home-Brücke achtet auf HDMI-CEC

<details>
<summary><picture><img align="absmiddle" src="https://cdn.jsdelivr.net/gh/Hiarni/Gimbo-Launcher@main/docs/badges/fix-de-8.svg" alt="8 Fehlerbehebungen – Liste anzeigen"></picture></summary>

<br>

| Bereich | Was jetzt besser ist |
|:--|:--|
| <picture><img src="https://img.shields.io/badge/Fl%C3%BCssig-10B981?style=flat-square" alt="Flüssig"></picture> | Der bewegte Hintergrund brauchte auf dem Haupt-Thread rund 30 ms je Bild; jetzt wird er nebenher gerechnet, Bedienung und Animation bleiben flüssig |
| <picture><img src="https://img.shields.io/badge/Home--Taste-3B82F6?style=flat-square" alt="Home-Taste"></picture> | Startet man während der Einblendung nach Home eine App per Fernbedienungstaste (z. B. Netflix) oder Alexa, holt Gimbo sie nicht mehr nach 5 Sekunden zurück |
| <picture><img src="https://img.shields.io/badge/Home--Taste-3B82F6?style=flat-square" alt="Home-Taste"></picture> | Wird der Fernseher per Cast oder Alexa mit einer App geweckt, bleibt sie vorne; Hochfahren, Einschalten und Updates stören sich bei der Prüfung nicht mehr gegenseitig |
| <picture><img src="https://img.shields.io/badge/Weiterschauen-0EA5E9?style=flat-square" alt="Weiterschauen"></picture> | Plex meldet sich bei einem Internetausfall nicht mehr ab; Kodi und Jellyfin verlieren bei einem fehlgeschlagenen Abruf keine Serien oder nächsten Folgen mehr |
| <picture><img src="https://img.shields.io/badge/Uhr-14B8A6?style=flat-square" alt="Uhr"></picture> | Wer wirklich in New York lebt, behält seine Zeit; mit ausgeschaltetem Wetter keine fremde Zeitzone; Wochentage und Ziffern unabhängig von Zeitzone und Systemsprache |
| <picture><img src="https://img.shields.io/badge/Ruhemodus-EC4899?style=flat-square" alt="Ruhemodus"></picture> | Ein eigenes Hintergrundfoto wandert mit dem Einbrennschutz mit, und die Diashow zeigt zu einem neuen Titel nie das Bild des vorigen |
| <picture><img src="https://img.shields.io/badge/Bedienung-F59E0B?style=flat-square" alt="Bedienung"></picture> | Mit arabischer oder hebräischer Systemsprache lassen sich Reihen wieder bedienen; japanische und chinesische Texte in Auswahlknöpfen in voller Größe; lange Schalter-Texte werden nicht abgeschnitten |
| <picture><img src="https://img.shields.io/badge/Home--Br%C3%BCcke-8B5CF6?style=flat-square" alt="Home-Brücke"></picture> | Weckt ein anderes Gerät den Fernseher per HDMI-CEC, bleibt dessen Eingang; wer nach dem Einschalten schon auf der Startseite bedient, wird nicht mehr zum Stick umgeschaltet |

</details>

## 1.23.4

- Nach einem Neustart von Stick und Fernseher kommt Gimbo zuverlässig nach vorne, und die Home-Brücke schaltet den Fernseher auch nach dem Hochfahren auf den Stick

<details>
<summary><picture><img align="absmiddle" src="https://cdn.jsdelivr.net/gh/Hiarni/Gimbo-Launcher@main/docs/badges/fix-de-2.svg" alt="2 Fehlerbehebungen – Liste anzeigen"></picture></summary>

<br>

| Bereich | Was jetzt besser ist |
|:--|:--|
| <picture><img src="https://img.shields.io/badge/Hochfahren-F59E0B?style=flat-square" alt="Hochfahren"></picture> | Nach einem Neustart hielt sich Gimbo noch für „vorne“, weil der Stick den Stand von vor dem Neustart meldete; jetzt zählt nur, was seit dem Hochfahren vorne war |
| <picture><img src="https://img.shields.io/badge/Home--Br%C3%BCcke-8B5CF6?style=flat-square" alt="Home-Brücke"></picture> | Stand die Startseite des Fernsehers schon, bevor die Brücke lief, schaltete sie nach dem Hochfahren nicht auf den Stick |

</details>

## 1.23.3

- Richtige Uhrzeit auch auf Fernsehern, die nach jedem Neustart auf die Zeitzone New York zurückfallen (z. B. Xiaomi mit Fire OS 8): Gimbo nimmt dann die Zeitzone des Wetter-Orts

<details>
<summary><picture><img align="absmiddle" src="https://cdn.jsdelivr.net/gh/Hiarni/Gimbo-Launcher@main/docs/badges/fix-de-3.svg" alt="3 Fehlerbehebungen – Liste anzeigen"></picture></summary>

<br>

| Bereich | Was jetzt besser ist |
|:--|:--|
| <picture><img src="https://img.shields.io/badge/Uhr-14B8A6?style=flat-square" alt="Uhr"></picture> | Fällt der Fernseher nach dem Neustart auf New York zurück, stimmt Gimbos Uhr trotzdem (Zeitzone des Wetter-Orts, auch vor dem ersten Wetter-Abruf) |
| <picture><img src="https://img.shields.io/badge/Uhr-14B8A6?style=flat-square" alt="Uhr"></picture> | Uhr, Tageszeit-Hintergründe und Ruhemodus folgen einer Zeitzonen-Umstellung sofort |
| <picture><img src="https://img.shields.io/badge/Update-F59E0B?style=flat-square" alt="Update"></picture> | Nach einem Update per Einrichtung oder ADB kommt Gimbo zurück, wenn nur die Amazon-Startseite vorne ist; eine laufende App bleibt |

</details>

## 1.23.2

- Gimbo ist nach dem Einschalten und nach dem Hochfahren zuverlässig und schnell vorne, auch wenn Fire OS dabei die Amazon-Startseite zeigt
- Home-Brücke und Kachel „Fire TV Stick“ mit gestochen scharfen Kacheln in jeder Größe und Symbolen im Gimbo-Stil

<details>
<summary><picture><img align="absmiddle" src="https://cdn.jsdelivr.net/gh/Hiarni/Gimbo-Launcher@main/docs/badges/fix-de-5.svg" alt="5 Fehlerbehebungen – Liste anzeigen"></picture></summary>

<br>

| Bereich | Was jetzt besser ist |
|:--|:--|
| <picture><img src="https://img.shields.io/badge/Einschalten-3B82F6?style=flat-square" alt="Einschalten"></picture> | Nach dem Aufwachen (z. B. Fernseher an per HDMI) bleibt nicht mehr die Amazon-Startseite stehen, Gimbo kommt nach wenigen Sekunden |
| <picture><img src="https://img.shields.io/badge/Hochfahren-F59E0B?style=flat-square" alt="Hochfahren"></picture> | Nach einem Neustart prüft Gimbo mehrmals, ob die Amazon-Startseite sich wieder nach vorne geschoben hat; eine schon gestartete App bleibt |
| <picture><img src="https://img.shields.io/badge/Uhr-14B8A6?style=flat-square" alt="Uhr"></picture> | Die Uhr übernimmt eine geänderte Zeitzone spätestens nach einer Minute, auch wenn der Fernseher die Umstellung nicht meldet |
| <picture><img src="https://img.shields.io/badge/Kacheln-8B5CF6?style=flat-square" alt="Kacheln"></picture> | Banner und Symbole der Home-Brücke und der Kachel „Fire TV Stick“ in allen Bildschirmdichten statt einer Größe, dadurch nicht mehr pixelig |
| <picture><img src="https://img.shields.io/badge/Men%C3%BCs-0EA5E9?style=flat-square" alt="Menüs"></picture> | Auswahlknöpfe trennen Wörter nicht mehr mitten drin (z. B. „Transparent“), die Schrift wird stattdessen passend kleiner |

</details>

## 1.23.1

- Wichtig für ältere Fire TVs: Gimbo startet wieder auf Fire OS 5 (stürzte seit 1.21.2 beim Start ab), dazu eine gründliche Abschlussprüfung von Einrichtung, Home-Brücke und Darstellung

<details>
<summary><picture><img align="absmiddle" src="https://cdn.jsdelivr.net/gh/Hiarni/Gimbo-Launcher@main/docs/badges/fix-de-10.svg" alt="10 Fehlerbehebungen – Liste anzeigen"></picture></summary>

<br>

| Bereich | Was jetzt besser ist |
|:--|:--|
| <picture><img src="https://img.shields.io/badge/Fire_OS_5-EF4444?style=flat-square" alt="Fire OS 5"></picture> | Gimbo stürzt auf Fire OS 5 nicht mehr beim Start ab; neue Android-Funktionen ohne Abfrage brechen künftig schon den Build ab |
| <picture><img src="https://img.shields.io/badge/Einrichtung-F59E0B?style=flat-square" alt="Einrichtung"></picture> | Die Windows-Einrichtung bricht bei noch nicht freigegebenen Geräten nicht mehr ab, der Mac/Linux-Einzeiler mit IP läuft wieder durch |
| <picture><img src="https://img.shields.io/badge/Einrichtung-F59E0B?style=flat-square" alt="Einrichtung"></picture> | Ehrliche Meldung, wenn ein Gerät nicht fertig wurde; die Freigabe-Prüfung stimmt; andere Geräte im Netz (z. B. NAS) werden schnell übersprungen; Git Bash findet Geräte |
| <picture><img src="https://img.shields.io/badge/Home--Br%C3%BCcke-8B5CF6?style=flat-square" alt="Home-Brücke"></picture> | Beim Einschalten nur von der Startseite des Fernsehers zum Stick; Apps, Cast oder andere HDMI-Geräte bleiben, ein Home-Druck bricht ab |
| <picture><img src="https://img.shields.io/badge/Home--Br%C3%BCcke-8B5CF6?style=flat-square" alt="Home-Brücke"></picture> | Den Stick im Netz wählt nur die Einrichtungsseite, die Kachel „Fire TV Stick“ findet den Eingang auch ohne Einrichtung |
| <picture><img src="https://img.shields.io/badge/Bilder-EC4899?style=flat-square" alt="Bilder"></picture> | Hochformat-Fotos werden scharf übernommen; beschädigte Einstellungen löschen keine eigenen Bilder mehr |
| <picture><img src="https://img.shields.io/badge/Ruhemodus-14B8A6?style=flat-square" alt="Ruhemodus"></picture> | Beim Bildwechsel steht nicht mehr kurz das Logo des vorigen Films |
| <picture><img src="https://img.shields.io/badge/Weiterschauen-0EA5E9?style=flat-square" alt="Weiterschauen"></picture> | Mit Unschärfe „Aus“ ist das Titelbild in voller Auflösung |
| <picture><img src="https://img.shields.io/badge/Hintergr%C3%BCnde-10B981?style=flat-square" alt="Hintergründe"></picture> | Schnee, Glühwürmchen und Luftblasen ohne Ruck alle 90 Sekunden, weniger Rechenaufwand auf schwachen Sticks |
| <picture><img src="https://img.shields.io/badge/Sprachen-3B82F6?style=flat-square" alt="Sprachen"></picture> | Lange Übersetzungen werden in Menüzeilen und Auswahlknöpfen nicht mehr abgeschnitten, Datum nach Region (z. B. en-GB), Unschärfe-Stufen und „Heute“ passen sprachlich |

</details>

## 1.23.0

- Einrichtung mit einem Klick: `Gimbo-Einrichtung.cmd` doppelklicken (Mac/Linux: eine Zeile im Terminal), sie findet Fire TV und Fernseher im Heimnetz selbst und richtet alles ein; die Home-Brücke wählt Eingang und Stick selbst
- Neun neue Hintergründe mit Themen: Retro, Galaxie, Kino, Stadion, Tiefsee, Winter, Kirschblüte, Sommernacht und Gruselnacht, teils mit Schnee, Blüten, Glühwürmchen, Luftblasen oder Scheinwerfern
- Unschärfe des Titelbilds hinter Weiterschauen einstellbar (aus, leicht, mittel, stark), jetzt standardmäßig leicht

## 1.22.0

- Ruhemodus mit Filmlogo: Statt des Titels als Text steht das Logo des Films oder der Serie unter der Uhr (Jellyfin, Emby, Kodi und Plex, wenn der Server eins hat)
- Android-TV-Fernseher mit Stick: Die Home-Brücke schaltet beim Einschalten direkt auf den Stick, dazu die Kachel „Fire TV Stick“ für die Lieblings-Apps des Fernsehers
- Zweite gründliche Fehlerprüfung: eigene Bilder, Home-Taste, Bedienung und Leistung auf schwachen Sticks verbessert

<details>
<summary><picture><img align="absmiddle" src="https://cdn.jsdelivr.net/gh/Hiarni/Gimbo-Launcher@main/docs/badges/fix-de-14.svg" alt="14 Fehlerbehebungen – Liste anzeigen"></picture></summary>

<br>

| Bereich | Was jetzt besser ist |
|:--|:--|
| <picture><img src="https://img.shields.io/badge/Bilder-EC4899?style=flat-square" alt="Bilder"></picture> | Große Fotos (12–16 MP) als Hintergrund bringen ältere Sticks nicht mehr zum Absturz |
| <picture><img src="https://img.shields.io/badge/Bilder-EC4899?style=flat-square" alt="Bilder"></picture> | Hochformat-Fotos erscheinen richtig gedreht |
| <picture><img src="https://img.shields.io/badge/Bilder-EC4899?style=flat-square" alt="Bilder"></picture> | Bilder mit durchsichtigem Hintergrund bleiben durchsichtig, doppeltes OK beim Auswählen löscht kein Bild mehr, eine Meldung erscheint, wenn sich ein Bild nicht laden lässt |
| <picture><img src="https://img.shields.io/badge/Sicherung-10B981?style=flat-square" alt="Sicherung"></picture> | Ersetzte Bilder und Reste alter Sicherungen werden aufgeräumt; beschädigte Einstellungen werden zur Rettung beiseitegelegt statt still überschrieben |
| <picture><img src="https://img.shields.io/badge/Home-8B5CF6?style=flat-square" alt="Home"></picture> | Home wird nicht mehr gelegentlich verschluckt, wenn direkt danach eine weitere Systemmeldung kommt |
| <picture><img src="https://img.shields.io/badge/Home-8B5CF6?style=flat-square" alt="Home"></picture> | Eine in der Einblendung gewählte Ansicht (z. B. Alle Apps) taucht nach erneutem Home nicht später unerwartet auf |
| <picture><img src="https://img.shields.io/badge/Home-8B5CF6?style=flat-square" alt="Home"></picture> | Einstellungen aus der Einblendung verschlucken kein weiteres Home; ist Gimbo schon offen, schließt der verspätete Start keine Menüs mehr |
| <picture><img src="https://img.shields.io/badge/Leistung-F59E0B?style=flat-square" alt="Leistung"></picture> | Die Uhr stimmt nach dem Standby sofort |
| <picture><img src="https://img.shields.io/badge/Leistung-F59E0B?style=flat-square" alt="Leistung"></picture> | Hintergründe und Ruhemodus rechnen nicht weiter, solange der Fire-OS-Bildschirmschoner darüber liegt; der Ruhemodus zeichnet sparsamer |
| <picture><img src="https://img.shields.io/badge/Leistung-F59E0B?style=flat-square" alt="Leistung"></picture> | Weniger Arbeit bei jedem Tastendruck und im Hintergrund: die Home-Erkennung liest nur noch Systemmeldungen, keine doppelten Bild-Downloads |
| <picture><img src="https://img.shields.io/badge/Bedienung-3B82F6?style=flat-square" alt="Bedienung"></picture> | Beim Verschieben bleibt die Kachel immer ganz im Bild |
| <picture><img src="https://img.shields.io/badge/Bedienung-3B82F6?style=flat-square" alt="Bedienung"></picture> | Nach einem Sprachwechsel oder dem Umbenennen eines HDMI-Eingangs bleibt der Fokus auf der Zeile |
| <picture><img src="https://img.shields.io/badge/Weiterschauen-0EA5E9?style=flat-square" alt="Weiterschauen"></picture> | Beim Einrichten eines Servers nimmt die Suche dem Adressfeld nicht mehr den Fokus, die getippte Adresse bleibt nach einem Fehler erhalten |
| <picture><img src="https://img.shields.io/badge/Weiterschauen-0EA5E9?style=flat-square" alt="Weiterschauen"></picture> | Die Diashow im Ruhemodus nutzt die Bilder in voller Größe statt der kleinen Kartenbilder |

</details>

## 1.21.2

- Gründliche Fehlerprüfung des ganzen Launchers: Ruhemodus, Tageszeit-Hintergrund, Plex, Kodi und Sicherung arbeiten zuverlässiger, der Ruhemodus braucht auf schwachen Sticks deutlich weniger Leistung

<details>
<summary><picture><img align="absmiddle" src="https://cdn.jsdelivr.net/gh/Hiarni/Gimbo-Launcher@main/docs/badges/fix-de-13.svg" alt="13 Fehlerbehebungen – Liste anzeigen"></picture></summary>

<br>

| Bereich | Was jetzt besser ist |
|:--|:--|
| <picture><img src="https://img.shields.io/badge/Ruhemodus-14B8A6?style=flat-square" alt="Ruhemodus"></picture> | Bleibt ein Menü offen (z. B. die Plex-Anmeldung) oder wird eine Kachel verschoben, bleibt der Bildschirm nicht mehr endlos an |
| <picture><img src="https://img.shields.io/badge/Ruhemodus-14B8A6?style=flat-square" alt="Ruhemodus"></picture> | Die Uhr gleitet beim Wechsel des Bildtitels weich weiter, statt zu springen |
| <picture><img src="https://img.shields.io/badge/Ruhemodus-14B8A6?style=flat-square" alt="Ruhemodus"></picture> | Wetter, das älter als 6 Stunden ist, wird ausgeblendet |
| <picture><img src="https://img.shields.io/badge/Ruhemodus-14B8A6?style=flat-square" alt="Ruhemodus"></picture> | Aufwachen lässt den Fokus, wo er war (z. B. in Weiterschauen); die Startseite wird darunter nicht mehr mitgezeichnet |
| <picture><img src="https://img.shields.io/badge/Hintergrund-EC4899?style=flat-square" alt="Hintergrund"></picture> | „Tageszeit“ folgt den echten Sonnenzeiten statt fest 7 und 18 Uhr |
| <picture><img src="https://img.shields.io/badge/Plex-E5A00D?style=flat-square" alt="Plex"></picture> | Kein Abmelden mehr, wenn plex.tv nur kurz nicht erreichbar ist |
| <picture><img src="https://img.shields.io/badge/Kodi-3B82F6?style=flat-square" alt="Kodi"></picture> | Zugangsdaten gehen nur noch an Kodi, nicht an andere Dienste auf demselben Gerät; Abmelden nimmt sie wirklich zurück |
| <picture><img src="https://img.shields.io/badge/Kodi-3B82F6?style=flat-square" alt="Kodi"></picture> | Die Verbindung erkennt Kodi sicher, Adressen mit „http://“ oder Port werden angenommen |
| <picture><img src="https://img.shields.io/badge/Weiterschauen-0EA5E9?style=flat-square" alt="Weiterschauen"></picture> | Vorschaubilder, die es nicht gibt, werden nicht mehr alle 5 Minuten neu angefragt |
| <picture><img src="https://img.shields.io/badge/Sicherung-10B981?style=flat-square" alt="Sicherung"></picture> | Ist der Speicher voll, bleibt die alte Sicherung heil; unter Fire OS 8 behält die Datei ihren Namen |
| <picture><img src="https://img.shields.io/badge/Jellyfin-8B5CF6?style=flat-square" alt="Jellyfin"></picture> | Quick Connect bietet nach einem Fehler einen neuen Code an, statt endlos zu warten |
| <picture><img src="https://img.shields.io/badge/Kleinigkeiten-64748B?style=flat-square" alt="Kleinigkeiten"></picture> | „Hell“ im Ruhemodus wird als gewählt angezeigt, „Name“ im Kachel-Menü ist übersetzt, „Alphabetisch sortieren“ lässt Einstellungen und HDMI vorne |
| <picture><img src="https://img.shields.io/badge/Kleinigkeiten-64748B?style=flat-square" alt="Kleinigkeiten"></picture> | Der Regen-Stil zeigt bei Schnee das Schnee-Symbol, die Home-Einblendung ist auch ohne Kacheln bedienbar |

</details>

## 1.21.1

- Ruhemodus als echter Bildschirmschoner: Uhr, Wetter und Bildtitel gleiten ständig langsam über den ganzen Bildschirm, die Diashow zoomt und schwenkt sanft, so bleibt nichts lange an derselben Stelle

## 1.21.0

- Ruhemodus mit eigenen Einstellungen: Hintergrund (Schwarz, gewählter Hintergrund oder Diashow aus Weiterschauen), Helligkeit, nachts dunkler, Wetter, Einbrennschutz und wann sich der Bildschirm abschaltet, dazu „Jetzt ansehen“
- Einrichtung in einem Schritt: Ein Skript für Windows und Mac/Linux installiert Gimbo samt allen Freigaben, „Einrichtung prüfen“ zeigt im Launcher, was noch fehlt
- Läuft auf allen Fire-OS-Versionen ab Fire OS 5, auf Stick, Cube und Fire-TV-Fernsehern; Wetter und Updates klappen auch auf älteren Geräten

<details>
<summary><picture><img align="absmiddle" src="https://cdn.jsdelivr.net/gh/Hiarni/Gimbo-Launcher@main/docs/badges/fix-de-5.svg" alt="5 Fehlerbehebungen – Liste anzeigen"></picture></summary>

<br>

| Bereich | Was jetzt besser ist |
|:--|:--|
| <picture><img src="https://img.shields.io/badge/Einrichtung-F59E0B?style=flat-square" alt="Einrichtung"></picture> | Der Hinweis „Home-Taste einrichten“ erscheint auch auf Fire OS 6 und 7, wenn die Einblendung fehlt |
| <picture><img src="https://img.shields.io/badge/Netz-3B82F6?style=flat-square" alt="Netz"></picture> | Fire OS 5 und 6 merken, wenn das Netz nach dem Einschalten kommt (keine hängende Offline-Anzeige mehr) |
| <picture><img src="https://img.shields.io/badge/HDMI-EF4444?style=flat-square" alt="HDMI"></picture> | Eingänge auch auf älteren Fire-TV-Fernsehern, ohne Absturz bei eigenen Eingangsnamen |
| <picture><img src="https://img.shields.io/badge/Home--Br%C3%BCcke-8B5CF6?style=flat-square" alt="Home-Brücke"></picture> | Auf Android-TV-Fernsehern bis Android 6 kein Absturz mehr beim Öffnen |
| <picture><img src="https://img.shields.io/badge/Verbindungen-10B981?style=flat-square" alt="Verbindungen"></picture> | Fehlende Wurzelzertifikate (z. B. Let's Encrypt) bringt Gimbo mit, die Prüfung bleibt so streng wie bisher |

</details>

## 1.20.1

- Fehlerbehebungen für Uhr und Weiterschauen

<details>
<summary><picture><img align="absmiddle" src="https://cdn.jsdelivr.net/gh/Hiarni/Gimbo-Launcher@main/docs/badges/fix-de-2.svg" alt="2 Fehlerbehebungen – Liste anzeigen"></picture></summary>

<br>

| Bereich | Was jetzt besser ist |
|:--|:--|
| <picture><img src="https://img.shields.io/badge/Uhr-F59E0B?style=flat-square" alt="Uhr"></picture> | Eine geänderte Zeitzone übernimmt die Uhr sofort, nicht erst nach einem Neustart |
| <picture><img src="https://img.shields.io/badge/Weiterschauen-14B8A6?style=flat-square" alt="Weiterschauen"></picture> | Vorschaubilder laden nach einem Verbindungsabbruch zum Server von selbst nach |

</details>

## 1.20.0

- Neue Hintergründe: Ozean, Lavendel, Wüste, Mitternacht und Neon, die bisherigen kräftiger und lebendiger
- Tageszeit folgt jetzt dem echten Sonnenstand, von der Sternennacht über Sonnenaufgang und blauen Himmel bis zum Abendrot
- Hintergrund-Auswahl mit Vorschaubildern: beim Durchgehen sofort zu sehen, OK übernimmt, Zurück verwirft
- Flüssigere Bedienung: der Hintergrund hält beim Navigieren still, Bilder für Weiterschauen laden kleiner und gezielter

<details>
<summary><picture><img align="absmiddle" src="https://cdn.jsdelivr.net/gh/Hiarni/Gimbo-Launcher@main/docs/badges/fix-de-12.svg" alt="12 Fehlerbehebungen – Liste anzeigen"></picture></summary>

<br>

| Bereich | Was jetzt besser ist |
|:--|:--|
| <picture><img src="https://img.shields.io/badge/Home-8B5CF6?style=flat-square" alt="Home"></picture> | Zweimal Home bei offener Einblendung: Sie bleibt, bis der Launcher wirklich da ist |
| <picture><img src="https://img.shields.io/badge/Home-8B5CF6?style=flat-square" alt="Home"></picture> | Ein Start im Hintergrund hält den Launcher nach Home nicht mehr auf |
| <picture><img src="https://img.shields.io/badge/Einrichtung-F59E0B?style=flat-square" alt="Einrichtung"></picture> | Fire OS 8 ohne Overlay-Freigabe: Statt sich zu schließen, zeigt der Launcher den Einrichtungshinweis |
| <picture><img src="https://img.shields.io/badge/Vorschau-EC4899?style=flat-square" alt="Vorschau"></picture> | Home während der Vorschau von Uhr, Wetter oder Hintergrund verwirft sie, statt sie zu speichern |
| <picture><img src="https://img.shields.io/badge/Updates-3B82F6?style=flat-square" alt="Updates"></picture> | Nach einer fehlgeschlagenen Suche nicht mehr bei jedem Home erneut fragen |
| <picture><img src="https://img.shields.io/badge/Updates-3B82F6?style=flat-square" alt="Updates"></picture> | Ein abgebrochenes Update holt den Launcher später nicht mehr unerwartet nach vorne |
| <picture><img src="https://img.shields.io/badge/Sicherung-10B981?style=flat-square" alt="Sicherung"></picture> | Die alte Datei verschwindet erst, wenn die neue fertig geschrieben ist |
| <picture><img src="https://img.shields.io/badge/Plex-E5A00D?style=flat-square" alt="Plex"></picture> | Kein Abmelden mehr bei einer einzelnen abgelehnten Anfrage, stattdessen neuer Zugang |
| <picture><img src="https://img.shields.io/badge/Weiterschauen-14B8A6?style=flat-square" alt="Weiterschauen"></picture> | Kein Flackern des Titel-Hintergrunds, gleichzeitige Abrufe überschreiben keinen neueren Stand |
| <picture><img src="https://img.shields.io/badge/Hintergrund-D946EF?style=flat-square" alt="Hintergrund"></picture> | Eigenes Bild lädt nach dem Ruhemodus nicht neu und blitzt nicht mehr auf |
| <picture><img src="https://img.shields.io/badge/Zuletzt_genutzt-0EA5E9?style=flat-square" alt="Zuletzt genutzt"></picture> | App-Banner aktualisieren sich nach App-Updates |
| <picture><img src="https://img.shields.io/badge/Kleinigkeiten-64748B?style=flat-square" alt="Kleinigkeiten"></picture> | Veraltetes Wetter lässt keine Lücke mehr, HDMI-Eingänge auf sehr alten Fire-TV-Fernsehern ohne Absturz |

</details>

## 1.19.0

- Nach Home springt der Launcher nicht mehr zurück, wenn man in der Einblendung schon eine App, die Einstellungen oder Alle Apps gewählt hat
- Apps in Alle Apps deinstallieren: OK lang halten › Deinstallieren
- Neu: Gimbo Home-Brücke für Android-TV-Fernseher mit Fire TV Stick, damit Home dort den Gimbo auf dem Stick öffnet (siehe README)

## 1.18.0

- Apps in der App-Übersicht umbenennen: OK lang halten › Umbenennen; der Name gilt auch bei „Zuletzt genutzt“ und neuen Kacheln
- HDMI-Eingänge auf Wunsch nur mit eigenem Namen, ohne „HDMI 2“ daneben (Eingänge einstellen › Anschluss beim Namen zeigen)
- Updates bleiben nicht mehr bei „Suche …“ oder „Lädt …“ hängen, wenn man die Seitenleiste vorher schließt
- Sicherung unter Fire OS 8 zuverlässiger, auf Wunsch auch nach einer Neuinstallation wiederherstellbar (siehe README)
- Kleinere Korrekturen: Zurück am HDMI-Eingang, Bilder großer Kodi-Mediatheken sparsamer geladen, Hinweis zur Home-Taste unter Fire OS 8

## 1.17.0

- Neu für Fire-TV-Fernseher: HDMI-Eingänge direkt im Launcher wählen, umbenennen, ausblenden und als Kachel auf die Startseite legen
- Fire-TV-Einstellungen öffnen sich wieder zuverlässig, auch per Alexa und unter Fire OS 8
- „Einstellungen“ in der App-Übersicht öffnet auf allen Geräten die Fire-TV-Einstellungen

## 1.16.2

- Hintergründe glatt und ohne Rauschen
- Update-Knopf mit weichem Leuchten statt kantigem Rahmen
- Reihen-Überschrift „Weiterschauen“ mit der Quelle klein daneben, Texte auf jedem Hintergrund gut lesbar

## 1.16.1

- Schärfere Schrift bei Uhr und Wetter, auch in größerer Einstellung und wenn die Weiterschauen-Reihen Platz brauchen
- App-Icons und Banner werden nicht mehr gestaucht

## 1.16.0

- Neues App-Icon, auch als Kachel in der App-Reihe von Fire OS

## 1.15.4

- Nach dem Einschalten holt sich der Launcher nicht mehr nach vorne, wenn schon eine App läuft
- Neue Einstellung: nach Home zur ersten Kachel

## 1.15.3

- Neue Versionen erscheinen schneller: Prüfung nach jedem Update sofort und danach alle 3 Stunden

## 1.15.2

- Banner im Fire-TV-Menü wird wieder angezeigt

## 1.15.1

- Updates sind oben rechts als farbiger Knopf deutlich sichtbar

## 1.15.0

- Weiterschauen für Jellyfin, Plex, Emby und Kodi, jede Quelle als eigene Reihe
- Neue Reihe „Zuletzt genutzt“ mit Apps wie Netflix, Disney+ oder Prime Video
- Reihen sortierbar und einzeln abschaltbar, die Startseite scrollt bei mehreren Reihen nach unten

## 1.14.3

- Neuer Banner im Fire-TV-Menü, passend zum Launcher

## 1.14.2

- Startet schneller: Fire OS kompiliert den Launcher nach jedem Update im Standby von selbst vorab

## 1.14.1

- Weiterschauen: erster Eintrag nach dem Einschalten nicht mehr abgeschnitten
- Kacheln und Karten bleiben beim Blättern ganz sichtbar

## 1.14.0

- Updates direkt im Launcher: automatisch oder von Hand, mit Neuerungen vor der Installation
- Markenhinweis in den Lizenzen in jeder Sprache

## 1.13.0

- Neue Sprache: Russisch
- Windangaben und Einheiten in jeder Sprache

## 1.12.0

- Neue Sprachen: Französisch, Spanisch, Italienisch, Portugiesisch, Niederländisch, Polnisch, Japanisch
- Wortuhr und Datum in jeder Sprache
- Sprachauswahl als eigene Liste in den Einstellungen

## 1.11.1

- Home-Taste: Übersicht-Knopf immer da, kein Festhängen oben rechts
- Weiterschauen zeigt neue Titel sofort vorne
- Wetter in der Zeit des Orts, Ortssuche in der App-Sprache
- Abgelaufene Jellyfin-Anmeldung wird gemeldet

## 1.11.0

- Erste Veröffentlichung
- Uhr, Wetter und Apps als Kacheln auf einer Seite
- Weiterschauen vom eigenen Jellyfin-Server
- Deutsch und Englisch
