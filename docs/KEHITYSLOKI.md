# AikaPolku – kehitysloki

## 31.10.2026
- Tuotekonsepti määritelty
- UI/UX asetettu ensisijaiseksi vaatimukseksi
- Ajastin, Ensin–Sitten ja Päiväohjelmat päätetty ydintoiminnoiksi
- Ääniohjeet suunniteltu valinnaisiksi
- Android Kotlin / Jetpack Compose valittu
- Dokumentaatiorakenne perustettu

## Seuraava vaihe
- Luodaan Android Studio -projekti
- Rakennetaan kolme päänäkymää
- Toteutetaan ajastimen ensimmäinen toimiva versio

## P0-03
- Lisatty -1 min ja +1 min.
- Nollaa palauttaa valitun alkuperaisen ajan.
- Lisatty Takaisin aloitukseen -painike.
- Puhelintesti odottaa tarkistusta.


## P0-04
- Ajastimen ulkoasua tiivistetty.
- Ajastimen lisäasetukset avattavassa osiossa.
- Ensin-Sitten tukee omia valokuvia.
- Toiminnon nimeä ja kuvausta voi muokata.
- Ensin-toiminnolle voi käynnistää ajastimen.
- Kuvista tallennetaan paikallinen kopio.
- Puhelintestin tulokset odottavat.

## P0-04b
- Ensin-Sitten-ajastin nayttaa molemmat kuvat.
- Ajastinympyraa pienennetty.
- Turhat ajan pikavalinnat piilotettu toimintotilassa.
- Takaisin palauttaa Ensin-Sitten-nakymaan ja pysayttaa ajastimen.
- Puhelintesti odottaa hyvaksyntaa.

## P0-05
- Ajastinympyra toimii Aloita/Tauko/Jatka-painikkeena.
- Ensin-Sitten-ajastimen ylimaarainen toimintopainike poistettu.
- Ajan saato avattavan valikon takana.
- Ajastimen lopussa valmis toiminto pienenee.
- Seuraava toiminto korostuu kuvallisena.
- Siirtyminen vaatii kayttajan vahvistuksen.
- Seuraava toiminto siirtyy ENSIN-kortiksi.
- Puhelintesti odottaa tarkistusta.

## P0-06
- Ohjatun ajastimen nollaus vaatii vahvistuksen.
- Ajastinympyran kosketuspalaute rajattu ympyran muotoon.
- Ensin-Sitten-ketjulla on erillinen viimeinen toiminto.
- Viimeinen toiminto esitetaan ilman tyhjaa seuraavaa korttia.
- Valmis lopettaa ohjelman.
- Uusi toiminto lisataan vain kayttajan valinnasta.
- Uuden ketjun ajastin edellyttaa kahta valittua toimintoa.
- Puhelintesti odottaa hyvaksyntaa.

## P0-07
- Kortin muokkausohje siirretty i-painikkeen taakse.
- Ensin-Sitten-ajastinympyraa suurennettu.
- Ajan saato siirretty kellotaulun sisaan.
- Ajastimen asetukset siirretty kellotaulun sisaan.
- Asetukset avautuvat erilliseen ikkunaan.
- Nollauksen vahvistus sailyy.
- Puhelintesti odottaa hyvaksyntaa.

## P0-08
- Ensin-Sitten-otsikko muutettu visuaaliseksi toimintopoluksi.
- Ajastinkelloon lisatty pehmea pinta, varjo ja liukuvarikeha.
- Viimeisen toiminnon nakyma tiivistetty.
- Turha alareunan paluupainike piilotettu viimeisessa vaiheessa.
- Viimeisen toiminnon kaksi paatoimintoa vierekkain.
- Omat valokuvat ja aiemmat toiminnallisuudet sailytetty.
- Puhelintesti odottaa hyvaksyntaa.

## P0-09 – Korttien viimeistely
- Kuvallisten korttien ulkoasu uusittu.
- ENSIN/SITTEN-merkinnat kuvan paalla.
- Toimintojen nimet selkeammin esilla.
- Ajastusnakymaan kompaktit kortit.
- Viimeisen vaiheen otsikko ja kuva yhdistetty.
- Turhat selitetekstit poistettu.
- Paapainikkeet mukautuvat nayton leveyteen.
- Pienelle naytolle kompaktimpi kello.
- Puhelintesti odottaa hyvaksyntaa.

## P0-11 – Kayttoliittyman uudistus
- Ajastin omaan Kotlin-komponenttiin.
- Kuvakortit omaan komponenttitiedostoon.
- Yhteinen varipaletti ja kuvankasittely erotettu.
- Viimeinen toiminto ja lopetusnakyma erotettu.
- ENSIN/SITTEN-merkintojen toistoa vahennetty.
- Kellon numerot keskitetty.
- 10–1 visuaalinen lahtolaskenta sailyy.
- Ajan saato ja asetukset kellon sisalla.
- Ensin-Sitten-nakymaa tiivistetty.
- Ilman ajastinta siirtyminen vahvistetaan.
- Puhelintesti odottaa hyvaksyntaa.

## P0-12 – Analoginen ajastinkiekko
- Uusi ajastin alkuperaisesta P0-11:sta erilliseen tiedostoon.
- 60 minuutin kellotaulu ja minuuttimerkinnat.
- Punainen jaljella olevan ajan sektori.
- Digitaalinen aika kellotaulun alapuolella.
- Ensin-Sitten-kuvat kompakteina kellon ylapuolella.
- Tumma Tauko/Jatka-painike.
- Kellotaulun kosketus toimii myos Tauko/Jatka-toimintona.
- Viimeisten 10 sekunnin suuri laskenta.
- Ajan saato, asetukset ja nollauksen vahvistus sailytetty.
- Puhelintesti odottaa hyvaksyntaa.

## P0-13 – Kosketettava minuuttikiekko
- Kellotaulua voi saataa sormella vetamalla.
- Saato toimii 1–60 minuutin asteikolla.
- Vastapaivaan aika lisaantyy.
- Myotapaivaan aika vahenee.
- Ajan muuttaminen keskeyttaa kaynnissa olevan ajastimen.
- +1 min ja -1 min -painikkeet poistettu.
- Nollaa on oma painike ja vaatii vahvistuksen.
- Tauko/Jatka on erillinen painike.
- Puhelintesti odottaa hyvaksyntaa.

## P0-14 – Ajastimella tai ilman aikarajaa
- Ensin-Sitten-nakyman minuuttipainikkeet poistettu.
- Kaksi etenemistapaa: Ajastimella ja Ilman aikarajaa.
- Ajastin avautuu kaynnistymatta automaattisesti.
- Aika saadetaan kellotaulusta.
- Manuaalisessa tilassa nykyinen toiminto pysyy nakyvissa.
- Valmis – seuraavaan siirtaa viimeiseen toimintoon.
- Takaisin palauttaa Ensin-Sitten-valintaan.
- Puhelintesti odottaa hyvaksyntaa.

## P0-15 – Pysyva toimintokorttikirjasto
- Omien korttien luonti, muokkaus ja poisto.
- Korttien valinta Ensin-Sitten-toimintoon.
- Nykyisen kortin tallennus kirjastoon.
- Korttien nimet, kuvaukset ja kuvapolut paikalliseen tallennukseen.
- Valitut kuvat kopioidaan sovelluksen omaan kansioon.
- Viimeksi valittujen Ensin-Sitten-korttien pysyva tallennus.
- Ei uusia Gradle-riippuvuuksia.
- Puhelintesti odottaa hyvaksyntaa.

## P0-15b – Kortit, kellotaulu ja aanimerkki
- ENSIN/SITTEN siirretty kuvien ylapuolelle.
- Kellotaulun numerot siirretty sisaaanpain.
- Paattymisaanen valinta asetuksiin.
- Aanivaihtoehdot: pois, lyhyt ja selkea.
- Aanen esikuuntelu.
- Aani oletuksena pois paalta.
- Puhelintesti odottaa tarkistusta.

## P0-16 – Päiväohjelmat
- Päiväohjelmien luonti ja tallennus.
- Tallennettujen ohjelmien muokkaus ja poisto.
- Omat ja valmiit toimintokortit.
- Toimintojen järjestyksen muuttaminen.
- Käsin, kestolla tai kellonajalla määritettävät vaiheet.
- Tallennetun päiväohjelman käynnistys.
- Kestoajastimen tauotus ja jatkaminen.
- Voimakkaampi mediaäänikanavaa käyttävä päättymisääni.
- Puhelintesti odottaa hyväksyntää.

## P0-16b
- Kellotaulun saato estetty ajastuksen aikana.
- Ajan saato sallittu, kun ajastin ei ole kaynnissa.
- Paattymisaanen laukaisu siirretty ajastimen ydinlogiikkaan.
- Aanimerkki kayttaa mediaaanikanavaa.
- Selkea piippaus toistetaan kolme kertaa.
- Aaniasetus sailyy oletuksena pois paalta.
- Puhelintesti odottaa hyvaksyntaa.

## 1.11.2026 – Versionhallinta, testit ja korjaukset
- Projekti GitHubiin (jarno1303/aikapolku), .gitignore ja README.
- 74 yksikkötestiä (Robolectric): tallennus, ajastin, kellotaulu, rutiinipohjat, asetukset.
- Korjaus: ajastin ei kaadu eikä esty, jos hälytys- tai ilmoituslupa puuttuu.

## P0-21e – Ohjaajan lukitus
- PIN-koodi (4 numeroa, suolattu tiiviste, heikot hylätään).
- Ohjaajan toiminnot piilossa lukittuna: ajan muutos, nollaus, lisäaika, lopetus, muokkaus, asetukset.
- Tarvitsen apua, Tarvitsen tauon, Valmis, ohitus ja Aloita/Jatka aina käytössä (itsemääräämisoikeus).
- Ajastimen Tauko ja muut pysäytykset lukittuna vain PIN-koodilla.
- Väärien yritysten esto kasvavalla viiveellä; lukko taustalle siirryttäessä.
- Avaus kiinteät 2 min PIN-koodista (kosketukset eivät pidennä); yläpalkki avauksen ajan.
- Lukko heti päälle PIN-koodin asettamisen jälkeen.
- Unohtunut PIN nollataan puhelimen omalla näytön lukituksella.
- Minuuttipikavalinnat poistettu; kellotaulun säätö vain pysäytettynä.
- Yläpalkki ja Takaisin-painike tilarivin alle (Android 15+ reunasta reunaan -näkymä).
- Ohjaajan asetukset aloitussivulta; kertakysymys ensimmäisen ohjelman jälkeen.
- Puhelintesti odottaa hyväksyntää.

