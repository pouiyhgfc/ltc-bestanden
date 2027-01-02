# LTC Bestanden: uitgebreide uitleg

[← Terug naar de download](../README.md)

Een rustige bestandsbeheerder voor Android met twee panelen, een mappenboom, een downloadlijst en een eigen videospeler. Zonder reclame of account.

**Stand: nog nieuw.** De app draait in tests, maar is nog niet op een echte telefoon geprobeerd. [Download de nieuwste versie](https://github.com/pouiyhgfc/ltc-bestanden/releases/latest/download/LTC-Bestanden.apk).

Versie 0.1 was een testversie met een andere naam vanbinnen. Versie 0.2 en later komen ernaast te staan; de testversie kun je dan verwijderen. Je bestanden en de prullenbak blijven staan, je favorieten kies je opnieuw.

## Wat kan hij?

- Bladeren in twee panelen naast elkaar
- Kopiëren, verplaatsen en hernoemen, ook op de achtergrond
- Prullenbak met terugzetten, en herstel als een opdracht halverwege stopt
- Zoeken op naam en favorieten
- Zien welke mappen de meeste ruimte innemen
- Zip-bestanden openen en uitpakken
- Downloads op een rij
- Video's afspelen

## Updates

Is er een nieuwe versie, dan staat dat onderaan de app de volgende keer dat je hem opent. Tik op **Bekijk** en dan op **Bijwerken**. De eerste keer vraagt Android of LTC Bestanden apps mag installeren: sta dat toe, ga terug en tik nog eens op **Bijwerken**.

Bovenaan **Instellingen** staat welke versie je hebt, met de knop **Controleer op updates**. Daar kun je het vanzelf controleren ook uitzetten.

## Privacy

De app gebruikt internet voor één ding: hooguit één keer per dag op GitHub kijken of er een nieuwe versie is, en die downloaden als je dat kiest. Er gaat niets over jou of je bestanden mee. GitHub ziet wel je IP-adres, zoals elke website.

## Zelf bouwen

Nodig: JDK 21, de Android SDK (platform 37) en Gradle 9.9.4.

```
gradle :kern:test              # tests
gradle :app:assembleRelease    # app bouwen
```

Zonder de echte sleutel krijg je een testversie met de standaardsleutel van Android Studio. Die kan niet over de gedownloade versie heen.

## Documenten

| Bestand | Inhoud |
|---|---|
| [OVERDRACHT.md](../OVERDRACHT.md) | stand van zaken en vervolgstappen |
| [ontwerp-en-bouwplan.md](ontwerp-en-bouwplan.md) | ontwerp en bouwplan |
| [onderzoek-en-keuzes.md](onderzoek-en-keuzes.md) | waarom iets zo is |
