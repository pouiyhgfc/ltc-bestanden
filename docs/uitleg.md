# LTC Bestanden: uitgebreide uitleg

[← Terug naar de download](../README.md)

Een rustige bestandsbeheerder voor Android met twee panelen, een mappenboom, een downloadlijst en een eigen videospeler. Zonder internet, reclame of account.

**Stand: in opbouw.** De app draait in tests, maar is nog niet op een echte telefoon geprobeerd. Je kunt wel een [testversie](https://github.com/pouiyhgfc/ltc-bestanden/raw/download/LTC-Bestanden.apk) downloaden.

De testversie heet vanbinnen anders dan de echte app straks. Die komt er dus naast te staan, en de testversie kun je dan verwijderen.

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
| [OVERDRACHT.md](../OVERDRACHT.md) | stand van zaken en vervolgstappen |
| [ontwerp-en-bouwplan.md](ontwerp-en-bouwplan.md) | ontwerp en bouwplan |
| [onderzoek-en-keuzes.md](onderzoek-en-keuzes.md) | waarom iets zo is |