## P0-22a – Kuvakeskeinen suoritusnäkymä
- Iso kuva ja nimi; eteneminen palloina ja tekstinä.
- Tarvitsen apua / tauon heti kuvan alla, sitten Valmis, sitten Seuraavaksi.
- Aikamerkki on samalla Aloita/Tauko-painike; Tauko lukittuna PIN-koodilla.
- Apu- ja taukopyyntö koko näytön viestinä; Jatka palauttaa ajan.
- Osavaiheiden työkuvat (pukeutuminen, hampaiden pesu) ja uudet ruokakuvat.
- Osavaihe Laita hammasharja takaisin (vanha nimi tunnistetaan).
- Puhelintestin korjaus: näkymä mahtuu ruudulle suurellakin fontilla; apu/tauko kuvake tekstin yllä.
- Ensin–Sitten lukittuna: 🔒 kuvakkeena, Muokkaa piilossa.
- Puhelintesti odottaa hyväksyntää.
- Kuvasarja valmis: 31 yhtenäistä kuvaa (kortit, osavaiheet, apu- ja taukoviesti).

## P0-23 – Päiväohjelman luonti vaiheittain
- 1 Valitse: kuvaruudukko luokittain, napautusjärjestys = ohjelman järjestys.
- 2 Järjestä: veto kahvasta, poisto ja Kumoa, osavaiheet avattavissa.
- 3 Ajat: omaan tahtiin, kestot tai aloitusaika + kestot; kiinteät kellonajat.
- 4 Tallenna: esikatselu ja nimiehdotus.
- Vanhat ohjelmat toimivat ennallaan; uudet testit (ProgramTimingTest, tallennus).
- Puhelintesti odottaa hyväksyntää.

## Siivous – rakenne, kuollut koodi ja optimointi
- Kuollut koodi poistettu: vanhat ajastimet (P011/P012), MainActivityn vanhat näkymät, käyttämättömät korttinäkymät ja mallipohjan värit (~2 700 riviä).
- Koodi jaettu alipaketteihin (data, timer, programs, programs.editor, programs.run, firstthen, cards, caregiver, voice, ui); tiedostot ja luokat nimetty sisällön mukaan (esim. P018Timer → BackgroundTimer, AP16Store → ProgramStore).
- Päiväohjelmanäkymästä erotettu lista, valmis-näkymä ja Lisää-valikko omiksi osikseen.
- Yhteiset värit yhteen paikkaan (AppColors); kaksi äänittäjää ja kaksi kuvan kopiointia yhdistetty.
- Kuvat puretaan taustasäikeessä ja säilytetään välimuistissa (sujuvampi kuvaruudukko ja suoritusnäkymä).
- Tallennetut tiedot, asetukset ja ulkoasu ennallaan. Puhelintesti odottaa hyväksyntää.

## Kieliversiovalmius ja laatu
- Kaikki käyttäjälle näkyvät tekstit resursseiksi (strings.xml, suomi oletuksena; monikkomuodot plurals-resursseina).
- Valmiiden korttien, osavaiheiden ja päiväohjelmapohjien nimet käännettäviä; vanhat suomenkieliset nimet tunnistetaan aina.
- Puheäänen kieli resurssina (tts_locale). Ohje uuden kielen lisäämiseen: docs/KAANNOKSET.md.
- Valitsematon Ensin–Sitten-kortti tallennetaan kielestä riippumattomasti (vanha "Valitse toiminto" tunnistetaan).
- Tyypitetyt tilat merkkijonojen sijaan: StepMode, TimeMode, AppPage, ProgramsView, SupportKind, PinProblem (tallennusmuoto ennallaan).
- Tilaluokat: ProgramRunController (päiväohjelman suoritus), FirstThenCards ja FlowTimer (Ensin–Sitten ja ajastin).
- Uudet testit: suorituksen säännöt (15), Ensin–Sitten-kulku (8), käyttöliittymätestit (3), käännösten tunnistus.
- Puhelintesti odottaa hyväksyntää.

## Kellotaulun napautus
- Napautus kellotaululla asettaa ajan lähimpään 5 minuuttiin (esim. 45 kohdalle = 45 min); veto säätää minuutin tarkkuudella.
- Samat lukitussäännöt kuin vedolla: vain pysäytettynä ja ohjaajan sallimana. 4 uutta testiä.
- Korjaus (puhelintesti): kortin ja osavaiheen kuva vaihtuu heti samassa näkymässä.

## Suoritusnäkymän tiivistys (puhelintesti)
- Otsake yhdellä rivillä ("NYT · Hampaiden pesu") ja eteneminen palloina sen alla; "Vaihe x / n" ja "Tehtävä x / n" vain ruudunlukijalle.
- Pitkä otsikko pienenee (22–30 sp, enintään 2 riviä), jotta kuva saa enemmän tilaa.
- Seuraavaksi-rivi yhdellä rivillä pienellä kuvalla; "Seuraava tehtävä" ja "Seuraavaksi" yhdistetty.
- Kaikki valmista -näkymä: iso merkki, ohjelman nimi ja tehdyt tehtävät pikkukuvina.

## Vaihe 1: käyttäjäprofiilit
- Jokaisella profiililla on omat päiväohjelmat, kortit, Ensin–Sitten-valinnat, suoritus- ja ääniasetukset sekä ajastimen näyttötapa. Ohjaajan lukitus on laitekohtainen.
- Vanha data kuuluu sellaisenaan ensimmäiseen profiiliin (oletusprofiili käyttää vanhoja tiedostonimiä), joten siirtoa ei tarvita eikä mitään katoa.
- Profiilit hallitaan ohjaajan asetuksissa: lisäys, nimi ja kuva, käyttöönotto ja poisto. Poisto poistaa profiilin tiedot ja omat kuvat, joita muut profiilit eivät käytä.
- Aloitusnäkymässä näkyy nykyinen profiili, kun profiileja on useampi. Vaihto vaatii PIN-koodin, ellei ohjaaja ole sallinut käyttäjän valita profiilia itse.
- Vaihdettaessa käynnissä olevat ajastimet pysäytetään.
- Korjaus: ajastimen tallennusavaimet eivät enää tule käännettävistä teksteistä (endElapsed, endWall).
- Uudet testit: ProfilesTest (7), ProfileFilesTest (4; myös Windows-polut).

## Vaihe 2: viikko-ohjelma ja Tänään
- Päiväohjelmat-näkymässä välilehdet Ohjelmat ja Viikko. Viikolle lisätään tapahtumia: kellonaika ja sisältö (päiväohjelma tai yksittäinen kortti). Uuden tapahtuman voi lisätä monelle päivälle kerralla (ma–pe, joka päivä).
- Vuoroviikot (A ja B) kytkimellä; ohjaaja valitsee, kumpi viikko on nyt, ja viikot vuorottelevat itsestään.
- Aloitusnäkymän Tänään-lista näkyy, kun päivälle on tapahtumia: nykyinen tapahtuma korostettuna ("Aloita"), menneet himmeinä. Päiväohjelma käynnistyy suoraan, kortti näytetään isona.
- Viikko-ohjelma on profiilikohtainen. Päiväohjelman poisto poistaa sen tapahtumat viikolta (vahvistuksessa maininta).
- Viikonpäivien nimet tulevat laitteen kielestä (java.time), joten niitä ei tarvitse kääntää.
- Uudet testit: WeekScheduleTest (7), WeekStoreTest (4), TodaySectionTest (2).

## Vaihe 3: ilmoitukset ja kuittaus
- Tapahtumakohtainen ilmoitus: alkaessa tai 5/10/15 min ennen. Korteille oletuksena päällä, päiväohjelmille pois.
- Ilmoituksessa kortin tai ohjelman kuva, nimi ja kellonaika; useamman profiilin laitteessa profiilin nimi. Napautus avaa tapahtuman, jos se kuuluu nykyiseen profiiliin (profiilia ei vaihdeta ohi PIN-koodin).
- Korttitapahtuman voi kuitata ilmoituksen Valmis-painikkeella tai sovelluksessa. Tänään-listassa "✓ Tehty 20.04"; ohjaajalle Viikko-välilehdellä "Kuittaukset: eilen ja tänään" (Tehty / Ei kuitattu / Tulossa).
- Kuittaukset säilyvät vain eiliseltä ja tältä päivältä. AikaPolku muistuttaa, mutta se ei ole lääkehoidon kirjaamisväline (teksti näkyy sovelluksessa).
- Ajastettuna on aina vain seuraava ilmoitushetki kaikista profiileista. Ajastus uusitaan käynnistyksessä, viikon muuttuessa, profiilin poistossa, puhelimen käynnistyessä, kellonajan/aikavyöhykkeen muuttuessa ja sovelluksen päivittyessä.
- Uudet testit: RemindersTest (7), WeekStoreTest +2.

## Korjaus: tehdyt tapahtumat ja luotettavat muistutukset (puhelintesti OnePlus 12R)
- Tehty tapahtuma näkyy Tänään-listassa himmeänä "✓ Tehty 07.50" ilman Aloita-painiketta; korostus siirtyy seuraavaan tekemättömään. Ensimmäinen kuittausaika säilyy (uusi Valmis ei muuta sitä); kuitattu kortti avautuu katseltavaksi Takaisin-painikkeella.
- Tänään-listasta käynnistetty päiväohjelma merkitään tehdyksi, kun se viedään loppuun.
- Aloita on nimen alla, joten nimi ei katkea.
- Muistutukset herätyskellon tavoin (setAlarmClock): OnePlus ja muut tiukan akunhallinnan puhelimet toimittavat ne ajallaan. Muistutuskanava luodaan heti.
- Ohjaajan asetuksiin "Muistutusten tila": ilmoitukset, tarkat hälytykset ja akun optimointi, korjauspainikkeet ja testimuistutus (1 min).
- Uudet testit: korostus tehtyjen ohi, ensimmäinen kuittausaika säilyy, tehty ilman Aloita-painiketta.

## Tänään-lista aina tiiviinä
- Aloitusnäkymässä enintään: "✓ Tehty tänään: N" -rivi, korostettu nyt-tapahtuma ja kaksi seuraavaa tekemätöntä sekä "Koko päivä (N) ›".
- Koko päivä -näkymässä kaikki tapahtumat: tehdyt ("✓ Tehty 07.50"), väliin jääneet ja tulevat. Väliin jääneet eivät kasaannu aloitusnäkymään.
- Uudet testit: tiivis lista (logiikka ja käyttöliittymä).

## Tiiviimpi aloitusnäkymä
- Tänään-osion otsikko ja yhteenveto yhdellä rivillä ("Tänään · Maanantai   ✓ 1/1 ›"), joka avaa koko päivän. Kun kaikki on tehty, osio on pelkkä tämä rivi.
- Pienempi logo ja otsikko yläreunassa, pienemmät välit: toiminnot näkyvät ilman vieritystä.

## Aloitusnäkymä ilman logoa
- Logo, sovelluksen nimi ja iskulause poistettu aloitusnäkymästä: ylimpänä päivän tilanne ("Tänään · Maanantai ✓ 1/1 ›").
- Profiili oikeassa yläkulmassa pienenä kuvana (vain, kun profiileja on useampi); napautus avaa vaihdon samoin säännöin.
- Ilman päivän tapahtumia ylimpänä "Mitä haluat tehdä?" ja profiilikuva.

