# HANDOFF – AikaPolku (päivitetty 1.12.2026)

Lue tämä ensin. Sitten `docs/TUTKIELMA_OPTIMAALINEN_SOVELLUS.md` (v1.8), `docs/YKSIKKOMALLI_SUUNNITELMA.md`, `docs/PAIKAN_LAITE_SUUNNITELMA.md` ja `docs/TIETOSUOJA_PUUTELISTA.md` (päälähde: periaatteet, tunnisteet A1–C7, G1–G6, X1–X4, Päätökset-loki).

## Missä ollaan (1.12.2026 illalla)

- **Uusin haara: `claude/aikapolku-kertakohdat-2026-12-01`** (4c8546b, suunnittelutila-haaran päällä). Tarkistus OK
  (c12088f: kaikki yksikkötestit läpi; 4c8546b:n tarkastajan korjaukset odottavat käännöstä).
  - **Kertakohdat:** Tee muutos → "+ Lisää kohta tälle päivälle" (ChangeType.ADD, tapahtuma `lisays-<id>`) ja kestävälle
    kohdalle "Päättyy aiemmin" (ChangeType.END, `EventChange.until`; ratkaisee sijainnin, näkyy aina heti).
    Uudet kortit Taksi ja Lääkäri (Lääkäri = terveys, widget yksityisenä). Testit: KertakohdatTest, ChangeFlowUiTest.
  - **Avoin:** asukkaan omat päivämuutokset (myös kertakohdat) eivät kulje paikan laitteelta asukkaan puhelimeen
    (ResidentPackage siirtää yksikön/ryhmien muutokset). Korjattava ennen pilottia.
  - **Esittelyviikko tablettiin:** `tarkistukset\esittely-viikko.ps1 -branch <haara>` (Villa Esimerkki, Aino, Eero, Liisa;
    Eeron lääkäripäivä). Palautus: `esittely-viikko.ps1 -palauta`. Ei vielä ajettu onnistuneesti.
- **Kahden laitteen siirtotesti OK 1.12.** (alla, kohta A5). Yhden kaapelin tapa: `yhdista-tabletti.ps1`.
- **Seuraava aihe (uusi istunto, Opus High): Autismisäätiön pilottiesityksen päivitys.** Sovittu tähän mennessä:
  - Uusi kuva-ajo: yksikkö + 2 alayksikköä × 5 kuvitteellista asukasta, yhteiset ateriat, päivätoiminta ja paja, omia kohtia,
    kuukauden ajalle muutoksia (peruttu, korvattu, kertakohta lääkäri + taksit, aiemmin päättyvä päivätoiminta, loma).
    Jokaisesta tilanteesta asiakkaan ja ohjaajan näkymä.
  - PowerPoint-skripti (pohjana `tools/materiaalit/esitys.js`) ja puhujan muistiinpanot.
  - Tietoturvaosio omina dioinaan, arvio koodista (pohjana `docs/TIETOSUOJA_PUUTELISTA.md`).
  - Rajoitus kerrottava: päivän muutoksen voi tehdä sovelluksessa vain tälle päivälle tai huomiselle.
  - Avoin kysymys seuraavaksi: näytetäänkö avoimet tietoturvapuutteet esityksessä vai erillisessä liitteessä.

## Rooli ja työtapa

- Claude toimii autismin kirjon, toiminnanohjauksen ja UX:n asiantuntijana: kriittinen, näyttöön perustuva, ei kehittäjää miellyttävä.
- Suomeksi, selkeää yleiskieltä. Yksi kysymys kerrallaan.
- Sovitaan ensin, sitten tehdään. Kerro malli ja taso ennen työtä (Opus Medium keskusteluun, Opus High rakenteeseen ja käyttöliittymään).
- Varmuuskopiohaara ennen muutoksia: `varmuus/ennen-<kuvaus>-<vvvvkkpp>`, pushattuna (1.12. tehtiin myös `backup/`-nimillä; samat kopiot `varmuus/`-nimillä).
- Skripti tekee asetusvaiheet, ei JarnoL käsin.
- Iso koodimuutos: erillinen tarkastaja-agentti käy muutoksen läpi ennen käännöstä.

