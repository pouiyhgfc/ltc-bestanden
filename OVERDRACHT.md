# OVERDRACHT: LTC Bestanden

**Wat:** eigen Android-bestandsbeheerder voor eigen gebruik, zoals X-plore maar rustiger. Kotlin en Compose. Internet alleen voor updates.
**Lees eerst:** dit bestand, dan `docs/onderzoek-en-keuzes.md` (waarom iets zo is). `docs/ontwerp-en-bouwplan.md` deel 1 is het ontwerp.

## Opbouw
- `kern/`: gewone Kotlin zonder Android. Alles wat bestanden leest, plant, kopieert, weggooit of herstelt. Alleen `Hernoemer` hernoemt en alleen `Prullenbak` wist definitief.
- `app/`: schermen. Verandert nooit zelf een bestand van de gebruiker, altijd via `motor/Motor.kt` (één opdracht tegelijk).

## Testen
- `gradle :kern:test`: gewone tests.
- `LTC_PROEFOPSLAG=<map op een andere schijf> gradle :kern:proefTest`: schiet een echt proces af midden in een opdracht. In de cloud op een echte FAT-schijf; die vindt dingen die andere schijven verbergen.
- `proef/scherm.py`: loopt de app door op een Android in de cloud, met schermbeelden (workflow `proef.yml`).
- Een nieuwe beveiliging in de kern: sloop hem één keer in een kopie en kijk of er een test omvalt.

## Stand (1 jan 2027)
- Kern en app draaien. `proef.yml` loopt bij elke push op `main` alles na op Android 15 in de cloud: verplaatsen, overschrijven, prullenbak, zip, zoeken, opslag, afschieten midden in een kopie, 900 MB met het scherm uit. Uitslag, beelden en APK staan op de branch `uitslag`.
- Sinds 1 jan 2027 ook: tab Downloads (per dag, filter op soort, grootste eerst) en LTC Speler (`speler/`, Media3, zelfde onderdelen als LTC Galerij). De speler staat bij "Openen met" in andere apps.
- **Nog nooit op een echte telefoon gedraaid.**
- Video in de cloud: de nagebootste telefoon laat het beeld soms zwart, met SurfaceView én TextureView, terwijl de app 25 beelden per seconde aanlevert. Niet weer uitzoeken; op de telefoon kijken.
- Een deel van de proef draaien: zet `[alleen speler, zip]` in het bericht van de commit.
- Verplaatsen: de eigenaar zei dat het niet helemaal is zoals hij wil, maar liet het daarna rusten. Niets aan veranderen zonder zijn uitleg.
- Soepelheid: de app rekent per beeld ongeveer 2,4 ms (8,3 ms is de grens bij 120 beelden per seconde). De rest van de tijd in de cloud is de nagebootste grafische chip; Instellingen van Android is daar bijna even traag. Code vooraf laten vertalen (baseline profile) maakte geen verschil en is er weer uit.
- Zelf bouwen kan ook: `ANDROID_HOME` zetten, `platforms;android-37.0` en `build-tools;36.0.0`.
- Sinds versie 0.2 (2 jan 2027) heet de app `nl.ltc.bestanden` en heeft hij dezelfde eigen sleutel als LTC Video, niet meer de openbare proefsleutel. Versie 0.1 (`nl.ltc.bestanden.proef`) blijft een losse app die je zelf verwijdert.
- **Updates in de app:** map `updates/`, gelijk aan die in LTC Galerij en LTC Blokker. Verander je daar iets, doe het dan in alle drie. De taak `update` in `proef.yml` speelt het na op Android 13, 14 en 16.
- **Uitgeven:** hoog `versionCode` en `versionName` op in `app/build.gradle.kts`, zet in `docs/nieuw.txt` wat de gebruiker ervan merkt, zet het op `main`, wacht op een geslaagde proef en draai `hulp/uitgeven.py` uit de repo ltc-website.

## Vervolg, zuinig op volgorde
1. Klaar: `proef.yml` groen, beelden bekeken.
2. Proefversie naar de eigenaar (stap 4 van zijn opdracht). Zijn opmerkingen eerst verzamelen, dan in één keer verwerken.
3. Op zijn telefoon: 5 tot 10 GB kopiëren met het scherm uit; USB-stick lostrekken met kopieën van bestanden; 20 foto's verplaatsen en in LTC Galerij kijken.
4. `code-onderhoud` draaien, dan `buitenstaander-test`, dan pas delen met vrienden (Google-account voor maximaal 50 toestellen).
5. LTC Galerij laten openen vanuit andere apps (klein eigen plan in die repo).