## Aloitusnäkymä: vain päivä, valikko ja toiminnot
- Ylärivillä päivän nimi (ja tehty/kaikki-laskuri, kun tapahtumia on) sekä oikeassa yläkulmassa valikko: profiilikuva (useampi profiili) tai valikkokuvake. Valikossa "Vaihda profiilia" ja "Ohjaajan asetukset".
- Poistettu: "Mitä haluat tehdä?", erillinen Ohjaajan asetukset -linkki ja alareunan esittelyteksti. Ensin–Sitten-kortin alateksti lyhennetty ("Kaksi asiaa järjestyksessä").
- Kuitatussa kortissa ei enää toista Takaisin-painiketta (yläreunan Takaisin riittää).

## Yhtenäinen käyttöliittymä, osa 1/3
- Yhteiset osat (PrimaryButton, SecondaryButton, SegmentedChoice, ChoiceRow, OverflowMenu, InfoButton, RoundIconButton) ja kuvakkeet (Icons.Rounded + omat AppIcons: kamera, kuva, kaiutin, mikrofoni, tauko, avoin lukko). Säännöt: docs/UX_TARKISTUSLISTA.md.
- Ensin–Sitten: ⓘ kuvakkeena; "Miten haluat edetä?" ja ⏱/✋-kortit korvattu valitsimella Ajastimella / Omaan tahtiin. Valitse toiminto -ikkuna: nykyinen kortti (muokkaus), Oma kuva + Omat kortit samanlaisina painikkeina, valmiit kortit kuvineen. "Tallenna kirjastoon" siirtyi muokkaukseen ("Tallenna myös omiin kortteihin").
- Omat kortit: rivin napautus valitsee, Muokkaa/Kopioi/Poista ⋮-valikossa; "Tee valmiista kortista oma" poistettu. Kortin muokkaus: Valmis kuva / Oma kuva -painikkeet, puheviesti mikrofoni- ja kaiutinkuvakkeilla.
- Ajastin (pysty ja vaaka): nollaus, aloitus/tauko, lukko ja asetukset kuvakkeina; "TOIMINTOPOLKU" poistettu.
- Lukkopainike ja "Ohjaaja auki" -palkki kuvakkeilla. Alareunan "Takaisin aloitukseen" poistettu. Kirjoitusvirheet korjattu. 15 käyttämätöntä tekstiä poistettu.

## Yhtenäinen käyttöliittymä, osa 2/3
- Yläpalkki kaikissa näkymissä: takaisin-nuoli, sivun otsikko ja lukkopainike aina samassa paikassa (oikealla, kun ohjaajan toiminnot ovat lukossa). Erilliset sivuotsikot ja sisällön lukkopainikkeet poistettu. Muokkain ja suoritus vaihtavat otsikon (ScreenTitle); muokkaimen nuoli palaa edelliseen vaiheeseen tai kysyy hylkäämisestä (BackOverride).
- Ajastin: rengas ilman koloja (ei taustalaatikkoa numeroille), kellotaulu ruudun levyinen, ohjaimet symmetrisesti.
- Päiväohjelmat: Ohjelmat/Viikko-valitsin, tyhjä tila kuvalla, ohjelmakortissa kuva, Käynnistä ja ⋮ (Tulosta, Muokkaa, Poista); valmiit pohjat "Uusi päiväohjelma" -ikkunassa.
- Muokkain: Edellinen/Seuraava-painikkeet, vaiheiden ✓ kuvakkeena, ohje ⓘ:n takana, ≡/✕/🔒 kuvakkeina, ajan kulku valitsimella, kellonajat kynäkuvakkeella, osavaiheet nuolilla.
- Suoritus: Muut toiminnot kuvakeriveinä, tukiviesti ilman "VIESTI"-otsikkoa, Toista ja Jatka kuvakkeilla, näkymä- ja ääniasetukset valitsimilla, äänitys mikrofonikuvakkeella.
- Kaikki valmista -näkymä yhteinen (päiväohjelma ja Ensin–Sitten). Valmis-painikkeet yhtenäisesti "✓ Valmis" kuvakkeella. 11 käyttämätöntä tekstiä poistettu.

## Korjaus: Valmis-painike, ohitus ja Jaa kuvana (puhelintesti)
- Valmis, kun kestotehtävän aikaa on jäljellä: ohjaajan valinta (Näkymä ja viestiäänet, profiilikohtainen) Aina / Kysy ensin (oletus) / Ajan jälkeen. "Ajan jälkeen": painike himmeä ja näyttää jäljellä olevan ajan; jos aikaa ei ole käynnistetty, painike käynnistää sen. Avattu ohjaajan lukko sallii aina (kysyen). Tarvitsen apua ja Tarvitsen tauon toimivat aina.
- Vahinkonaputusten esto: Valmis ei reagoi 1,5 s uuden vaiheen alussa.
- Ohita tehtävä siirretty Muut toiminnot -ikkunaan; ohitetut näkyvät himmeinä Kaikki valmista -näkymässä.
- Päiväohjelmakortin nimi näkyy (pyöreä käynnistyspainike). Ohjelman ⋮-valikkoon "Jaa kuvana" (PNG Androidin jakovalikkoon, FileProvider välimuistista).
- Suorituksen aikapillerin lukko- ja tauko-merkit kuvakkeina.
- Uudet testit: ohitus, esto ja Valmis-asetuksen kaikki tilat (7).

## Ensin–Sitten: selkeämmät kortit ja kortit vuorokauden mukaan (puhelintesti)
- Korjaus: kulun päätyttyä (valmis tai paluu aloitukseen) Ensin–Sitten näyttää taas alkuperäisen parin. Aiemmin molemmissa korteissa jäi näkymään viimeinen toiminto (esim. "Ruokailu"). Kesken oleva kulku säilyy näytön kääntämisen yli.
- Viimeisen toiminnon otsikko "VIIMEINEN TOIMINTO" → "NYT".
- Uusi korttipari: kummassakin kortissa värillinen otsikkopalkki (ENSIN tumma, SITTEN vaalea), välissä iso nuoli ympyrässä, Ensin-kortissa paksumpi reunus. Sama ulkoasu valinnassa, ajastimen yläosassa ja Omaan tahtiin -näkymässä. "1 ENSIN → 2 SITTEN" -rivi poistettu; ohje ⓘ yläpalkissa (TopBarAction).
- Kortit ryhmitelty vuorokauden mukaan otsikoin: Aamu, Päivä, Ilta, Milloin tahansa – sekä Ensin–Sitten-valinnassa että päiväohjelman muokkaimessa. Omat kortit ryhmänsä alussa; oma kortti korvaa samannimisen valmiin. Vanhat sisältöluokat poistettu.
- Omalle kortille valitaan Ajankohta (oletus Milloin tahansa; valmiin kortin pohjalta tehty saa sen ajankohdan). Vanhat kortit ovat Milloin tahansa.
- Tulossa käyttäjän kuvilla: Lounas, Päivällinen, Iltapala, Lääkkeet.
- Uudet testit: kulun palautus ja tilan tallennus (4), ryhmittely (5), ajankohdan tallennus (1).

## Korjaus: kortin nimi, ajastinnäkymän mitoitus ja uudet ruokailukortit (puhelintesti)
- Kortin nimi ei enää katkea kesken sanan ("Pukeutumine / n"): nimi pienenee mahtumaan (FitText).
- Ajastin: korttipari tiiviimpi (kuva 64 dp) ja kellotaulun koko rajataan myös ruudun korkeuden mukaan, jotta kortit, kellotaulu ja painikkeet mahtuvat samalle ruudulle.
- Ajastimen päättymisilmoitus: otsikko "Aika on päättynyt", tekstinä toiminto (ei katkea; puhelin näyttää sovelluksen nimen itse). Luokka hälytys.
- Uudet valmiit kortit: Lounas (Päivä), Päivällinen ja Iltapala (Ilta). Valmiissa pohjissa koulupäivä ja päivätoiminta käyttävät Lounasta, iltarutiini Iltapalaa.
- Uudet testit: sanan katkeaminen (3), uusien korttien ryhmät (1). Valmiiden korttien määrä testeissä 21 → 24.

## Korjaus: ajastin ei pysähdy huomaamatta (puhelintesti)
- Periaate: aika pysähtyy vain selvästi merkitystä taukopainikkeesta.
- Takaisin ajastimesta ei enää pysäytä aikaa. Kesken oleva Ensin-ajastus (käynnissä, tauolla tai aika päättynyt) näkyy aloitus- ja Ensin–Sitten-näkymässä rivinä "Ajastin käynnissä · Aamupala · 3.12 ›", josta palataan samaan ajastukseen. Ensin–Sitten-näkymän pääpainike on silloin "Palaa ajastimeen"; "Aloita aika alusta" erikseen. Aloitusnäkymän Ajastin avaa kesken olevan ajastuksen.
- Keskipainike näyttää aina tauon tai aloituksen kuvakkeen; lukittuna tauossa on pieni lukkomerkki (aiemmin pelkkä lukko näytti lukon avaamiselta, mutta PIN-koodin jälkeen aika pysähtyi).
- Ajan valinta kellotaululta toimii ennen käynnistystä kaikissa näyttötavoissa (ennen vain "Numerot ja rengas"). Asetettu kesto näkyy kellotaulun alla ("Aika: 5 min"; rauhallisessa tilassa vain ohjaajalle).
- Rauhallinen: rengas neljässä osassa, yksi poistuu kerrallaan, joten eteneminen näkyy ilman numeroita.
- Sama vaaka-asennon ajastimeen. Uudet testit: kesken oleva ajastus (2), rauhallisen osat (1).

