# Playlist API

Programa importuoja grojaraštį iš Spotify, kiekvienai dainai suranda YouTube nuorodą ir išsaugo viską duomenų bazėje. Grojaraščius ir dainas galima peržiūrėti, įvertinti (0–5) ir ištrinti.

- `playlist-api/` – backend (Spring Boot REST API, H2 DB)
- `playlist-api-frontend/` – frontend (Vue 3)

## Komanda

| Narys | Atsakomybės |
|---|---|
| Faustas Kabasinskas, PI24 | viskas: programa, testai, CI, dokumentacija |

## Reikalinga

- Java 17+
- Node.js 22 (tik frontend'ui)
- Maven atskirai nereikalingas – naudojamas `mvnw` (Maven Wrapper)

## Paleidimas

Spotify API raktas laikomas aplinkos kintamajame (testams jo nereikia):

```powershell
$env:RAPIDAPI_KEY="tavo_raktas"
```

Backend (http://localhost:8997):

```powershell
cd playlist-api
.\mvnw.cmd spring-boot:run
```

Frontend (nuoroda cmd/powershell'e):

```powershell
cd playlist-api-frontend
npm install
npm run dev
```

## Testai

Visos komandos – iš `playlist-api` aplanko:

```powershell
# visi testai + padengimas (be Cucumber, live (projekte neskaiciuojami) )
.\mvnw.cmd clean verify

# tik unit testai + padengimas
.\mvnw.cmd clean test "-Dgroups=unit" jacoco:report

# tik integraciniai testai
.\mvnw.cmd test "-Dgroups=integration"
```

Padengimo ataskaita: `playlist-api/target/site/jacoco/index.html`

Jei padengimas mažesnis nei 70 %, build'as neveikia.

## CI (GitHub Actions)

Kiekvienas Push ir Pull Request paleidžia visus testus ir skaičiuoja padengimą (`.github/workflows/ci.yml`).

Paskutinis vykdymas:

![CI rezultatas](docs/ci-success.png)
