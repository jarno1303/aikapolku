# Suunnittelutila (tabletti, myöhemmin tietokone)

Päätetty 30.11.2026. Havainnekuva: Claude Design -kangas "AikaPolku – suunnittelutila puhelin, tabletti ja tietokone".

## Miksi

Puhelin sopii hetken asioihin (päivän muutos, odottaminen, ajastin). Yksikön mallintaminen, viikkorungot ja usean asukkaan vertailu ovat puhelimella raskaita. Kilpailijoilla suunnittelu tehdään isommalla näytöllä (MEMOplanner: myAbilia-verkkopalvelu; Tiimo: verkkoversio). AikaPolku pysyy ilman pilveä: tabletti ensin, sitten selain- tai tietokoneversio lähiverkossa.

## Päätökset

- **Nimetty joukko:** usealle asukkaalle lisätty kohta on aina nimetty joukko (ei kopioita asukkaille). Jäsenet näkyvät puussa, viikon kohdassa ("Joukko · Aino, Eero" tai "8/12"), tiedoissa (Koskee / Ei koske) ja asukkaan kohdalla. Samoilla jäsenillä oleva joukko ehdotetaan ennen uuden luomista; viimeisen jäsenen poisto kysyy joukon poistosta.
- **Kaksi asiaa näkyy aina:** mistä kohta tulee (yksikkö, alayksikkö, joukko, toiminta, oma, loma) ja keneen muutos vaikuttaa (ennen tallennusta).
- **Johdettavuus:** logiikka puhtaana Kotlinina (`planner/Planner.kt`, ei Contextia), tallennus rajapinnan takana (`planner/PlannerStore.kt`), näkymä paloina (puu, viikko, tiedot; myöhemmin vertailu ja aikaruudukko). Leveys ratkaisee palojen määrän: puhelin 1, tabletti 3, tietokone 3 + vertailu.
- **Selainversio:** ei samaan aikaan tabletin kanssa. Ensin lähiverkkokoe (salattu yhteys selaimeen ilman varmennevaroitusta), sitten katselu, sitten muokkaus.

## Logiikka (`Planner`)

- `week(residents, groups, ownPlans, monday)`: valittujen asukkaiden viikko. Asukkaan päivä lasketaan samalla `ClientDay`-päättelyllä kuin asukkaan näkymässä (korvaukset, poikkeukset, toiminnan aikana piilossa olevat yksikön kohdat, lomat). Ryhmän kohta on yksi kohta monella asukkaalla (`residents`, kattavuus "2/3"); oma kohta yksilöidään asukkaalla.
- Päällekkäisyys: saman asukkaan kaksi kohtaa samaan aikaan. Kortti on hetki, kestävä kohta (toiminta) kestää loppuunsa. Saman ryhmän kohdat eivät ole päällekkäisiä keskenään.
- `impact(before, after)`: kenen viikko muuttuu, ketä ei koske, mitkä päällekkäisyydet syntyvät ja poistuvat.
- Muutokset (palauttavat uuden ryhmälistan, korvaukset lasketaan uudelleen): `addForSelected` (nimetty joukko), `moveGroupEvent`, `skipForResident` (toistuva poikkeus), `setMembers`, `groupWithMembers`, `reachOf`.
- Testit: `PlannerTest` (9, JVM).

## Vaiheet

1. Logiikka ja testit – **tehty 30.11.**
2. Tabletin kolme palaa (puu, viikko, tiedot) ja puhelimen yksi kerrallaan.
3. Toiminnot: lisää valituille, poikkeus (tältä kerralta / toistuva), joukon ajan muutos vaikutuksineen, jäsenten muokkaus.
4. Lähiverkkokoe.
5. Tarkastus, täysi tarkistus, puhelin- ja tablettitestit (BRP-NX1M, kuvat).

## Huomio tietokone-/selainversiolle

`Group`, `WeekPlan` ja `EventChange` ovat samoissa tiedostoissa kuin Androidin tallennusluokat (`GroupStore`, `WeekStore`, `ChangeStore`) ja käyttävät `org.json`-koodausta. Ennen tietokoneversiota tietoluokat erotetaan omiin tiedostoihinsa; logiikka (`Planner`, `ClientDay`, `Units`, `UnitOverrides`) ei vaadi muutoksia.