## Vaihe 4: muutoskortti
- Ohjaaja tekee koko päivän näkymässä (Tänään / Huomenna) tapahtuman ⋮-valikosta muutoksen yhdelle päivälle: Peruttu, Tilalle muuta (kortti tai päiväohjelma) tai Uusi aika (saman päivän sisällä). Syy tekstinä ja äänitteenä (valinnainen automaattitoisto). Viikko-ohjelma ei muutu. Muutoksen voi muokata tai perua.
- Milloin käyttäjä näkee muutoksen valitaan muutoskohtaisesti: Heti (huomisen muutos jo tänään), Muutospäivän aamuna tai Vasta tapahtuman aikaan (aikaisin alkuperäinen/uusi aika tai ennakkomuistutus). Edellinen valinta on valmiina (profiilikohtainen).
- "Näytä mikä korvattiin" (oletus päällä): pois päältä käyttäjä näkee vain uuden toiminnan ja muutosmerkin. Perutussa alkuperäinen näkyy aina.
- Muutoksen vakiomerkki: oranssi kolmio ja kaksi vastakkaista nuolta, sama joka paikassa. Muutosväri oranssi erottuu tavallisesta turkoosista.
- Käyttäjä: aloitusnäkymän päivän otsikon alla muutosrivi ("MUUTOS · Tänään / Huomenna"), muutosnäkymä (ruksattu alkuperäinen → uusi, uusi aika, syy, Kuuntele, Selvä). Selvä kuittaa muutoksen nähdyksi. Päivän listoissa muutettu tapahtuma merkillä, peruttu yliviivattuna ja himmeänä.
- Muistutukset seuraavat muutosta: siirretty uuteen aikaan, korvattu uudella sisällöllä ("Muutos: Ulkoilu"), peruttu muutosilmoituksena alkuperäiseen aikaan ("Muutos: Uinti on peruttu").
- Ohjaaja: Viikko-välilehdellä Muutokset-kortti (tänään ja huomenna, milloin näkyy käyttäjälle, nähty klo). Kuittauksissa korvatut uudella nimellä, perutut pois.
- Muutokset ovat profiilikohtaisia (ProfileScope.CHANGES), yli viikon vanhat ja poistettujen tapahtumien muutokset siivotaan. Koskee vain tätä puhelinta (ei synkronointia).
- Huom: ilman ohjaajan lukitusta ohjaajan ja käyttäjän näkymää ei erotella; ajastettu näkyminen toimii vain käyttäjän näkymässä.
- Uudet testit: muutoslogiikka ja muistutukset (13), tallennus (4).

## Vaihe 5: vienti ja tuonti
- Ohjaajan asetuksissa "Vienti ja tuonti" (PIN-koodin takana). Viedään kaikki profiilit (varmuuskopio, näkyy kun profiileja on useampi), tämä profiili tai valitut päiväohjelmat; päiväohjelman ⋮-valikossa "Vie tiedostoksi".
- Tiedosto .aikapolku: zip (data.json + media/). Mukana päiväohjelmat, omat kortit, viikko-ohjelma, profiilin asetukset sekä niiden kuvat ja äänitteet. Kuvat pienennetään (pisin sivu 1600 px). Ei viedä: kuittaukset, päivän muutokset, suorituksen edistyminen, Ensin–Sitten-valinta, ohjaajan PIN-koodi.
- Salasanasuojaus: AES-256-GCM, avain PBKDF2-HMAC-SHA256 (120 000 kierrosta), vähintään 6 merkkiä. Oletuksena päällä profiilien viennissä, pois ohjelmapohjissa. Muokattu tai väärällä salasanalla avattu tiedosto torjutaan.
- "Ilman henkilötietoja" ohjelmapohjille (oletus päällä): omat valokuvat korvataan valmiilla kuvalla vaiheen nimen mukaan tai jätetään pois, äänitteet jätetään pois. Muuten muistutus henkilötiedoista ennen jakamista.
- Jaa (Androidin jakovalikko) tai Tallenna laitteelle. Tuonti: Tuo tiedostosta tai avaus suoraan sähköpostin liitteestä (vaatii ohjaajan PIN-koodin). Esikatselu (profiilit, ohjelmat, kortit, viikko-ohjelma), salasana tarvittaessa.
- Kohde: uutena profiilina (oletus profiileille, mitään ei korvata; samanniminen profiili saa "(2)") tai nykyiseen profiiliin (oletus ohjelmapohjille): ohjelmat ja kortit lisätään, täysin samanlaiset ohitetaan, samannimiset saavat "(2)"; viikko-ohjelma korvataan vain erikseen valittaessa, ja sen tapahtumat osoittavat tuotuihin ohjelmiin. Kaikkien profiilien tiedosto tuodaan aina uusina profiileina.
- Uudemman version tiedosto torjutaan selkeällä viestillä (formaatin versio 1).
- Uudet testit: paketointi, salaus ja mediaviittaukset (8, myös Windows-polut), yhdistäminen ja anonymisointi (5), vienti–tuonti kokonaisuutena (3).

## Pikamuutos (muutoskortin helpompi teko)
- Ohjaajalle "Tee muutos" aloitusnäkymän valikossa (PIN-koodi lukittuna). Myös koko päivän näkymän ⋮-valikko vie samaan näkymään valmiiksi valitulla tapahtumalla. Vanha muutosikkuna poistettu.
- Kolme vaihetta isoin painikkein: Mikä muuttuu? (Tänään / Huomenna, tapahtumat kuvineen; päiväohjelmassa Koko ohjelma tai yksittäinen vaihe) → Mitä tilalle? (Peruttu, Siirrä aikaa, toinen päiväohjelma tai kortti samasta kuvallisesta valinnasta kuin Ensin–Sitten) → Valmis? (yhteenveto). Syy, äänite, näkymisen ajankohta ja "Näytä mikä korvattiin" Lisävalinnoissa (kiinni, edellisen muutoksen arvoilla). Olemassa olevan muutoksen voi muokata tai perua.
- Päiväohjelman vaiheen muutos myös etukäteen: vaihe perutaan tai korvataan kortilla sinä päivänä. Ohjelmaa käynnistettäessä (ja keskeytynyttä jatkettaessa) perutut vaiheet ohitetaan ja näkyvät lopussa ohitettuina, korvatut vaihtuvat (ajoitus säilyy, osavaiheet kortin mukaan). Suorituksessa muutosmerkki ja "Muutos · ennen: Uinti". Laskuri ("2/4") ei laske peruttuja.
- Kesken suorituksen: Muut toiminnot → "Muutos tähän vaiheeseen" (ohjaaja): Ohitetaan tänään tai kortti tilalle. Tallentuu päivän muutokseksi (säilyy, jos ohjelma keskeytyy) ja merkitään nähdyksi.
- Ensin–Sitten: kun Sitten-kortti vaihdetaan Ensin-ajastuksen ollessa kesken, kysytään "Näytetäänkö muutoksena?". Näytä muutos → muutosnäkymä (vanha ruksattuna → uusi, Selvä) ja paluu ajastimeen.
- Aloitusnäkymän muutosrivit, päivän lista ja ohjaajan Muutokset-kortti näyttävät myös vaihemuutokset ("Koulupäivä: Uinti → Ulkoilu"). Muistutukset eivät muutu vaihemuutoksesta.
- Uudet testit: vaihemuutokset (7), suoritus perutuin ja korvatuin vaihein (5).

## Muutos näkyväksi aloitusnäkymään
- Ohjaajalle (lukko auki tai lukitus ei käytössä) jokaisella Tänään-rivillä oranssi muutosmerkki: napautus avaa pikamuutoksen suoraan tälle tapahtumalle (kortti: Mitä tilalle?, päiväohjelma: koko ohjelma tai vaihe). Nykyinen muutos on pohjana.
- Aloitusnäkymässä Tänään-listan alla iso "Tee muutos" -painike (myös huominen ja listan ulkopuoliset tapahtumat). Lukittuna kumpikaan ei näy; valikon "Tee muutos" säilyy.
- Automaattinen käyttöliittymätesti (ChangeFlowUiTest, 6 testiä, ajetaan skriptissä ilman puhelinta): muutosmerkki ja Tee muutos -painike näkyvät ohjaajalle ja avaavat pikamuutoksen; kortin korvaus; päiväohjelman vaiheen peruutus etukäteen ja sen ohitus suorituksessa; muutos huomiselle; lukittuna merkit piilossa ja MUUTOS-rivi näkyy; Selvä kuittaa muutoksen.

## Roolit: asiakas ja ohjaaja selvästi erillään
- Kaksi roolia: asiakas (oletus) ja ohjaaja. Asiakkaalla vain oma päivä (Tänään, muutosrivit, Ajastin, Ensin–Sitten, Päiväohjelmat); ei ohjaajan merkkejä, painikkeita eikä muokkausta – myöskään ilman PIN-lukitusta.
- Ohjaajan tila: tumma palkki kaikissa näkymissä ("OHJAAJAN TILA", asiakkaan nimi, PIN-avauksen aika, Asiakkaaksi). Oma etusivu: Tänään muutosmerkein, Tee muutos ja Ohjaajan työkalut (Viikko-ohjelma suoraan Viikko-välilehdelle, Päiväohjelmat, Omat kortit, Asetukset, Katso asiakkaana).
- Katso asiakkaana: asiakkaan näkymä esikatseluna, paluu ohjaajaksi ilman PIN-koodia.
- Testitila (Ohjaajan asetukset → Roolit, oletus päällä kehitysvaiheessa): yläreunassa aina "Testitila · asiakkaan näkymä – Ohjaajaksi" ja ohjaajan palkissa Asiakkaaksi; vaihto ilman PIN-koodia, rooli säilyy taustalle siirryttäessä. Pois päältä: ohjaajaksi PIN-koodilla (jos lukitus käytössä), aikakatkaisu ja taustalle siirtyminen palauttavat asiakkaaksi.
- Asiakkaaksi vaihdettaessa ohjaajan näkymistä palataan aloitukseen. Asiakkaan valikossa vain profiilin vaihto (jos sallittu) ja Ohjaajan tila.
- Korjattu: valintaympyrät otsikon kohdalle (muutoksen näkyminen, vientivalinnat); Lisävalinnat-kuvaus vain suljettuna.
- Uudet testit: roolit (5), käyttöliittymätestiin ohjaajan ja asiakkaan etusivun erot.

## Päiväohjelman aloitus ja asiakkaan suoritusnäkymä
- Päiväohjelma alkaa aloitusnäkymästä (Tänään-listasta ja Päiväohjelmista): nimi, tehtävien määrä, tehtävät kuvina järjestyksessä ja iso Aloita. Tänään perutut vaiheet eivät näy; jos päivän ohjelmassa on muutoksia, "Tänään on muutoksia" muutosmerkillä. Ensimmäinen tehtävä tulee vasta Aloita-painalluksesta. Keskeytynyt ohjelma jatkuu suoraan.
- Asiakkaalla ei Muut toiminnot -valikkoa: tilalla "Näytä koko ohjelma". Asiakkaalla vain Tarvitsen apua, Tarvitsen tauon ja Valmis. Ohita on ohjaajan toiminto (SKIP_STEP), samoin lisäaika, muutos, asetukset ja lopetus ohjaajan Muut toiminnot -valikossa.

## Kummallekin roolille oma etusivu
- Asiakkaan etusivu (oma päivä): päivän nimi, muutosrivit, iso NYT-kortti ja päivän aikajana.
  - NYT-kortti: ohjaajan valmistelema Ensin–Sitten (pari, Aloita/Jatka), käynnissä oleva ajastin (Jatka) tai päivän nykyinen tapahtuma (iso kuva, nimi, aika, muutosmerkki, Aloita; ennen alkuaan "SEURAAVAKSI"). Kun kaikki on tehty: "Päivän tapahtumat on tehty".
  - Aikajana "Päiväni": aamu / päivä / ilta -otsikot, kellonajat, nyt korostettuna, tehdyt kuitattuina ja himmeinä, perutut yliviivattuina, muutokset merkillä.
  - Ajastin-, Ensin–Sitten- ja Päiväohjelmat-ruudut vain ohjaajan sallimina (oletuksena piilossa). Takaisin vie asiakkaalla aina omaan päivään.