## Kääntäminen ja testaus

Pilvessä ei ole Android SDK:ta. JarnoL ajaa PC:llä:

```powershell
powershell -ExecutionPolicy Bypass -File "$env:USERPROFILE\AndroidStudioProjects\AikaPolku\tarkistukset\aja-aikapolku.ps1" -branch <haara> [-testit "*Nimi*"] [-eiTesteja] [-taysi]
```

- Uudet puhelintestit (30.11.): `-laitetesti -laitetestit "KohdejoukkoDeviceTest,YksikonPoistoDeviceTest,AsukaskierrosDeviceTest"`. Ne ottavat puhelimen tiedot talteen ja palauttavat ne (PrefsSnapshot, yhteinen pohja `UiDeviceTest`). Käsin jäävät: äänitys, kamera, ilmoituksen saapuminen, vaakatilan ulkoasu.
- `-laitetesti` = puhelintestit kaapelilla, `-kuvat` = kuvakaappaukset oppaaseen ja esitykseen. Kahden puhelimen testi: `tarkistukset\kahden-puhelimen-testi.ps1 -vaihe asenna` / `-vaihe lokit` (source `tools/pc/`).
- `-taysi` = myös lint. Tulos: `AikaPolku\tarkistukset\<aikaleima>\tulos.txt`, testien XML:t `testit\`, loki `aikapolku.log`.
- APK: `Desktop\AikaPolku-APK\UUSIN-AikaPolku.apk`. Asennus: `& "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" install -r <apk>`.
- Claude lukee tulokset liitetyn kansion kautta (`$HOME/mnt/AikaPolku/tarkistukset/...`). Tarkista aina uusimman kansion aikaleima: JarnoL liittää joskus vanhan tulosteen.
- Git-pushit tehdään pilvikloonista. PC:n repo synkataan: `git fetch; git reset origin/main` (PC:n git ei voi poistaa lukkotiedostoja).
- Skriptin source: `tools/pc/aja-aikapolku.ps1` (kopio PC:n `tarkistukset`-kansiossa). Pieni korjattava: konsolin merkistö (ä näkyy "├ñ").

## Haarat

Kaikki työ on yhdessä ketjussa; uusin haara sisältää kaikki aiemmat (muutoskortti, laatuportti, siirtymät, lisäaika, testit).

| Haara | Sisältö | Tila |
|---|---|---|
| `claude/aikapolku-suunnittelutila-2026-11-30` | **Uusin.** Mainista: suunnittelutila (usean asukkaan viikko, nimetyt joukot, vaikutus ennen tallennusta), SuunnittelutilaDeviceTest | Täysi tarkistus OK 30.11. (6b74cab: 546 testiä, lint 0). Puhelintesti OK (a7dc97b, 31 s). Tabletilla ajamatta |
| `varmuus/ennen-suunnittelutila-20261130` | Pysyvä varmuuskopio (3106db8), zip PC:n `varmuuskopiot/` | – |
| `main` | **30.11.2026 yhdistetty** vaakatilahaaraan saakka (24f5f8e, pikakelaus). Täysi tarkistus OK 30.11. (e665573): 537 yksikkötestiä, lint 0 virhettä, puhelintestit 15/15 (OnePlus 12R, 818 s) | Kamera ja HANDOFFin käsin tehtävät listat kuittaamatta |
| `varmuus/main-ennen-yhdistamista-20261130` | Pysyvä varmuuskopio mainista ennen yhdistämistä (6e44e22) | – |
| `claude/aikapolku-vaakatila-2026-11-30` | **Uusin.** + vaakatila: ohjaajan rooli sivun yläpalkkiin (matala ruutu), asukaskierroksen tarjous ja yksikön poisto koko näytön ikkunana (`AdaptiveAlertDialog`, näppäimistön kanssa yksi rivi) | Täysi tarkistus OK 30.11. (88fe201: 537 testiä, lint 0). Puhelintestit OK (444b51c, 3/3: poisto, asukaskierros, vaakatilan kuvat ja ruudun rajat) |
| `varmuus/ennen-vaakatila-20261130` | Pysyvä varmuuskopio (b8d418e), zip PC:n `varmuuskopiot/` | – |
| `claude/aikapolku-kasintestit-2026-11-30` | Edellinen. + KasinTestitDeviceTest: muistutuksen saapuminen, äänitys, vaakatilan kuvat (`tarkistukset\<aika>\AikaPolku-vaaka`) | Puhelintestit OK 30.11. (b8d418e): muistutus (ilmoitukset piti kytkeä päälle puhelimesta), äänitys, vaakakuvat. Kamera käsin |
| `varmuus/ennen-kasintestit-20261130` | Pysyvä varmuuskopio (c07adf9) | – |
| `claude/aikapolku-laitetestit-2026-11-30` | Edellinen. Asukaskierroshaara + puhelintestit KohdejoukkoDeviceTest, YksikonPoistoDeviceTest, AsukaskierrosDeviceTest (oletuslistalla) | Puhelintestit OK 30.11. (e8a1893, OnePlus 12R, 3/3, 58 s). Käsin testattavat kohdat kuittaamatta |
| `varmuus/ennen-laitetestit-20261130` | Pysyvä varmuuskopio (f8486eb), zip PC:n `varmuuskopiot/` | – |
| `claude/aikapolku-asukaskierros-2026-11-30` | Edellinen. Yksikön poisto + asukaskierros ja B6-kortti | Täysi tarkistus OK 30.11. (d5a0490): 537 testiä, lint 0. **Puhelintestit kuittaamatta** |
| `varmuus/ennen-asukaskierros-20261130` | Pysyvä varmuuskopio (7fb0316), zip PC:n `varmuuskopiot/` | – |
| `claude/aikapolku-yksikon-poisto-2026-11-30` | Edellinen. Täysi tarkistus OK 30.11. (526 testiä, lint 0). Kohdejoukkohaara + yksikön poisto valinnoin ja vahvistuksin | **Käännös ja puhelintesti PC:llä ajamatta** |
| `varmuus/ennen-yksikon-poisto-20261130` | Pysyvä varmuuskopio (c0a973a), zip PC:n `varmuuskopiot/` | – |
| `claude/aikapolku-kohdejoukko-2026-11-30` | Edellinen. Yksikkömallihaara + ohjattu aloitus kohdejoukoittain (`docs/KOHDEJOUKKO_SUUNNITELMA.md`) | Täysi tarkistus OK 30.11. (3757324): käännös, 517 yksikkötestiä, lint 0 virhettä. Tarkastaja käynyt läpi. **Puhelintesti kuittaamatta** |
| `varmuus/ennen-kohdejoukko-20261130` | **Pysyvä varmuuskopio, ei muuteta** (072c61b = yksikkömallihaaran tila 24.11.). Lisäksi zip PC:n kansiossa `varmuuskopiot/` | – |
| `claude/aikapolku-yksikkomalli-2026-11-15` | Edellinen. A1–A4, A2, yksikkömalli V1–V4, valinta/odotus/oma tila, yksikön yhteys, palautemuutokset, vaakatila ja tabletit, paikan laite (A5), tietosuoja T1–T6, ohjatun aloituksen laajennus, värikoodaus, kello, widget, materiaalit; 24.11. tietoturvakorjaukset ja dokumenttien ajantasaistus | Täysi tarkistus OK 24.11. (3530241): käännös, kaikki yksikkötestit, lint 0 virhettä. **Puhelintestit kuittaamatta** |
| `main` | Vain dokumentit 15.11. asti | Yhdistetään vasta puhelintestien jälkeen |
| `varmuus/ennen-ajantasaistus-20261124` | Varmuuskopio ennen 24.11. muutoksia (13ba513) | – |
| `varmuus/*`, `varmuuskopio/*`, `backup/*` | Aiemmat varmuuskopiot | Voi siivota mainiin yhdistämisen jälkeen |

## Avoimet puhelintestit (mitään ei ole kuitattu)

Valmistelu: uusin APK (`aja-aikapolku.ps1 -branch claude/aikapolku-yksikkomalli-2026-11-15`), lukitus päälle, asiakkaan rooli. Automaattiset puhelintestit: `-laitetesti` (EnsinSittenLisaaika, PaivaohjelmaLisaaika, Muutoskortti, ProgramDay, Ennakkoaani, KuvaJaKello, Yhteys).

1. **Muutoskortti A3–A4 (1–15)**, kohdat 11–14 vaativat illan ja seuraavan päivän. "Luo esittelypäivä" + omat huomisen tapahtumat.
2. **Siirtymät A1 (1–15):** ennakkovaroitus 2 min; ajastin (varoitus, tauko pysäyttää, Jatka, vaakatila), tapahtumakortti, päiväohjelma, asetus Ei.
3. **Lisäaika A2 (1–12):** Asetukset → Aika: ennakkovaroitus 2 min, lisäaika 2 min, kerran. Painike ilmestyy loppuvaiheessa, toinen painallus = viesti ohjaajalle ja aika jatkuu, asetus kahdesti, vaakatila, päiväohjelma mahtuu ilman vieritystä, Tarvitsen tauon ilman PIN-koodia.
4. **Yksikkömalli:** ohjattu aloitus (yksikkö, alayksiköt, asukkaat, ruokailut, toiminnat, yhteiset asetukset, perusrutiinit), Tänään yksikössä, sijaintisääntö (asukas näkee vain oman paikkansa), loma ja poikkeuspäivät, kopioi muille.
5. **Asukkaan oma ääni:** valinta kahdesta, Odotetaan, oma tila, En ymmärrä, Kerro ohjaajalle + viestijono (verkko pois → "Lähtee, kun yhteys palaa" → verkko takaisin).
6. **Värikoodaus, kello korteissa, widget:** luokat ja merkit, asukaskohtainen pois, kello Nyt-kortissa, pieni ja leveä widget (päivittyy tapahtuman rajalla, napautus ei käynnistä alusta).
7. **Tietosuoja:** paikan laite ilman näytön lukitusta → ohjaajatila estetty; lukitusnäytön ilmoitus ilman nimeä; vienti vaatii salasanan; ohjaajan näkymä piilossa sovellusvaihtajassa; automaattinen varmuuskopio kansioon ja palautus; Poista kaikki tiedot.
8. **Vaakatila ja tabletti:** asiakkaan näkymät mahtuvat ilman vieritystä (paitsi koko päivän aikajana).

### Ohjattu aloitus kohdejoukoittain (30.11.) – puhelin tai tabletti, ohjaajan rooli

Valmistelu: asenna uusin APK haarasta `claude/aikapolku-kohdejoukko-2026-11-30`. Ohjaajan etusivu → Luo yksikkö ohjatusti.
1. Yksikkö "Villa Testi", alayksiköt Omena ja Päärynä; asukkaat Aino ja Eero Omenaan, Liisa Päärynään.
2. Vaihe 3 "Yhteiset kohdat": koko yksikön kortissa oletusruokailut; muuta lounaan arkiaika, kytke iltapala pois ja takaisin.
3. "+ Omena" → "Aamupala eri aikaan" → arkiaika 7.30.
4. "+ Valitut asukkaat": nimi Saunavuoro, valitse "Koko Omena" (Aino ja Eero valittuina), "+ Lisää kohta" → valitse kortti (esim. Musiikki) → arkiaika 18.00, päiviksi vain to.
5. Jätä nimi tyhjäksi: Seuraava-painike ei toimi ja punainen ohje näkyy; anna nimi → toimii.
6. Vaihe 4: lisää Päivätoiminta, "Kuka käy" → pikavalinta "Koko Omena"; vaihe 7: perusrutiinin "Kaikki"-pikavalinta.
7. Esikatselu: Huomiot-kortissa "Omena: Aamupala (ma–pe) korvaa joukon Villa Testi saman kohdan". Ainon maanantai: aamupala 7.30; Liisan maanantai: aamupala 8.00; Ainon torstai: Saunavuoron kohta 18.00.
8. Tallenna → Yksiköt ja ryhmät: Omenan rungossa oma aamupala, Saunavuoro ryhmissä. Asukkaana (testitilan roolinvaihto) Ainon päivä vastaa esikatselua.
9. Yksiköt ja ryhmät → Saunavuoro: poista Eero jäsenistä → Eeron torstain kohdat palaavat yksikön mukaisiksi; lisää hänet takaisin → korvaus palaa.
10. Lisää myöhemmin uusi asukas Päärynään Yksiköt-näkymästä: hän saa aamupalan 8.00 (ei kahta aamupalaa).
11. Palaa ohjatussa aloituksessa vaiheeseen 1 ja poista alayksikkö, jolla on omia kohtia: sen kohdejoukko häviää, muut säilyvät eikä sovellus kaadu.
12. Vaakatila (puhelin ja tabletti): vaihe 3 ja esikatselu luettavia, painikkeet vähintään sormen kokoisia.

### Yksikön poisto (30.11.) – ohjaajan rooli

Valmistelu: ohjatulla aloituksella yksikkö "Poistotesti", alayksiköt A ja B, asukkaat A1, A2 (A) ja B1 (B), valituista asukkaista joukko "Kerho" (A1, A2), Päivätoiminta A1:lle.
1. Yksiköt ja ryhmät → Poistotesti → ⋮ → **Poista yksikkö**: ikkunassa Alayksiköt (A, B) ja Yksikön toiminnat ja ryhmät (Kerho, Päivätoiminta) valittuina, Asukkaat ei valittuna; varmuuskopion tila näkyy; yhteenveto "yksiköt 3, toiminnat ja ryhmät 2, asukkaat 0".
2. Valitse Asukkaat: punainen varoitus ja yhteenvedossa asukkaat 3. Poista valinta.
3. Poista Alayksiköt-valinta: teksti "Alayksiköt säilyvät…", yhteenvedossa yksiköt 1, asukkaat-lista tyhjenee (vain suorat asukkaat).
4. Palauta valinnat, **Jatka** → vahvistusikkuna yhteenvedolla; **Takaisin** palaa valintoihin muutoksia tekemättä.
5. **Jatka → Poista**: Poistotesti, A, B, Kerho ja Päivätoiminta poistuvat listalta; asiakkaat A1, A2, B1 löytyvät edelleen.
6. Uusi testiyksikkö, sama poisto ja valitse Asukkaat: vahvistuksessa pitää kirjoittaa POISTA ennen kuin Poista toimii; poiston jälkeen asiakkaat ovat poissa.
7. Alayksikön poisto: poista vain A → Poistotesti ja B säilyvät.
7b. Asukas kahdessa yksikössä: liitä B1 myös yksikköön A (Yksiköt ja ryhmät → A → muokkaa jäseniä), poista B asukkaineen → B1 näkyy kohdassa "Säilyvät, koska kuuluvat myös toiseen yksikköön" eikä poistu.
8. Jos automaattinen varmuuskopio on käytössä: "Ota varmuuskopio nyt" päivittää ajan. Jos ei: ohje asetuksista.
9. Tavallisen ryhmän (ei yksikkö) poisto toimii kuten ennen (⋮ → Poista ryhmä).

### Asukaskierros ja B6 (30.11.) – ohjaajan rooli

1. Luo yksikkö ohjatusti (yksi alayksikkö, asukkaat Aino ja Eero) → tallennuksen jälkeen ikkuna "Asukaskierros": valitse Aino.
2. Kysymys 1 Omat menot: lisää kohta (esim. Musiikki), päiväksi ti klo 14, Muistutus päälle → Seuraava. Ainon viikossa tiistaina Musiikki 14.00 muistutuksella.
3. Kysymys 2: valitse Omat kuvat (ohjeteksti näkyy); Äänitä → Lopeta ja tallenna → Kuuntele toimii.
4. Kysymys 3: lisää kaksi mieluisaa korttia. Myöhemmin Ensin–Sitten → Sitten-kortin valinta: "Mieluisat" ylimpänä.
5. Kysymys 4: valitse Äänet ja Liika tietoa kerralla → Ehdotetut asetukset näkyvät (nykyinen arvo ja syy). Poista yksi rasti → Ota valitut käyttöön → "otettu käyttöön ✓". Kirjoita Muu-kenttään yli 150 merkkiä → katkeaa.
6. Kysymys 5: Edellisenä iltana → Seuraava. Uusi muutos Ainolle: näkymisaika oletuksena "edellisenä iltana".
7. Kysymys 6: valitse Laillinen edustaja → Seuraava ei toimi ennen rastia "Määräys tarkistettu". Kirjoita nimikirjaimet → Merkitse tarkistetuksi.
8. Tallenna ja jatka myöhemmin kysymyksessä 6 → etusivulla "Asukaskierros kesken: Aino" → Avaa → jatkuu kysymyksestä 6.
9. Yhteenveto → Valmis. Asetukset → Asukkaan omat asiat: "Asukaskierros tehty", Oikeudet ja päätökset -ikkunassa Muutokset-loki.
10. Asukkaana (testitila): asukas ei näe Muu-tekstiä eikä korttia missään.
11. Vaakatila: kysymykset luettavia ja painikkeet sormen kokoisia.

### Kahden laitteen siirtotesti (A5)

**Ajettu 1.12. (e804e18): OK, 0 virhettä** (`tarkistukset\20261201-1929`), tabletti TB336ZU langattomasti + OnePlus CPH2609 kaapelilla.
Kun PC:hen saa vain yhden kaapelin: `tarkistukset\yhdista-tabletti.ps1 -branch <haara>` (tabletti kaapelilla → langaton adb,
kaapeli puhelimeen, testi käynnistyy). Tabletti on langaton, koska testi katkaisee puhelimen Wi-Fin (kohta 7).

**Automaattinen (24.11.2026):** molemmat laitteet USB:llä samassa Wi-Fissä, sitten
`aja-aikapolku.ps1 -branch <haara> -kaksiLaitetta`. Kääntää sovelluksen ja testipaketin, tunnistaa tabletin paikan laitteeksi (tai `-paikka <sarjanumero>`), ajaa `KaksiLaitettaPaikkaDeviceTest`- ja `KaksiLaitettaAsukasDeviceTest`-testit yhtä aikaa ja kerää tulokset: `tarkistukset\<aika>\kaksi-laitetta.txt` (yhteenveto ja kohdat), `paikka-kohdat.txt`, `asukas-kohdat.txt`, logcatit. Laitteiden omat tiedot otetaan talteen ja palautetaan. Kattaa alla olevat kohdat 1–9 (ei näytön ulkoasua). JarnoL:n laitteet: tabletti BRP-NX1M (paikan laite), OnePlus 12R CPH2609 (asukkaan puhelin). Testit ohitetaan tavallisessa laitetestiajossa (vaativat `-e kaksi true`). Testin jälkeen paikan laitteen oma vastaanotto ja puhelimen haku käynnistyvät, kun sovellus avataan.

**Käsin** (ulkoasun tarkistus):

`kahden-puhelimen-testi.ps1 -vaihe asenna` (molemmat USB:llä, sama Wi-Fi). Sitten:
1. Laite A: Yksikön yhteys → "Tämä laite on paikan laite"; luo yksikkö ja kaksi asukasta (Aino, Eero).
2. Laite B (Ainon puhelin): Liitä paikkaan → sama koodi molemmilla → A:lla valitaan Aino.
3. B saa Ainon päivän; Eeron tietoja ei näy missään.
4. A: muuta Ainon tapahtumaa → B:ssä muutos noin minuutin sisällä; A näyttää "perillä klo …".
5. B: käynnistä päiväohjelma, A: muuta ohjelmaa → B ei vaihdu kesken, vaihtuu ohjelman jälkeen.
6. B: "Hae tiedot nyt" toimii; omat kuvat ja äänet siirtyvät, toisella kerralla vain uudet.
7. B: Kerro ohjaajalle → viesti näkyy A:lla (tai ohjaajan puhelimella) ilmoituksena.
8. B Wi-Fi pois (vain mobiilidata) → ei siirtoa, ei kaatumista; Wi-Fi takaisin → siirto jatkuu.
9. A: poista liitos → B ei enää saa tietoja.
10. `kahden-puhelimen-testi.ps1 -vaihe lokit` ja kerro, mitkä kohdat eivät toimineet ja mihin aikaan.

## Seuraavaksi (sovittu 24.11.2026)

**Uusia ominaisuuksia ei lisätä ennen kohtia 1–4.** Poikkeus 30.11. (JarnoL:n päätös): ohjattu aloitus kohdejoukoittain tehtiin ennen puhelintestejä omaan haaraansa, koska käyttöönoton helppous ratkaisee pilotin. Puhelintestit ajetaan nyt uusimmasta haarasta `claude/aikapolku-kohdejoukko-2026-11-30`.

1. ~~24.11. muutosten käännös ja testit PC:llä~~ – tehty 24.11. (3530241), kaikki OK.
2. Puhelintestit (yllä) ja kahden laitteen siirtotesti → VIKA-korjaukset.
3. Yhdistäminen mainiin, täysi tarkistus, tutkielman tilat `Testattu`.
4. Uudet kuvakaappaukset (`-kuvat`) ja materiaalit (opas, esitys, muistiinpanot) niistä uudelleen.
5. Sen jälkeen: A6 ruudunlukijan kuvaukset, A7 ohjaajan käyttöönottokortit, B6 Oikeudet ja päätökset -kortti, T7 Android 16:n lähiverkkolupa (ennen targetSdk-nostoa).
6. Pilotti ja yhteydenotto Autismisäätiöön (avoimet kysymykset tutkielmassa).

Ennen kauppaa (ei pilotille): versionCode, julkaisuallekirjoitus, R8 (minify) ja muut kielet.

Laatuportin laajennukset (sovittu): kotinäkymä-sääntö, Ensin–Sitten-kulku, käsin tehtävien tarkistusten linkitys `docs/UX_TARKISTUSLISTA.md`:hen. Jokainen uusi asiakasnäkymä lisätään porttiin.

## Keskeiset päätökset (tarkemmin tutkielman Päätökset-lokissa)

- Ei pilveä, ei internetiä, ei käyttäjätiliä (P9, X2). INTERNET-oikeus on käytössä vain lähiverkon salattuun siirtoon; vastaanotto hyväksyy vain lähiverkon yhteydet (24.11.).
- Paikan laite (A5): asukkaan puhelin hakee vain omat tietonsa paikan laitteelta samassa verkossa; pilotissa paikallinen malli, EU-pilvi harkitaan myöhemmin.
- Salaisuuksia ei koskaan tallenneta salaamatta (Keystore). Yksiköiden välinen viestintä hylätty (X4, asiakastietolaki 703/2023).
- Päiväni (C7): asiakkaan oma yhteenveto, asiakkaan puhelimeen ei kosketa; kotiverkkovaihtoehto avoin kysymys. Pysyvä jakopäätös asiakkaalta/huoltajalta/edunvalvojalta B6-kortin kautta.
- "Tarvitsen tauon" aina saatavilla ilman PIN-koodia kaikissa asiakkaan toimintonäkymissä.
- Kotiversio (omaisnäkymä) omana sovelluksena samasta koodista pilotin jälkeen (`docs/KEHITYS_SUUNNITELMA.md`).
