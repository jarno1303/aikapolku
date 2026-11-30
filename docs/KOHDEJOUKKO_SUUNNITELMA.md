# Ohjattu aloitus kohdejoukoittain (sovittu 30.11.2026)

Tavoite: ohjaaja mallintaa yksikön ja asukkaiden arjen mahdollisimman vähällä työllä. Sama asia kerrotaan vain kerran, sille joukolle, jota se koskee.

## Kulku

1. **Yksikkö ja alayksiköt** (ennallaan)
2. **Asukkaat alayksiköittäin** (ennallaan)
3. **Yhteiset kohdat kohdejoukoittain** (uusi, korvaa "Yhteiset ruokailut")
   - Ensin aina *Koko yksikkö* (oletuksena tavalliset ruokailut).
   - "Lisää kohdejoukko": alayksikkö (esim. Omena) tai *valitut asukkaat* (nimi, esim. Saunavuoro, ja asukkaat; pikavalinta "koko Omena").
   - Kohta = kortti, aika arkena ja viikonloppuna, viikonpäivät. Alayksikölle tarjotaan yksikön kohdat pikavalintoina ("Aamiainen eri aikaan").
4. **Päivän toiminnat** (ennallaan, lisänä alayksikön pikavalinta "kuka käy")
5. **Tuen taso** (ennallaan)
6. **Yhteiset asetukset** (ennallaan)
7. **Perusrutiinit** (ennallaan, lisänä alayksikön pikavalinta)
8. **Esikatselu**: asukkaan päivä sekä huomiot: mikä korvaa minkä ja mahdolliset päällekkäisyydet.

## Säännöt

- **Tarkempi kohde voittaa:** valitut asukkaat > alayksikkö > koko yksikkö. Sama kortti samana päivänä tarkemmasta joukosta korvaa laajemman.
  - Alayksikön korvaus siirtää yksikön kohdan muille alayksiköille (uusi Omenan asukas saa myöhemmin oikean ajan ilman lisätyötä). Jos yksikössä on asukkaita ilman alayksikköä, käytetään asukaskohtaista poikkeusta.
  - Valittujen asukkaiden korvaus tehdään asukaskohtaisena poikkeuksena (nykyinen ryhmän poikkeus, SKIP).
- **Varoitukset esikatselussa (eivät estä tallennusta):** sama kortti samana päivänä kahdesta yhtä tarkasta joukosta; valittujen asukkaiden kohta osuu asukkaan toiminnan ajalle (näkyy, vaikka asukas on poissa).
- Tietomalli ei muutu: kohdejoukot tallentuvat nykyisinä ryhminä (yksikkö, alayksikkö, ryhmä). Ajonaikainen päivän päättely on ennallaan.

## Myöhemmin (ei tässä vaiheessa)

- Asukaskohtainen kysymyskierros (omat menot, muistutukset, muutoksista kertominen, kuka päättää) ohjatun aloituksen lopuksi tai erikseen asukas kerrallaan.
- Kesken jättäminen ja jatkaminen.
- Sama kysymysrunko verkkoportaaliin, jos pilvestä päätetään.

## Varmuuskopio

Tila ennen muutosta: haara `varmuus/ennen-kohdejoukko-20261130` (= 072c61b) ja zip PC:n kansiossa `varmuuskopiot/`. Ei muuteta.