- Ohjaajan etusivu: "Ohjaajan etusivu", koko päivän lista (myös tehdyt ja perutut) muutosmerkein, Tee muutos, "Valmistele asiakkaalle" (Ensin–Sitten, Ajastin) ja Ohjaajan työkalut (Viikko-ohjelma, Päiväohjelmat, Omat kortit, Asiakkaan näkymä, Katso asiakkaana, Asetukset).
- Asiakkaan näkymä -asetukset (profiilikohtaiset): aikajana koko päivä (oletus) / nyt ja kaksi seuraavaa / ei aikajanaa; kellonajat; asiakkaan omat työkalut.
- Uudet testit: asiakkaan näkymän oletukset, päivän osat ja aikajanan rivit (3); käyttöliittymätestissä kummankin etusivun sisältö.

## NYT-kortti: etusija, väliajat ja kestävät tapahtumat
- Etusijasääntö: ohjaajan valmistelema Ensin–Sitten tai käynnissä oleva ajastin näkyy NYT-kortissa ensin; kortin alla "Sen jälkeen päivä jatkuu: …", ja aikajana näyttää päivän nykyisen kohdan.
- Väliaika: kun edellinen on tehty eikä seuraava ole vielä alkanut (myös ennen päivän ensimmäistä tapahtumaa), NYT-kortissa on väliajan kortti (oletus Odota; ohjaaja voi valita Lepo tai Tauko Asiakkaan näkymä -asetuksista) ja "SEURAAVAKSI KLO 12.00" sekä seuraava tapahtuma pienenä. Ei isoa Aloita-painiketta.
- Kestävä tapahtuma (viikko-ohjelman korttitapahtuman valinta "Kestää seuraavaan tapahtumaan asti", esim. koulu): ei kuitata, NYT-kortissa ilman painiketta ja aikavälinä "klo 8.00–14.00", ei Valmis-painiketta kortissa eikä ilmoituksessa, ei mukana tehty/kaikki-laskurissa.
- Uudet testit: NYT-kortin laji, kestävän loppu, väliajan oletus (3), kestävän tallennus (1).

## Ensin–Sitten asiakkaalle yhdellä painalluksella
- Asiakkaan NYT-kortin Aloita käynnistää ohjaajan valmisteleman Ensin–Sitten-ajan heti ja avaa kellotaulun aika jo käynnissä (ennen: kaksi painallusta). Tauolla tai jo käynnistetty kulku vain avataan (Jatka). Ohjaaja voi edelleen käynnistää ajan itse ennen roolin vaihtoa.

## Esittelypäivä ja puhelimessa ajettava testi
- Ohjaajan työkaluissa (testitilassa) "Luo esittelypäivä": oma Esittely-profiili, päiväohjelma "Esittelypäivä" alkaa heti (Aamupala, Hampaiden pesu 1 min, Pukeutuminen) ja Lukeminen 20 minuutin päästä (väliaika näkyy ohjelman jälkeen). Uusi esittely korvaa aiemman.
- Puhelimessa ajettava automaattitesti (androidTest ProgramDayDeviceTest, skripti aikapolku-laitetesti.ps1): asiakas käy esittelypäivän läpi ruudun näkyessä – NYT-kortti, aloitusnäkymä, Valmis, minuutin aika, Kaikki valmista, kuittaus, paluu omaan päivään (Odota + Lukeminen). Sovellus asennetaan päivityksenä (tiedot säilyvät; ei connectedAndroidTestia, joka poistaisi sovelluksen). Testi käyttää väliaikaista profiilia ja poistaa sen.
- Kulun läpikäynnissä korjattu asiakkaalle: aloitusnäkymästä takaisin vie omaan päivään (ei ohjelmaluetteloon); Kaikki valmista -painike "Takaisin aloitukseen" omaan päivään; kesken jäänyt päiväohjelma näkyy NYT-kortissa "Jatka".
- Uudet testit: esittelypäivän sisältö ja ajat (4).

## Tarvitsen vielä hetken (A2, 15.11.2026)
- Asiakas voi pyytää lisäaikaa ajastetussa toiminnossa (Ensin–Sitten-ajastin, päiväohjelman kestotehtävä) ilman PIN-koodia. Painike näkyy, kun aika on loppumassa (ennakkovaroituksen aikana; jos varoitus on pois, kaksi viimeistä minuuttia, enintään puolet kestosta) ja kun aika on jo loppunut. Pysäytettynä ei näy.
- Ohjaajan rajat (Asetukset → Aika, asiakaskohtaiset): lisäaika Ei/2/3/5 min (oletus 3) ja Kerran/Kaksi kertaa samassa toiminnossa (oletus kerran). Oletukset vahvistettava ohjaajilta pilotissa.
- Lisäaika lisätään käynnissä olevaan aikaan; loppunut aika käynnistyy uudelleen lisäajalla. Rauhallinen vahvistus "3 min lisää aikaa" näkyy 5 sekuntia samassa paikassa kuin painike.
- Kun lisäaikaa ei sallita tai se on käytetty, sama painike avaa viestin "Tarvitsen vielä hetken" (uusi kuva ap_msg_more_time), jonka asiakas näyttää aikuiselle. Aika ei pysähdy (ei porsaanreikää loputtomaan aikaan), ja viesti kertoo sen.
- Lisäajalle on varattu kiinteä paikka (56 dp) koko ajan, kun toiminto on ajastettu: ajastimessa Tarvitsen tauon yläpuolella, päiväohjelmassa ennakkovaroituksen alla, vaakatilassa vasemmassa sarakkeessa. Näkymä ei hypi, kun painike ilmestyy tai vaihtuu vahvistukseksi.
- Päiväohjelmassa asiakkaan "Näytä koko ohjelma" väistyy (tila säilyy), kun lisäaika on esillä: enintään viisi painiketta kerrallaan (laatuportti R2).
- Tarkastajan korjaukset: Valmis on aina sallittu lisäajan jälkeen (ei "odota"-lukkoa); loppunut aika ei ala asiakkaalla alusta aikamerkistä vaan kulkee lisäajan polkua; painike tulee samaan aikaan kuin ennakkovaroitus; ajan käynnistys poistaa vanhan "Aika on päättynyt" -ilmoituksen; viesti ja vahvistus nollautuvat suorituksesta poistuttaessa.
- Tunnettu: jos sovellus suljetaan "Aloita aika" -tilassa ennen kuin vaiheen aika käynnistetään, jatkettaessa vaihe näyttää loppuneelta (vanha resume-sääntö, ei tallenna käynnistystietoa).
- Grafiikka: uusi viestikuva samaan tyyliin kuin Tarvitsen tauon (henkilö + puhekupla: kello, jossa jäljellä oleva aika ja lisäaika sekä plus-merkki; värit samat kuin kellotaulussa), uusi kuvake AppIcons.MoreTime.
- Uudet testit: MoreTimeTest (9), FlowTimer (4), ProgramRunController (5), laatuportti: neljä uutta näkymää ja R10-kulku (lisäaika → vahvistus häviää → viesti aikuiselle).

## 15.11.2026 – Yksikkömalli, loma ja ennakkovaroituksen ääni
- Yksiköt ja alayksiköt, päivän toiminnat omina ryhminä, sijaintisääntö, Tänään yksikössä, ohjattu aloitus.
- Loma ja poissaolo, poikkeuspäivät etukäteen, eri ajat eri päivinä, ruokailujen muistutus, laitteen rajaus alayksikköön.
- R11: asiakkaan näkymissä kaikki painikkeet näkyvät ruudulla. Aikajanan oletus Koko päivä (vieritys sallittu), ohjaaja valitsee asiakaskohtaisesti.
- Pian vaihtuu -ennakkovaroitukseen valinnainen ääni (Asetukset → Viestit): ei ääntä (oletus) / puheääni / oma ääni. Yleinen äänite kaikille ja tarvittaessa asiakkaan oma, joka korvaa yleisen. Seuraavan tehtävän oma ääni soi perään. Soi kerran tehtävää kohden, ei soi äänettömällä eikä paljasta piilotettua seuraavaa.
- Ota kuva: korttiin, Ensin–Sitteniin ja profiiliin suoraan kameralla. Kuva tallentuu vain sovellukseen (ei galleriaan), kameran käyttölupaa ei tarvita. Kuvat käännetään oikein päin (EXIF) ja pienennetään (pisin sivu 2048 px) – korjaa myös galleriasta valitut kyljellään näkyneet kuvat.
- Kellotaulu: viimeisten sekuntien laskenta ja mm:ss-lukema mitoitetaan taulun keskustan mukaan, eivät kasva fonttikoon mukana (puhelintesti: eivät mahtuneet). Pienessä taulussa pelkkä numero.
- Puhelintestit: EnnakkoaaniDeviceTest (puheääni, yleinen ja asiakkaan oma äänite, kerran tehtävää kohden, äänetön) ja KuvaJaKelloDeviceTest (EXIF-kääntö, pienennys, kellotaulun mitat).
- Ajastin: ohjaajalle ennen käynnistystä − / + (minuutti, pitkä painallus 5 min askelin) ja pikavalinnat 5, 10, 15, 30 min kellotaulun alla; aika näkyy isona taulun ulkopuolella. Asiakkaalle ei uusia painikkeita.
- Ensin–Sitten: Valmis ennen ajan loppua samalla asiakaskohtaisella Valmis-asetuksella kuin päiväohjelmassa (aina / kysy ensin / vasta ajan päätyttyä). Ohjaaja (PIN) saa aina, varmistuksella. Kuittaus lopettaa ajan ilman äänimerkkiä ja näyttää valmis-kortin; lisäaikaa ei enää tarjota. Huom: oletuksella (kysy ensin) nykyiset asiakkaat saavat ajastimeen Valmis-painikkeen.
- Valinta: päiväohjelman vaiheeseen ja Ensin–Sittenin Sitten-korttiin voi lisätä toisen vaihtoehdon. Asiakas napauttaa korttia (oma ääni soi) ja vahvistaa Aloita-painikkeella; aika ja ääni alkavat vasta valinnan jälkeen. Asiakaskohtaisesti "En halua kumpaakaan" → viesti aikuiselle.
- Odotetaan: ohjaajan etusivulta (mitä odotetaan, kesto tai ei tiedossa, Odottaessa voit -kortit). Asiakkaan etusivulla rauhallinen kuvio ilman sekuntilaskentaa; ohjaaja päättää: Nyt mennään. (V5a: aloitus ja lopetus asiakkaan laitteella.)
- Oma tila (asiakkaan oma tieto): kasvot tai akku, Tarvitsen tauon -näkymästä ja valinnaisesti tehtävän jälkeen. Jää vain laitteelle (eilinen ja tämä päivä), ei näy ohjaajalle eikä siirry viennissä. Asiakas voi näyttää aikuiselle tai lähettää ohjaajalle; huonolla tarjotaan tauko ja apu.
- Yksikön yhteys (V5a): ohjaajan puhelin vastaanottaa (etualan palvelu, DNS-SD), asiakkaan laite liitetään kerran numerovertailulla (ECDH P-256, HKDF, AES-GCM). Kerro ohjaajalle -painike apu-, tauko-, lisäaika- ja En halua kumpaakaan -viesteihin sekä omaan tilaan; valinta tiedoksi. Viestit ilmoituksena ja etusivulla (Viestit asiakkailta). Huom: avaimet sovelluksen yksityisessä tallennuksessa (ennen tuotantoa Keystore); Android 16:n paikallisverkon lupa tarkistettava targetSdk-päivityksessä.

