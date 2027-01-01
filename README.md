# LTC Bestanden

Een rustige bestandsbeheerder voor Android met twee panelen, een mappenboom, een downloadlijst en een eigen videospeler. Zonder internet, reclame of account.

**Stand: in opbouw.** De app draait in tests, maar is nog niet op een echte telefoon geprobeerd. Er is nog geen versie om te downloaden.

## Wat kan hij?

- Bladeren in twee panelen naast elkaar
- Kopiëren, verplaatsen en hernoemen, ook op de achtergrond
- Prullenbak met terugzetten, en herstel als een opdracht halverwege stopt
- Zoeken op naam en favorieten
- Zien welke mappen de meeste ruimte innemen
- Zip-bestanden openen en uitpakken
- Downloads op een rij
- Video's afspelen

## Zelf bouwen

Nodig: JDK 21, de Android SDK (platform 37) en Gradle 9.9.4.

```
gradle :kern:test              # tests
gradle :app:assembleRelease    # app bouwen
```

De sleutel `app/proef.p12` is alleen voor testversies en met opzet openbaar.

## Documenten

| Bestand | Inhoud |
|---|---|
| [OVERDRACHT.md](OVERDRACHT.md) | stand van zaken en vervolgstappen |
| [docs/ontwerp-en-bouwplan.md](docs/ontwerp-en-bouwplan.md) | ontwerp en bouwplan |
| [docs/onderzoek-en-keuzes.md](docs/onderzoek-en-keuzes.md) | waarom iets zo is |
