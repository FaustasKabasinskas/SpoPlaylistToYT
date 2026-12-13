# Kokybės strategija – Playlist API

Faustas Kabašinskas, PI24

Programa importuoja grojaraščius iš Spotify (per RapidAPI), kiekvienai dainai suranda YouTube nuorodą, viską įrašo į H2 duomenų bazę ir leidžia grojaraščius bei dainas vertinti ir trinti.

Testams naudoju JUnit, Mockito, Spring Boot Test, H2, padengimą skaičiuoja JaCoCo, o testus paleidžia GitHub Actions. Taip pat yra anksčiau sukurti testai su būtent API duomenimis kurie yra tikrinami programavimo aplinkoje.

---

## 1. Kas gali labiausiai sugesti (3 rizikos)

### R1. Importas iš Spotify

Tai pagrindinė programos funkcija, ji priklauso nuo svetimo API. Jis gali nieko negrąžinti, grąžinti tuščią grojaraštį, arba iš vis nenurodyti dainų laukuose.

#### Kaip testuoju:
- **Unit:** importą darau su keliais failais: su tikru Spotify /playlist json atsakymu (10 dainų, išsaugotas kaip JSON failas), su specialiai sugadintais duomenimis: be nuotraukų, be atlikėjų, track: null. Pridedu ir atsarginį kelią/failą, kai dainos parsiunčiamos per /playlist_tracks. JSON į Java objektų konvertavimas. Jei Spotify pakeistų formatą, iš testų tai būtų galima pamatyti.
- **Integraciniai:** po importo DB atsiranda grojaraštis ir 10 dainų, o nepavykęs importas DB nieko nepalieka.

### R2. Duomenų vientisumas (trynimas ir vertinimas)

Jei čia būtų klaida, būtų įrašyti nesąmoningi įvertinimai, blogi duomenys, galbūt lūžtų programa.

#### Kaip testuoju:
- **Unit:** įvertinimas −1, 6, 100 gražina code:400; neegzistuojantis ID: 404.
- **Integraciniai (su DB):** ištrynus grojaraštį, dingsta ir jo dainos, ištrynant vieną dainą, kitos lieka. Tikrinama ar vertinimas tikrai išsaugomas DB, o neteisingas įvertinimas seno įvertinimo nepakeičia.

### R3. Išoriniai API nepasiekiami

Spotify API yra su limitais, o vieši Invidious API (YouTube) yra lėti, gali padaryt API nebepasiekiamus. Jei testai pastoviai kviestų tikrus API tada greitai pasiektų limitus ir jie kristų be jokios klaidos mano kode, o CI įdėt reikėtų rakto.

#### Kaip sprendžiu:
- Visuose CI testuose Spotify ir YouTube pakeisti Mockito mock'ais (ExternalApiMocksConfig). Testai neprisijungia prie interneto, rakto nereikia, o rezultatas visada tas pats.
- Testams naudojama atskira **in-memory H2** DB (`application-test.properties`), todėl tikri duomenys neliečiami.
- Papildomai turiu **live testą** (`PlaylistResourceTestWithLiveAPI`), kuris kviečia tikrą Spotify. Jį paleidžiu rankiniu būdu IntelliJ, su `RAPIDAPI_KEY`, kad patikrinčiau, ar API dar nepasikeitė. CI jo nevykdo.

---

## 2. Testų piramidė

```
        UI          – nėra
    Integraciniai   – 14 testų
Unit                – 33 testai
```

| Lygis | Kiek | Kas tikra, kas mock | Ką tikrina |
|---|---|---|---|
| **Unit** | 33 | viskas mockinta, be Spring ir be DB | `PlaylistResource` pagrindinę logiką (19), DTO konvertavimą (7), modelius (7) |
| **Integraciniai** | 14 | tikri Spring + JPA + H2, mock'ai - API responses | ar duomenys tikrai įrašomi į DB ir iš jos ištrinami |

Testai suskirstyti su @Tag("unit") ir @Tag("integration").

Visose grupėse yra visų trijų tipų atvejų:
- **happy path:** importas → 201, įvertinimas išsaugomas, trynimas → 204;
- **ribinių:** įvertinimai 0 ir 5, tuščias grojaraštis be viršelio, daina be atlikėjų ar nuotraukos;
- **neigiamų:** blogas ID → 400, neegzistuojantis įrašas → 404, įvertinimas už ribų ar `null` → 400.

---
## 3. Rezultatai

| | Testų | Eilučių padengimas |Metodų padengimas|
|---|---|---|---|
| Tik unit testai | 33 |      219/300 (73%)| 73/98 (75%)|
| Visi testai | 47 |     243/300 (81%)| 91/98 (93%)|


Mažiausiai padengtas `service` paketas (Spotify ir YouTube klientai), nes testuose jie mockinami. Pagrindinė logika (`PlaylistResource`) padengta 99 %.

---

## 4. CI (GitHub Actions)

`.github/workflows/ci.yml` paleidžiamas po kiekvieno `push` ir Pull Request:
1. įdiegia Java 17.
2. paleidžia `./mvnw clean verify`.
3. JaCoCo patikrina ribą: jei padengimas < 70 %.
4. įkelia HTML tipu padengimo ataskaitą.


---

## 5. Ką testai rado

Rašydamas testus radau 3 tikras klaidas ir jas pataisiau:

| # | Klaida | Pataisymas |
|---|---|---|
| D1 | Importuojant tuščią grojaraštį (be dainų ir be viršelio) programa lūždavo su 500, nes kodas kviesdavo `images.get(0)` | patikrinu, ar sąrašas netuščias |
| D2 | `{"rating": null}` → `NullPointerException` → 500 | padariau `extractRating()`, grąžina 400 |
| D3 | Buvo priimami bet kokie įvertinimai (−1, 100), nors leidžiama tik 0–5 | validacija → 400 |

Dar ištaisiau - API raktas buvo įrašytas tiesiai į `application.properties`, todėl perkėliau jį į `RAPIDAPI_KEY` aplinkos kintamąjį.

---

## 6. Kas netestuojama

- Tikri Spotify ir YouTube kvietimai CI'je dėl limitų. Tikrinu juos live testu rankiniu būdu.
- Vue sąsaja dėl laiko. Ją tikrinau seniau rankiniu būdu (taip ir buvo žinoma dėl reitingavimo problemų). Visa kita paprasta ir veikia.