## 15.11.2026 – Androidin automaattinen varmuuskopio pois
- `allowBackup="false"`, ja varmuuskopiosäännöt sulkevat pois kaiken (pilvivarmuuskopio ja laitesiirto, myös Android 11 ja vanhemmat).
- Syy: oletusasetuksilla Android saattoi varmuuskopioida asiakkaiden tiedot (myös oman tilan) Googlen pilveen. Tämä oli ristiriidassa periaatteen "ei pilveä" kanssa.
- Laitteen vaihto tehdään sovelluksen omalla viennillä ja tuonnilla.
- Testi BackupPolicyTest.

## 15.11.2026 – Palautteen muutokset (auditointi ja kehityksen yhteenveto)
- **Käytön seuranta (pilotti):** laitekohtainen, oletuksena pois. Päiväkohtaiset lukumäärät asiakkaittain: ohjelma aloitettu ja tehty, tehtävä tehty, apu, en ymmärrä, tauko, lisäaika, valinta, ei kumpaakaan, muutos kuitattu, odotus, Valmis ennen ajan loppua. Ei kellonaikoja, sisältöä eikä omaa tilaa. Säilyy 180 päivää, ei varmuuskopioon. Ohjaajan kooste Asetuksissa ja CSV-vienti tunnuksin (A1, A2 …).
- **En ymmärrä:** Tarvitsen apua -näkymässä vaihtoehto "En ymmärrä. Näytä minulle.", jonka voi näyttää tai kertoa ohjaajalle. Tehtävänäkymään ei tullut uutta painiketta (R2).
- **Yhteyden luotettavuus:** viesti, joka ei mennyt perille, jää jonoon ja lähtee uudelleen sovelluksen avautuessa ja 30 s välein (enintään 20 min). Asiakas näkee "Lähtee, kun yhteys palaa". Ohjaajan puhelin ei näytä samaa viestiä kahdesti, ja ohjaaja näkee, milloin asiakkaan laite viimeksi lähetti viestin.
- **Tuen taso:** neljä tasoa (paljon, kohtalainen, kevyt, itsenäinen), jotka vähentävät kehotuksia: ennakkovaroitus, Pian vaihtuu -ääni ja seuraavan näyttö. Palaa edelliseen palauttaa aiemmat asetukset. Seurannasta huomio ohjaajalle, ei koskaan automaattista muutosta.
- **Tietosuojan puutelista:** docs/TIETOSUOJA_PUUTELISTA.md.
- Testit: PalauteMuutoksetTest.
- Tarkastajan korjaukset: jonon uusinta suspend-funktioina (käännösvirhe), testi Robolectricilla (org.json), En ymmärrä ei kaksinkertaista pyyntöjä, tauko ei kirjaudu uudelleen oman tilan jälkeen, viestin saapuminen ei nollaa yhteysasetusten muokkausta, vanhentunut jono poistuu laitteelta avattaessa, uusinta ei pysähdy virheeseen eikä jätä viestiä odottamaan, Kerro ohjaajalle ei jonouta samaa viestiä moneen kertaan, ohjaajan Valmis-painalluksia ei lasketa asukkaan tehtäviksi, Aika- ja Viestit-asetukset päivittyvät tuen tason vaihtuessa.

## 15.11.2026 – Kuvakaappausskripti
- `aja-aikapolku.ps1 -kuvat`: kääntää sovelluksen ja ajaa puhelimessa testin KuvakaappauksetDeviceTest, joka luo kuvitteellisen esimerkkiyksikön (Villa Metsämaja), kuvaa 38 näkymää (tools/materiaalit/kuvat.json) ja palauttaa puhelimen omat tiedot. Kuvat haetaan kansioon AikaPolku\materiaalit\kuvat.
- Tilapalkki esittelytilassa (täysi akku, ei ilmoituksia, kellonaika kuvaushetkeltä).
- Epäonnistunut kuva tallentuu nimellä <id>-VIRHE.png, eikä yksi virhe keskeytä muita kuvia. Keskeytynyt ajo palauttaa tiedot seuraavan ajon alussa.

## 15.11.2026 – Vaakatila, tabletit ja kellotaulun koko (vaihe 1)
- Ruudun kokoluokka (ui/Adaptive.kt): kapea (puhelin pysty), matala (alle 480 dp, puhelin vaaka), leveä (tabletti). Asettelu valitaan tilan, ei laitetyypin mukaan.
- Matala ruutu: ohuempi yläpalkki ja ohjaajan palkki yhdellä rivillä; kahden palstan näkymät: päiväohjelman vaihe, tauko- ja apuviesti, muutos, tapahtumakortti, NYT-kortti ja aikajana rinnakkain, oma tila (vaihtoehdot rinnakkain), valinta (pienemmät kuvat), ajastin (Anna asiakkaalle myös vaakatilassa, valmis-kortti ja painikkeet rinnakkain).
- Leveä ruutu: sivun sisältö keskellä enintään 720 dp, NYT-kortin ja tapahtumakortin kuvat isompina; tabletti vaakatasossa käyttää pystyasettelua keskipalstassa.
- Ajastin: sivu ei vieri, kellotaulu saa kaiken vapaan tilan (enintään 560 dp). Ohjaajan valmistelussa tauko ja lisäaika piilossa.
- NYT-kortin ja tapahtumakortin kuvan koko: aiempi `fillMaxWidth().sizeIn(max)` ei rajannut leveyttä; nyt kiinteä koko / `widthIn(max).fillMaxWidth()`.
- Näytön asento asiakaskohtaisesti (Etusivu-asetukset): automaattinen (puhelin pysty, tabletti vapaa), pysty, vaaka, vapaa. Ohjaajana aina vapaa.
- Mittaus: NakymaKoot*-testit piirtävät asiakkaan näkymät neljässä koossa (build/nakymakuvat); AdaptiveTest.

## 16.11.2026 – Kuka auttaa asiakasta
- Asiakkaan viestit puhuivat "aikuisesta", mikä ei sovi aikuisten asumisyksikköön. Uusi asiakaskohtainen asetus (Etusivu-asetukset): **Ohjaaja** (oletus), **Läheinen** tai **Aikuinen** (data/Helper.kt).
- Taivutetut tekstit: "Ohjaaja kertoo, kun lähdetään", "Näytä ohjaajalle", "Näytä viesti ohjaajalle. Aika jatkuu.", "Kerro ohjaajalle", jonon ja epäonnistuneen lähetyksen viestit sekä oman tilan ohjeteksti.
- Ohjaajan ohjetekstit kirjoitettu neutraaleiksi. Testi AuttajaTest varmistaa taivutuksen ja ettei asiakkaan teksteissä ole kiinteää "aikuinen"-sanaa.

## 16.11.2026 – Kuvakaappausten havainnot ja vapaa roolinvaihto pois
- Ensin–Sitten-ajastin asiakkaalla: lisäajan paikkaa ei enää varata koko ajaksi (näkyy vasta, kun aika on lopussa) eikä "Aika: 5 min" -riviä näytetä asiakkaalle → kellotaulu saa tilan (havainto: tyhjää painikkeiden alla).
- Valintapainikkeet (SegmentedChoice): jos vaihtoehto ei mahdu riville, vaihtoehdot allekkain eikä tekstiä katkaista ("Aut…", "Lähein…").
- Toiminnan alkamis- ja päättymisaika: painikkeet jakavat rivin, ei rivitystä kirjain kerrallaan ("Pää ttyy 14. 00").
- Päivän listan NYT-rivi: Aloita omalla rivillään koko leveydeltä, nimi ei katkea kesken sanan.
- Muutoskortti: kuvat pienempinä tavallisella puhelimella, Tarvitsen tauon mahtuu ruudulle.
- Odotetaan: vaihtoehdon nimi pienenee mahtumaan ("Lukemin…"); ohjaajan aloitusikkunan valinnat rivittyvät vierityksen sijaan.
- Tapahtuman kellonaika: tunti- ja minuuttipainikkeet mahtuvat kapeaan ikkunaan.
- Testitila (vapaa Asiakas/Ohjaaja-vaihto) oletuksena pois, uusi asetusavain (vanha "päällä" ei siirry). Ohjaajan etusivulla muistutus, jos PIN-lukitus ei ole käytössä.

## 16.11.2026 – Paikan laite (A5), vaihe 1: asukaspaketti
- Suunnitelma: docs/PAIKAN_LAITE_SUUNNITELMA.md (paikan laite, päällä/pois paikkakohtaisesti, mitä siirtyy, automaattinen siirto + Lähetä nyt, liitos paikkaan).
- link/ResidentPackage.kt: asukkaan paketti paikan laitteella (viikko, ohjelmat, kortit, muutokset, odotus, asetukset, asukkaan ryhmät ja yksiköt vain hänen osaltaan, kuvat ja äänet tiivisteellä) ja purku asukkaan puhelimeen. Muiden asukkaiden tiedot eivät siirry; asukkaan omat tiedot (oma tila, käytön seuranta, kuittaukset) säilyvät.
- Testi AsukaspakettiTest: sama päivä asukkaan puhelimessa, ei toisen asukkaan tietoja, kuvat vain kerran, paikan ryhmien korvaus.

## 16.11.2026 – Paikan laite (A5), vaiheet 2–3
- Yksikön yhteys: "Tämä laite on paikan laite". Asukkaan puhelin liitetään paikkaan kerran; paikan laitteella valitaan, kenen asukkaan puhelin se on.
- Siirto: salattu `pull`-pyyntö (versio + jo olevat kuvat). Paikan laite vastaa vain liitetylle puhelimelle ja vain sen asukkaan tiedoilla. Asukkaan puhelin hakee sovelluksen auetessa ja minuutin välein; käynnissä oleva päiväohjelma tai ajastin ei vaihdu kesken (purku odottaa enintään noin 20 min).
- Paikan laitteella asukkaittain: "perillä klo …" / "muutos odottaa". Asukkaan puhelimessa: "haettu klo …" ja "Hae tiedot nyt".

