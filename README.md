# Getränke-Zähler

Web-App für Veranstaltungen. Jeder Gast zählt seine Getränke selbst auf dem Handy.
Der Admin sieht, wer was getrunken hat, und korrigiert Fehler.

## Funktionen

**Gäste**
- Registrieren und anmelden (Benutzername + Passwort, optional mit Einladungscode).
- Neue Gäste warten auf Freigabe durch den Admin. Erst danach können sie buchen. Die Seite wechselt nach der Freigabe von selbst.
- Bestenliste ganz oben auf der Seite: Wer im laufenden Event am meisten Bier und am meisten Mischgetränke hatte. Aktualisiert sich alle 10 Sekunden.
- Für jedes Getränk einen großen **+**-Knopf. Es gibt **kein Minus**.
- Eigene Anzahl sehen. Die Summe in Euro erscheint erst nach dem Ende des Events.
- Schutz gegen Doppel-Tipp (0,8 Sekunden).
- Läuft im Browser. Gäste können die Seite zum Startbildschirm hinzufügen (siehe [App aufs Telefon bringen](#app-aufs-telefon-bringen)).

**Events**
- Der Admin startet ein Event mit Namen, z. B. „Sommerfest 2026“. Der Name steht oben auf jeder Seite.
- Buchen geht nur, solange ein Event läuft. Jedes Event startet bei null.
- Zum Beenden trägt der Admin Kontoinhaber, IBAN und optional einen PayPal.me-Link ein und tippt auf „Fertig“.
- Danach ist die Liste fest. Niemand kann mehr buchen oder korrigieren.
- Aus Versehen beendet? Mit **„Event wieder öffnen“** geht es weiter, solange kein neues Event läuft.
- Ein neues Event versteckt die Abrechnung des alten für die Gäste. Die App warnt dich vor dem Start.
- Tab **Event** → **Alle Events**: Jedes Event, auch alte, mit Summe und Anzahl „bezahlt“.
- Ein Event öffnen: Jede Person mit Endsumme und aufklappbarer Getränkeliste. Mit einem Haken markierst du „bezahlt“. Ein Fenster fragt nach dem Betrag: „Ja, genau“ oder ein anderer Betrag. Mehr gilt als Spende, weniger lässt den Rest offen. „Bezahlt“ oben zeigt das tatsächlich eingenommene Geld inklusive Spenden. Kommen nach dem Haken Getränke dazu, ist der Rest wieder offen.
- **Erinnerung kopieren:** Bei offenem Betrag kopiert der Knopf einen fertigen Text mit Eventname, Jahr, Betrag, Bankdaten und PayPal-Link. Den Text schickst du z. B. per WhatsApp.
- **Inventur:** Unten in jedem Event trägst du pro Getränk ein, wie viele tatsächlich weg sind. Die App zeigt pro Getränk und gesamt, wie viele fehlen, ohne abgerechnet zu sein.
- Der Verwendungszweck enthält Eventname, Jahr und Name, z. B. „Getränke Sommerfest 2026 Max“. Steht das Jahr schon im Namen, kommt es nicht doppelt.
- Innerhalb von 10 Sekunden sehen alle Gäste ihre Abrechnung:
  - Was sie getrunken haben und was es kostet.
  - Einen QR-Code für die Überweisung („GiroCode“). Die Banking-App füllt damit Empfänger, IBAN, Betrag und Verwendungszweck aus.
  - Alle Bankdaten mit Knopf zum Kopieren.
  - Einen PayPal-Knopf mit dem fertigen Betrag.

**Admin**
- Übersicht: Tabelle Person × Getränk mit **+** und **−**. Aktualisiert sich alle 5 Sekunden.
- Summen pro Person, pro Getränk und gesamt.
- Getränke anlegen, umbenennen, Preis ändern, deaktivieren, löschen. Gäste sehen nur aktive Getränke.
- Jedes Getränk gehört zu einer Kategorie: **Bier**, **Mischgetränk**, **Alkoholfrei** oder **Sonstiges**. Die Bestenliste zählt nur Bier und Mischgetränke.
- Neue Gäste freigeben (Tab **Personen**). Die Übersicht zeigt einen Hinweis, sobald jemand wartet.
- Bestenliste für alle Gäste ein- oder ausschalten (Tab **Event**). Admins sehen sie immer.
- Preisänderungen gelten nur für neue Buchungen.
- Personen verwalten: Admin-Rechte geben, Passwort neu setzen, löschen. Beim Löschen entfernt die App auch alle Buchungen dieser Person. Das geht nur, wenn die Person keine offenen Beträge hat.
- Protokoll: jede Buchung des aktuellen Events mit Uhrzeit. Ein Minus löscht nichts, es markiert die Buchung.
- CSV-Export des aktuellen Events für Excel (Trennzeichen `;`, Beträge mit Komma).

## Lokal starten

Voraussetzung: Node.js 20 oder neuer.

```bash
npm install
```

```bash
ADMIN_USERNAME=admin ADMIN_PASSWORD=geheim123 npm start
```

Dann im Browser `http://localhost:3000` öffnen.

Tests:

```bash
npm test
```

## Einstellungen (Umgebungsvariablen)

| Variable | Zweck |
|---|---|
| `ADMIN_USERNAME`, `ADMIN_PASSWORD` | Legt den Start-Admin an, solange es keinen Admin gibt. Ohne diese Werte wird die erste registrierte Person Admin. |
| `REGISTRATION_CODE` | Optional. Gäste brauchen diesen Code zum Registrieren. |
| `PORT` | Port des Servers. Standard: `3000`. |
| `DATABASE_URL` | Adresse der Turso-Datenbank, z. B. `libsql://name-konto.turso.io`. Ohne Wert nutzt die App eine lokale Datei. |
| `DATABASE_AUTH_TOKEN` | Zugangs-Token für Turso. |
| `DB_FILE` | Pfad zur lokalen SQLite-Datei, falls `DATABASE_URL` fehlt. Standard: `data/getraenke.db`. |
| `SECURE_COOKIES` | Auf `true` setzen, sobald die App über HTTPS läuft. |
| `TRUST_PROXY` | Anzahl Proxys vor der App. Standard: `1`. Prüfen: Admin → Personen zeigt „Deine IP laut Server“. Steht dort nicht deine echte IP, Wert um 1 erhöhen. |

