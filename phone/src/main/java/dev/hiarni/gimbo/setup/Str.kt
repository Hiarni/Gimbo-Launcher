package dev.hiarni.gimbo.setup

import java.util.Locale

// Texte auf Deutsch oder Englisch (nach der Sprache des Handys). Kurz und ohne Fachwörter: jeder soll's sofort verstehen.
object Str {
    var german = Locale.getDefault().language == "de"

    private fun t(de: String, en: String) = if (german) de else en

    val title get() = t("Gimbo Einrichtung", "Gimbo Setup")
    val lead get() = t("Richtet den Gimbo Launcher auf deinem Fire TV ein. Dauert etwa 2 Minuten.", "Sets up Gimbo Launcher on your Fire TV. Takes about 2 minutes.")

    val before get() = t("Vorher am Fernseher", "First, on the TV")
    val adbOn get() = t("ADB-Debugging einschalten", "Turn on ADB debugging")
    val step1 get() = t("Einstellungen › Mein Fire TV › Info", "Settings › My Fire TV › About")
    val step2 get() = t("7× auf den Namen drücken (z. B. „Fire TV Stick“), bis „Du bist jetzt Entwickler“ erscheint", "Press the name 7 times (e.g. “Fire TV Stick”) until “You are now a developer” appears")
    val step3 get() = t("Zurück › Entwickleroptionen › ADB-Debugging: An", "Back › Developer options › ADB debugging: On")
    val olderHint get() = t("Bei älteren Fire TVs sind die Entwickleroptionen schon da.", "Older Fire TVs already show the developer options.")
    val androidTvHint get() = t("Android-TV-Fernseher: Einstellungen › System › Info: 7× auf „Build“, dann Entwickleroptionen › USB-Debugging: An.", "Android TV sets: Settings › System › About: press “Build” 7 times, then Developer options › USB debugging: On.")
    val sameWifi get() = t("Handy und Fernseher im selben WLAN", "Phone and TV on the same Wi-Fi")
    val search get() = t("Fire TV suchen", "Find Fire TV")

    val searching get() = t("Suche im WLAN …", "Searching your Wi-Fi …")

    val noWifi get() = t("Kein WLAN", "No Wi-Fi")
    val noWifiText get() = t("Verbinde das Handy mit demselben WLAN wie den Fernseher.", "Connect your phone to the same Wi-Fi as the TV.")
    val again get() = t("Nochmal versuchen", "Try again")

    val notFound get() = t("Kein Fire TV gefunden", "No Fire TV found")
    val check1 get() = t("Ist ADB-Debugging am Fernseher an?", "Is ADB debugging on?")
    val check2 get() = t("Ist das Handy im selben WLAN?", "Is the phone on the same Wi-Fi?")
    val check3 get() = t("Ist der Fernseher an (nicht im Standby)?", "Is the TV on (not in standby)?")
    val check4 get() = t("Ist gerade ein PC mit dem Fernseher verbunden? Dann dort trennen.", "Is a computer connected to the TV right now? Disconnect it there.")
    val check5 get() = t("Erlaubt der Router, dass WLAN-Geräte untereinander kommunizieren? (FRITZ!Box: WLAN › Sicherheit)", "Does the router let Wi-Fi devices talk to each other? (FRITZ!Box: Wi-Fi › Security)")
    val searchAgain get() = t("Nochmal suchen", "Search again")
    val orIp get() = t("Oder die Adresse eingeben", "Or enter the address")
    val ipLabel get() = t("IP-Adresse des Fernsehers", "TV's IP address")
    val ipWhere get() = t("Steht am Fire TV unter Einstellungen › Mein Fire TV › Info › Netzwerk", "On the Fire TV under Settings › My Fire TV › About › Network")
    val connect get() = t("Verbinden", "Connect")

    val nowOnTv get() = t("Jetzt am Fernseher", "Now on the TV")
    val allowText get() = t("Es erscheint „USB-Debugging zulassen?“", "You'll see “Allow USB debugging?”")
    val allowStep1 get() = t("Haken setzen bei „Von diesem Computer immer zulassen“", "Tick “Always allow from this computer”")
    val allowStep2 get() = t("„OK“ wählen", "Choose “OK”")
    val continueWithout get() = t("Weiter ohne die anderen", "Continue without the others")