## 16.11.2026 – Tietosuoja ennen pilottia (kohta 5)
- T1 avaimet Keystoreen, T2 lukitusnäytön ilmoitukset, T3 pakollinen viennin salasana, T4 näytön lukitus paikan laitteelle, T5 ohjaajan näkymien piilotus, T6 kaikkien tietojen poisto.
- Laitteen tiedot -osio: automaattinen salattu varmuuskopio (koko laite, 7 uusinta) valittuun kansioon ja palautus. Testi LaitteenVarmuuskopioTest.

## 16.11.2026 – Ohjattu aloitus: yhteiset asetukset, perusrutiinit ja kopiointi
- Ohjattuun aloitukseen kaksi vaihetta: **Yhteiset asetukset** (ajan näyttö, ennakkovaroitus, lisäaika, auttajan sana, oma tila – kaikille kerralla) ja **Perusrutiinit** (valmis pohja, aika, päivät ja keille; jokainen saa oman ohjelman ja viikon kohdat).
- **Kopioi muille asukkaille**: asukkaan asetukset (Asetukset) ja päiväohjelma (ohjelman valikko). Kunkin oma näkymävalinta ja tuen taso säilyvät.
- data/ResidentCopy.kt, profiles/CopyToResidents.kt; testi KopiointiTest.

## 16.11.2026 – Testien Compose-tila (AppNotIdleException)
- Tarkistusajossa 4 Compose-testiä jumittui (60 s) tietosuoja- ja kopiointitestien jälkeen. Syy: testi kirjoittaa Composen tilaa ilman näkymää, Compose lähettää ilmoituksen pääsäikeelle ja Robolectric tyhjentää jonon testien välissä.
- Korjaus: uusi testisääntö `ComposeStateFlush` (ilmoittaa muutokset ja ajaa pääsäikeen jonon tyhjäksi testin lopussa) kaikkiin 24 Robolectric-testiluokkaan, joissa ei ole Compose-näkymää. Varmuuskopio: `varmuus/ennen-testien-tilakorjaus-2026-11-16`.

## 16.11.2026 – Värikoodaus, kello korteissa ja kotinäytön widget (tehty ennen pilottia)
- **Värikoodaus:** kuusi luokkaa (ruokailu, hygienia ja pukeutuminen, ulkoilu ja liikunta, lepo ja vapaa-aika, toiminta ja työ, lääke ja terveys) + ei luokkaa. Kortin alareunassa luokan väri ja isoissa kuvissa vasemmassa yläkulmassa merkki (muoto, ei pelkkä väri). Valmiilla korteilla oletusluokka; ohjaaja valitsee luokan viikko-ohjelman tapahtumassa ja omassa kortissa, ja nimeää luokat (Asetukset → Luokat ja värit). Asukaskohtainen päälle/pois (oletus päällä). Luokat siirtyvät paikan laitteelta asukkaan puhelimeen vain hänen omien korttiensa osalta.
- **Kello korteissa:** kellotaulu (valinnaisesti myös numeroina) isojen korttikuvien oikeassa alakulmassa: Nyt-kortti, päiväohjelman kellonaikavaiheet. Asukaskohtainen, oletus pois.
- **Kotinäytön widget:** pieni (Nyt) ja leveä (Nyt ja Seuraavaksi). Värit ja kello asukkaan asetusten mukaan; lääke- ja terveyskortit nimellä "Oma asia"; ei lukitusnäytölle; paikan laitteella aina pois; asukaskohtainen esto. Päivitys tapahtumien rajoilla, muutosten näkymishetkinä, kuittauksessa ja sovelluksen sulkeutuessa.
- Tarkastaja kävi läpi kaikki kolme; löydökset korjattu (mm. tietosuoja: muiden asukkaiden korttien luokat eivät lähde paketissa).

## 24.11.2026 – Ajantasaistus ja tietoturvakorjaukset
- Varmuuskopio: `varmuus/ennen-ajantasaistus-20261124`.
- **Vain lähiverkko:** vastaanotto (`LinkReceiverService`) sulkee yhteydet, jotka tulevat mobiilidatan, VPN:n tai internetin kautta (`link/LinkNetwork.kt`). Sallittu: Wi-Fi, Ethernet ja puhelimen jakama yhteyspiste (yksityiset osoitteet, oman lähiverkon osoitealue ja saapumisliitännän alue, myös IPv6).
- **Rivin kokoraja:** `LinkProtocol.readLineLimited` korvaa rajattoman `readLine`:n. Pyyntö enintään 2 M merkkiä ja 30 s kokonaisaika (hidas tiputtelu ei varaa yhteyksiä), pariliitoksen ja kuittausten rivit 64 k, asukkaan paketti noin 28 M (johdettu median enimmäiskoosta 12 Mt). Yli 12 Mt:n yksittäinen tiedosto jätetään siirrosta (ei loputonta uudelleenhakua).
- **Salaisuuksia ei tallenneta salaamatta:** `KeyVault.seal` palauttaa null, jos salaus epäonnistuu laitteessa (salaamaton arvo vain testiympäristössä, jossa Keystorea ei ole). Pariliitos epäonnistuu näkyvästi molemmissa laitteissa (ohjaajan puhelimessa ilmoitus), automaattisen varmuuskopion käyttöönotto näyttää virheen ja vapauttaa kansion luvan, palautus salaa avaimet ennen tallennusta (`LinkStore.restorePeers`), joten salaamaton arvo ei käy levyllä.
- Tarkastaja kävi muutokset läpi kahdesti; löydökset korjattu (VPN, yhteyspisteen IPv6, paketin raja ja muisti, kokonaisaikaraja, palautus).
- Testi `LinkSecurityTest`.
- Dokumentit: mainin dokumentit (HANDOFF, tutkielma v1.7, yksikkömallin suunnitelma) yhdistetty haaraan; tutkielma v1.8 (P9 tarkennettu: verkko-oikeus vain lähiverkon siirtoon; tilat 15.–16.11. töiden mukaan); tietosuojan puutelista; opas ja muistiinpanot (verkko-oikeus, mobiilidata); `tools/pc/kahden-puhelimen-testi.ps1` lisätty repoon.
- Sovittu: ei uusia ominaisuuksia ennen puhelintestejä, kahden laitteen siirtotestiä ja yhdistämistä mainiin.
- **Täysi tarkistus 24.11. klo 7.43:** käännös OK, uudet tietoturvatestit OK. Kaksi estettä, kumpikaan ei tämän päivän muutoksista:
  - Lint: 3 × MissingPermission (LinkNotify, kaksi 15.11. alkaen, yksi tänään). Korjattu: ilmoitus vain luvan kanssa (`post`).
  - R11 (`ClientScreenFitTest`): etusivun Lähimmät-tilassa NYT-kortti + kaksi seuraavaa ei mahtunut tavalliseen puhelimeen aamulla (toinen seuraava 51 dp ruudun alla). Testi oli mennyt läpi vain iltapäivisin, koska se käytti oikeaa kelloa. Sovittu korjaus: Lähimmät näyttää niin monta seuraavaa kuin mahtuu (viimeinen rivi mitataan näkyvää aluetta vastaan, mittaamaton rivi näkymätön → ei välähdystä); testin kello lukitaan aamuun (`data/AppClock.kt`). Uusi testi: tavallisella puhelimella näkyy 08.00, 09.00 jää pois.
- **Uusi täysi tarkistus 24.11. klo 8.04 (3530241):** käännös, kaikki yksikkötestit ja lint (0 virhettä) OK.

## 24.11.2026 – Kahden laitteen siirtotesti automaattiseksi
- `aja-aikapolku.ps1 -kaksiLaitetta` → `kahden-puhelimen-testi.ps1 -vaihe automaatti`: asentaa sovelluksen ja testipaketin kahteen laitteeseen (tabletti = paikan laite) ja ajaa testit yhtä aikaa. Laitteet etenevät toistensa näkyvien tulosten mukaan (liitospyyntö, perillä-tila, saapunut viesti), eivät PC:n tahdistamina.
- Paikan laite (`KaksiLaitettaPaikkaDeviceTest`): Aino ja Eero yksikössä, liitoksen hyväksyntä Ainolle, perillä-tila, muutos (uusi nimi ja kuva; vain uusi kuva lähtee), viestit, liitoksen poisto.
- Asukkaan puhelin (`KaksiLaitettaAsukasDeviceTest`): haku verkosta, liitos, Ainon tiedot ja kuva, ei Eeron tietoja, käynnissä oleva ohjelma ei vaihdu kesken, viesti, Wi-Fi pois/takaisin (jono), poistettu liitos ei saa tietoja.
- Koodit verrataan lokeista (sama kuusinumeroinen koodi molemmissa). Laitteiden omat tiedot talteen ja palautus (`PrefsSnapshot`, nyt yhteinen androidTest-tiedosto).
- Asennus: virheen syy näkyviin, uusi yritys laitteen hyväksynnän jälkeen; Wi-Fi luetaan myös `cmd wifi status`ista; skriptit UTF-8 BOM:lla.

## 30.11.2026 – Ohjattu aloitus kohdejoukoittain
- Varmuuskopio ensin: haara `varmuus/ennen-kohdejoukko-20261130` (072c61b) ja zip PC:n kansioon `varmuuskopiot/`. Ei muuteta.
- Vaihe 3 "Yhteiset kohdat": koko yksikkö (oletuksena ruokailut), sitten alayksiköiden ja valittujen asukkaiden omat kohdat. Kohta = kortti, aika arkena/viikonloppuna, viikonpäivät; alayksikölle pikavalinta "Aamiainen eri aikaan"; mikä tahansa kortti kirjastosta.
- Tarkempi voittaa (`UnitSetup.buildWithNotes`): alayksikön korvaus siirtää yksikön kohdan muille alayksiköille (uusi asukas saa myöhemmin oikean ajan), yksikön suorille asukkaille poikkeus; valittujen asukkaiden korvaus asukaskohtaisena poikkeuksena. Tietomalli ja ajonaikainen päättely ennallaan.
- Esikatselussa huomiot: mikä korvaa minkä, sama kortti kahdesta yhtä tarkasta joukosta, valittujen asukkaiden kohta toiminnan aikana.
- "Kuka"-valintaan pikavalinnat Kaikki ja Koko <alayksikkö> (toiminnat, perusrutiinit, valitut asukkaat).
- Tarkastaja: ei käännösvirheitä. Korjattu: valittujen asukkaiden korvaukset lähteellisinä poikkeuksina, jotka lasketaan uudelleen jokaisessa ryhmän muokkauksessa (`UnitOverrides`; ennen jäsenen poisto olisi jättänyt kohdan pysyvästi pois); itse lisätyn yksikön kohdan voi poistaa; kohta ilman päiviä estää etenemisen; nimettömän alayksikön joukko piiloon; `key()` kohdejoukoille. Rajoitukset kirjattu suunnitelmaan.
- Testit: `UnitSetupTest` +12 (16 yhteensä) ja `UnitsTest` ajettu pilvessä JVM-harnessilla, kaikki OK. Käännös, Robolectric-testit ja lint PC:llä.

