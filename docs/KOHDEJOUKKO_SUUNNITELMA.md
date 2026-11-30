# Ohjattu aloitus kohdejoukoittain (sovittu 30.11.2026)

Tavoite: ohjaaja mallintaa yksikön ja asukkaiden arjen mahdollisimman vähällä työllä. Sama asia kerrotaan vain kerran, sille joukolle, jota se koskee.

## Kulku

1. **Yksikkö ja alayksiköt** (ennallaan)
2. **Asukkaat alayksiköittäin** (ennallaan)
3. **Yhteiset kohdat kohdejoukoittain** (uusi, korvaa "Yhteiset ruokailut")
   - Ensin aina *Koko yksikkö* (oletuksena tavalliset ruokailut).
   - "Lisää kohdejoukko": alayksikkö (esim. Omena) tai *valitut asukkaat* (nimi, esim. Saunavuoro, ja asukkaat; pikavalinta "koko Omena").
   - Kohta = kortti, aika arkena ja viikonloppuna, viikonpäivät. Alayksikölle tarjotaan yksikön kohdat pikavalintoina ("Aamupala eri aikaan").
4. **Päivän toiminnat** (ennallaan, lisänä alayksikön pikavalinta "kuka käy")
5. **Tuen taso** (ennallaan)
6. **Yhteiset asetukset** (ennallaan)
7. **Perusrutiinit** (ennallaan, lisänä alayksikön pikavalinta)
8. **Esikatselu**: asukkaan päivä sekä huomiot: mikä korvaa minkä ja mahdolliset päällekkäisyydet.

## Säännöt

- **Tarkempi kohde voittaa:** valitut asukkaat > alayksikkö > koko yksikkö. Sama kortti samana päivänä tarkemmasta joukosta korvaa laajemman.
  - Alayksikön korvaus siirtää yksikön kohdan muille alayksiköille (uusi Omenan asukas saa myöhemmin oikean ajan ilman lisätyötä). Jos yksikössä on asukkaita ilman alayksikköä, käytetään asukaskohtaista poikkeusta.
  - Valittujen asukkaiden korvaus tehdään asukaskohtaisena poikkeuksena (ryhmän poikkeus SKIP), jolla on lähde (`MemberException.source`). Korvaukset lasketaan kokonaan uudelleen aina, kun ohjaaja muokkaa tai poistaa ryhmän (`UnitOverrides.reconcile` `GroupStore.upsert/delete`-kutsuissa): jäsenen poisto palauttaa yksikön kohdan, uusi jäsen saa korvauksen, joukon poisto poistaa korvaukset. Ohjaajan itse tekemiin poikkeuksiin ei kosketa.
- **Varoitukset esikatselussa (eivät estä tallennusta):** sama kortti samana päivänä kahdesta yhtä tarkasta joukosta; valittujen asukkaiden kohta osuu asukkaan toiminnan ajalle (näkyy, vaikka asukas on poissa).
- Tietomalli ei muutu: kohdejoukot tallentuvat nykyisinä ryhminä (yksikkö, alayksikkö, ryhmä). Ajonaikainen päivän päättely on ennallaan.

## Tiedossa olevat rajoitukset

- Alayksikön korvaus kopioi yksikön kohdan muille alayksiköille. Sen jälkeen yksikön rungon muutos (esim. aamupalan uusi aika) ei enää ulotu niihin, eikä yksikön päivämuutos ("aamupala peruttu tänään") koske kopioita. Muutos tehdään silloin alayksiköiden rungoissa.
- Jos yksikköön lisätään myöhemmin asukas suoraan (ei alayksikköön), hän ei saa siirrettyä kohtaa. Suositus: kun alayksiköt on tehty, kaikki asukkaat alayksiköihin.
- Yksikön suorille asukkaille tehty alayksikön korvaus on kiinteä poikkeus (ei lähdettä).

## Asukaskierros (tehty 30.11.2026)

Ohjatun aloituksen jälkeen tai asukkaan asetuksista, asukas kerrallaan, yksi kysymys kerrallaan, jatkettavissa:
1. Omat menot (+ muistutus) 2. Kuvat ja äänet (valmiit/omat, oma ennakkovaroitusäänite) 3. Mieluisat asiat (näkyvät ensimmäisinä korttivalinnassa) 4. Mikä kuormittaa: valmiit vaihtoehdot → ehdotetut asetukset, ohjaaja vahvistaa; "Muu" vapaa teksti (tilanne, ei diagnoosi, 150 merkkiä, vain ohjaajille) 5. Miten muutoksista kerrotaan (asukkaan oletus) 6. Oikeudet ja päätökset (B6) 7. Yhteenveto.
Etusivulla muistutus keskeneräisestä kierroksesta ja myöhässä olevasta oikeuksien tarkistuksesta.

## Myöhemmin (ei tässä vaiheessa)

- Kesken jättäminen ja jatkaminen myös yksikön ohjatussa aloituksessa.
- Sama kysymysrunko verkkoportaaliin, jos pilvestä päätetään.

## Varmuuskopio

Tila ennen muutosta: haara `varmuus/ennen-kohdejoukko-20261130` (= 072c61b) ja zip PC:n kansiossa `varmuuskopiot/`. Ei muuteta.