    val waitingAllow get() = t("Wartet auf „Zulassen“ …", "Waiting for “Allow” …")
    val ready get() = t("Bereit", "Ready")
    val noAllow get() = t("Nicht zugelassen", "Not allowed")
    val busy get() = t("Abgelehnt – ist ein PC verbunden?", "Refused – is a computer connected?")
    val notSupported get() = t("Kein Fire TV – übersprungen", "Not a Fire TV – skipped")
    val bridgeSkipped get() = t("Fernseher – nur mit Fire TV nötig", "TV set – only needed with a Fire TV")

    val loading get() = t("Neueste Version laden", "Downloading the latest version")
    val transfer get() = t("Auf den Fernseher übertragen und installieren", "Copying to the TV and installing")
    val alreadyCurrent get() = t("Schon aktuell", "Already up to date")
    val grants get() = t("Freigaben setzen", "Setting permissions")
    val compile get() = t("Für schnellen Start vorbereiten (dauert etwas)", "Preparing for a fast start (takes a moment)")
    val starting get() = t("Gimbo starten", "Starting Gimbo")
    val bridgeInstall get() = t("Home-Brücke installieren", "Installing the Home bridge")
    val bridgeSetup get() = t("Home-Brücke einschalten", "Turning on the Home bridge")
    val tileInstall get() = t("Kachel „Fire TV Stick“ installieren", "Installing the “Fire TV Stick” tile")

    val homeButton get() = t("Home-Taste", "Home button")
    val overlay get() = t("Einblendung nach Home", "Overlay after Home")
    val updates get() = t("Updates aus der App", "Updates from the app")
    val inputDetection get() = t("Eingangserkennung", "Input detection")
    val accessibility get() = t("Bedienungshilfe", "Accessibility service")

    val done get() = t("Fertig!", "Done!")
    val doneText get() = t("Drück am Fernseher die Home-Taste – jetzt öffnet sich Gimbo.", "Press Home on the remote – Gimbo opens now.")
    val doneBridge get() = t("Am Fernseher ist jetzt die Home-Brücke offen: dort kurz Eingang und Stick prüfen.", "The Home bridge is now open on the TV: check the input and stick there.")
    val keepApp get() = t("Behalte die App: Nach einem Fire-OS-Update einfach nochmal starten.", "Keep the app: after a Fire OS update, just run it again.")
    val partly get() = t("Fast fertig", "Almost done")
    val partlyText get() = t("Nicht alles hat geklappt. Starte die Einrichtung einfach nochmal.", "Not everything worked. Just run the setup again.")
    val close get() = t("Schließen", "Close")

    val failed get() = t("Das hat nicht geklappt", "That didn't work")
    val notSigned get() = t("Die Dateien auf GitHub tragen keine gültige Gimbo-Signatur und werden nicht installiert.", "The files on GitHub don't carry a valid Gimbo signature and won't be installed.")
    val noInternet get() = t("Keine Verbindung zu GitHub. Ist das Handy online?", "Can't reach GitHub. Is the phone online?")
    val rateLimited get() = t("GitHub nimmt von diesem Anschluss gerade keine weiteren Anfragen an. Bitte in einer Stunde nochmal versuchen.", "GitHub isn't accepting more requests from this connection right now. Please try again in an hour.")
    val nothingAllowed get() = t("Am Fernseher wurde nichts zugelassen. Nochmal versuchen und dort „OK“ drücken.", "Nothing was allowed on the TV. Try again and press “OK” there.")
    val noFireTv get() = t("Nur ein Android-TV-Fernseher gefunden. Die Home-Brücke braucht einen Fire TV im selben WLAN: Ist er an und ADB-Debugging eingeschaltet?", "Only an Android TV television was found. The Home bridge needs a Fire TV on the same Wi-Fi: is it on with ADB debugging enabled?")
    val ipNoAnswer get() = t("Unter {0} antwortet kein Gerät mit ADB-Debugging.", "No device with ADB debugging answers at {0}.")
    val cancel get() = t("Abbrechen", "Cancel")
    val nothingSupported get() = t("Die gefundenen Geräte sind keine Fire TVs.", "The devices found are not Fire TVs.")
    val installFailed get() = t("Installation fehlgeschlagen", "Installation failed")
    val backupFirst get() = t(
        "Neuer Schlüssel: Gimbo muss einmal neu installiert werden. Erst am Fernseher in Gimbo: Zahnrad › System › Einstellungen sichern, dann hier noch einmal.",
        "New signing key: Gimbo has to be reinstalled once. First on the TV in Gimbo: gear › System › Back up settings, then try again here.",
    )
    val backAgain get() = t("App bitte offen lassen. Nochmal Zurück bricht ab.", "Please keep the app open. Press Back again to cancel.")
    val keepOpen get() = t("App bitte offen lassen", "Please keep the app open")
}