## 30.11.2026 – Yksikön poisto
- Varmuuskopio: haara `varmuus/ennen-yksikon-poisto-20261130` (c0a973a) ja zip PC:lle.
- Yksikön ⋮-valikossa "Poista yksikkö": vaihe 1 valinnat (alayksiköt kaikilta tasoilta ja yksikön omat toiminnat/ryhmät oletuksena, asukkaat ei), jaetut ryhmät säilyvät aina, viimeisin automaattinen varmuuskopio ja "Ota varmuuskopio nyt"; vaihe 2 yhteenveto ja vahvistus, asukkaiden poisto kirjoitetulla POISTA-vahvistuksella.
- Alayksiköt säilytettäessä ne siirtyvät poistetun yksikön yläyksikön alle; vain suorat asukkaat koskevat poistoa.
- Asiakkaan poisto (kaikki reitit) poistaa nyt myös hänen puhelimensa liitoksen paikan laitteelta.
- Logiikka `UnitDeletion` (puhdas), `GroupStore.replaceAll`; testit `UnitDeletionTest` (9, ajettu pilvessä JVM-harnessilla).
- Tarkastaja: ei käännösvirheitä. Korjattu: asukasta, joka kuuluu myös säilyvään yksikköön, ei poisteta (näytetään erikseen); poisto ei etene varmuuskopion ollessa kesken; poisto taustasäikeessä ja kerran (ei tuplapainallusta); ikkuna ja poisto samasta tallennetusta tilasta; silmukan yläyksikkö; laskuri vain olemassa oleville asiakkaille; toggleable-valinnat.

## 30.11.2026 – Asukaskierros ja Oikeudet ja päätökset (B6)
- Varmuuskopio: `varmuus/ennen-asukaskierros-20261130` (7fb0316) ja zip PC:lle.
- Asukaskierros (7 kysymystä, jatkettavissa): omat menot ja muistutukset, kuvat ja äänet (oma ennakkovaroitusäänite), mieluisat (CardLibraryDialogin ylimpänä), kuormitus → ehdotukset vahvistettaviksi (`StressSuggestions`), "Muu" vapaa teksti rajattuna, muutosten näkymisen oletus (`ChangeStore.setDefaultReveal`), B6, yhteenveto.
- Avaus: ohjatun aloituksen jälkeen, Asetukset → Asukkaan omat asiat, etusivun muistutukset (kesken / tarkistus myöhässä).
- Tarkastaja (kaksi kierrosta): ei käännösvirheitä. Korjattu mm. yläpalkin takaisin-nuoli (tallentaa), roolinvaihto vie aina aloitukseen (asukas ei näe ohjaajan sivuja), avauspyyntö kulutetaan heti, B6-muutokset vaativat nimikirjaimet ja kirjautuvat lokiin, itse tehtävät asetukset puskurissa (Peruuta ei muuta), kortit oikealta asukkaalta, mieluisat vierityksessä, muutosten näkymisen oletus omalla avaimella, tallennus vain muuttuneille kentille.
- Tallennus `ProfileScope.RESIDENT` (poistuu asukkaan mukana, varmuuskopioon ja vientiin, ei asukkaan puhelimeen). Testit `ResidentRoundTest` (8, JVM), `ResidentInfoStoreTest` (Robolectric).

## 30.11.2026 – Puhelintestit uusille toiminnoille
- Varmuuskopio: `varmuus/ennen-laitetestit-20261130` (f8486eb) ja zip PC:lle; PC:n skriptistä kopio `aja-aikapolku.ps1.ennen-laitetestit-20261130`.
- `UiDeviceTest` (yhteinen pohja: tiedot talteen ja palautus, testitila, apufunktiot), `KohdejoukkoDeviceTest`, `YksikonPoistoDeviceTest`, `AsukaskierrosDeviceTest`; lisätty skriptin oletuslistaan (repo ja PC:n kopio).
- KasinTestitDeviceTest: muistutus saapuu ilmoituksena (oma meno 3 min päähän, odotus enintään 4 min), asukaskierroksen äänitys tallentuu (mikrofonilupa adb:llä), vaakatilan kuvakaappaukset (ohjattu aloitus, poisto, asukaskierros) → skripti hakee kansioon `AikaPolku-vaaka`. Kamera jää käsin. Skriptiin vaakakuvien haku (repo ja PC:n kopio; vanha talteen `aja-aikapolku.ps1.ennen-kasintestit-20261130`).

## 30.11.2026 – Vaakatilan asettelu
- Havainto vaakatilan kuvista (KasinTestitDeviceTest, OnePlus 12R): tilarivi, ohjaajan palkki ja sivun otsikko veivät noin 40 % korkeudesta; asukaskierroksen tarjouksen nimet jäivät piiloon ja poiston varoitus jäi kentän alle. Puhelimen AikaPolku-ilmoitukset olivat pois päältä (todellinen havainto, ei testivirhe).
- Varmuuskopio: `varmuus/ennen-vaakatila-20261130` (b8d418e) ja zip PC:lle.
- Matalalla ruudulla ohjaajan rooli ja "Asiakkaaksi" siirtyvät sivun yläpalkkiin (tumma palkki); aloitussivulla erillinen palkki kuten ennen. Pystytila ennallaan.
- `AdaptiveAlertDialog`: matalalla ruudulla koko näytön ikkuna, painikkeet aina näkyvissä. Käytössä asukaskierroksen tarjouksessa (nimet rinnakkain) ja yksikön poiston molemmissa vaiheissa.
- KasinTestitDeviceTest tarkistaa vaakatilassa, että tarjouksen nimet ja poiston vahvistuspainike näkyvät.
- Tarkastaja: ei estäviä virheitä. Korjattu: aloitussivulla roolipalkki samassa yläpalkin paikassa (ei välähdystä sivua vaihdettaessa), koko näytön ikkunassa ohjaajan rooli ja "Asiakkaaksi" ylhäällä, ikkunan painikkeet oikealla allekkain ja otsikko piiloon näppäimistön ollessa auki, yläpalkit huomioivat sivun järjestelmäalueet (navigointipalkki, kameran kohta), roolin teksti valkoinen ja lihavoitu, nimet rivittyvät pystytilassa kuten ennen.
- Testi tarkistaa lisäksi, että ruutu on vaakatasossa, "Asiakkaaksi" näkyy täsmälleen kerran aloituksessa ja sivulla, ja vahvistuspainike näkyy näppäimistön kanssa (kuva `p4-poisto-nappaimisto`). Avoin pikkuasia ennestään: ikkuna sulkeutuu, jos puhelinta käännetään ikkunan ollessa auki.
- Puhelintesti 1 (88fe201, OK 3/3, 537 yksikkötestiä, lint 0): yläpalkki toimii, mutta koko näytön ikkuna siirtyi tilarivin ja kameran verran, jolloin oikean reunan ja alareunan painikkeet jäivät osin ruudun ulkopuolelle ja näppäimistö peitti kentän. Korjaus: ikkuna reunasta reunaan (`decorFitsSystemWindows = false`), väistö omilla reunuksilla. Yläpalkin roolille enemmän tilaa (asiakkaan nimi näkyviin). Testi tarkistaa nyt, että painikkeet ja kenttä ovat kokonaan ruudun sisällä.
- Puhelintesti 2 (13d2de0): uusi rajatarkistus löysi saman vian (Myöhemmin x=1992, leveys 423, ruutu 2376): ikkuna oli yhä siirtynyt tilarivin ja kameran verran. Korjaus: ikkunan kehys koko näytölle (`fitInsetsTypes = 0`, kameran kohta sallittu), sisältö väistää alueet itse. Yläpalkin rooliteksti lyhyemmäksi ("OHJAAJAN TILA · Aino").
- Puhelintesti 3–4: ikkunat mahtuvat ruudulle (painikkeet oikealla, rooli ylhäällä). Näppäimistön kanssa ikkuna siirtyi ylös (adjustPan) ja painikkeet jäivät ruudun yläpuolelle. Korjaus: ikkuna ei siirry (adjustResize, sisältö väistää näppäimistön), ja näppäimistön ollessa auki rooli ja otsikko piiloon ja painikkeet sisällön viereen samalle riville (vaakatilassa näppäimistö vie noin 2/3 korkeudesta). Rooli palaa, kun näppäimistö sulkeutuu.
- Puhelintesti 5 (444b51c): OK 3/3. Näppäimistön kanssa kenttä, Takaisin ja Poista näkyvät yhdellä rivillä näppäimistön yläpuolella. Pieni jäänne: näppäimistön ollessa auki tilarivin kuvakkeet ovat vaalealla pohjalla haaleat.

## 30.11.2026 – Suunnittelutila (docs/SUUNNITTELUTILA.md)
- Varmuuskopio: `varmuus/ennen-suunnittelutila-20261130` (3106db8) ja zip PC:lle; PC:n skriptistä kopio `aja-aikapolku.ps1.ennen-suunnittelutila-20261130`.
- Päätös: usealle asukkaalle lisätty kohta on aina nimetty joukko; jäsenet näkyvät puussa, viikossa, tiedoissa ja asukkaan kohdalla.
- `planner/Planner.kt` (puhdas logiikka, `PlannerTest` 9), `planner/PlannerStore.kt` (tallennusrajapinta), `planner/PlannerScreen.kt`: leveys ≥ 1100 dp kolme palaa, 700–1100 dp puu tai tiedot + viikko, kapea yksi kerrallaan. Avaus: Yksiköt ja ryhmät → Viikon suunnittelu.
- Tarkastaja: kaksi käännösvirhettä korjattu. Lisäksi vaikutus lasketaan kaikille asukkaille ("Muuttuu myös"), viikon sarakkeet vähintään 100 dp (vierii sivuttain), lomakorttien nimet ja ei päällekkäisyyksiä lomien kanssa, ikkunat säilyvät käännettäessä (paitsi vaikutusikkuna), päällekkäisyys myös tekstinä, viimeisen jäsenen poisto poistaa joukon vahvistuksella, kohdejoukkoon ei lisätä kohtia, toistuva poikkeus korvaa aiemman poikkeuksen.
- Avoinna: kortin kuva lisättävälle kohdalle (nyt nimi ilman kuvaa), "vain tältä kerralta" -poikkeus, yksikkörajaus (UnitScope).
- Puhelintesti OK (a7dc97b): pystytilassa valinta, viikko, tiedot, poikkeus vaikutuksineen ja uusi joukko; vaakatilassa puu tai tiedot + viikko. Matkan varrella: puhelin vaakatasossa on noin 650 dp (kaksi palaa jo 600 dp:stä), viikon otsikko ja vaihto samalle riville, testi napauttaa viikon kohdan semanttisesti (vieritys sisäkkäisissä vierityksissä jumitti ajon). Puhelimen vaakatila on ahdas (yksi kohta per sarake näkyvissä); varsinainen kohde on tabletti.
