# OVERDRACHT: LTC Bestanden

**Wat:** eigen Android-bestandsbeheerder voor eigen gebruik, zoals X-plore maar rustiger. Kotlin en Compose, geen internet.
**Lees eerst:** dit bestand, dan `docs/onderzoek-en-keuzes.md` (waarom iets zo is). `docs/ontwerp-en-bouwplan.md` deel 1 is het ontwerp.

## Opbouw
- `kern/`: gewone Kotlin zonder Android. Alles wat bestanden leest, plant, kopieert, weggooit of herstelt. Alleen `Hernoemer` hernoemt en alleen `Prullenbak` wist definitief.
- `app/`: schermen. Verandert nooit zelf een bestand van de gebruiker, altijd via `motor/Motor.kt` (één opdracht tegelijk).

## Testen
- `gradle :kern:test`: gewone tests.
- `LTC_PROEFOPSLAG=<map op een andere schijf> gradle :kern:proefTest`: schiet een echt proces af midden in een opdracht. In de cloud op een echte FAT-schijf; die vindt dingen die andere schijven verbergen.
- `proef/scherm.py`: loopt de app door op een Android in de cloud, met schermbeelden (workflow `proef.yml`).
- Een nieuwe beveiliging in de kern: sloop hem één keer in een kopie en kijk of er een test omvalt.

## Stand (31 dec 2026)
- Kern: klaar en getest. App: compileert in de cloud; **nog nooit op een telefoon of emulator gedraaid**.
- De proefbuild heeft een eigen naam (`nl.ltc.bestanden.proef`) en een openbare proefsleutel, en staat dus los van de echte app.

## Vervolg, zuinig op volgorde
1. `proef.yml` groen krijgen en de schermbeelden zelf bekijken.
2. Proefversie naar de eigenaar (stap 4 van zijn opdracht). Zijn opmerkingen eerst verzamelen, dan in één keer verwerken.
3. Op zijn telefoon: 5 tot 10 GB kopiëren met het scherm uit; USB-stick lostrekken met kopieën van bestanden; 20 foto's verplaatsen en in LTC Galerij kijken.
4. `code-onderhoud` draaien, dan `buitenstaander-test`, dan pas delen met vrienden (Google-account voor maximaal 50 toestellen, echte sleutel).
5. LTC Galerij laten openen vanuit andere apps (klein eigen plan in die repo).
