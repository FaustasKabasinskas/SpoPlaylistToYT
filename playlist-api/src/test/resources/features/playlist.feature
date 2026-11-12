Feature: Grojaraščių ir dainų valdymas

  Scenario: 6.1. Grojaraščio importavimas
    Given Išorinis "Spotify" API veikia sklandžiai
    When Vartotojas pateikia galiojantį grojaraščio ID
    Then Sistema išsaugo grojaraštį duomenų bazėje
    And Sistema grąžina sėkmingo importavimo statusą su išsaugotų dainų sąrašu

  Scenario: 6.2. Grojaraščio ištrinimas
    Given Duomenų bazėje egzistuoja išsaugotas grojaraštis su konkrečiu ID
    When Vartotojas siunčia užklausą ištrinti grojaraštį pagal jo ID
    Then Sistema visam laikui pašalina tą grojaraštį ir visas jam priklausančias dainas iš duomenų bazės
    And Sistema grąžina sėkmingo ištrynimo patvirtinimą

  Scenario: 6.3. Grojaraščio įvertinimas
    Given Duomenų bazėje egzistuoja išsaugotas grojaraštis
    When Vartotojas pateikia grojaraščio įvertinimą 5
    Then Sistema atnaujina grojaraščio informaciją duomenų bazėje, priskirdama jam naują bendrą įvertinimą
    And Sistema grąžina atnaujintus grojaraščio duomenis su išsaugotu įvertinimu

  Scenario: 6.4. Dainos ištrinimas
    Given Duomenų bazėje egzistuoja grojaraštis su išsaugota daina
    When Vartotojas siunčia užklausą ištrinti konkrečią dainą pagal jos ID
    Then Sistema visam laikui pašalina tą dainą iš duomenų bazės
    And Sistema grąžina sėkmingo ištrynimo patvirtinimą

  Scenario: 6.5. Dainos vertinimas
    Given Duomenų bazėje egzistuoja išsaugota daina
    When Vartotojas pateikia dainos įvertinimą 4
    Then Sistema atnaujina dainos informaciją duomenų bazėje, priskirdama naują įvertinimą
    And Sistema grąžina atnaujintus dainos duomenis

  Scenario Outline: 6.6. Grojaraščio paieškos testavimas
    Given Duomenų bazė yra paruošta testui su egzistuojančiu grojaraščiu <exists>
    When Vartotojas bando gauti informaciją apie grojaraštį su ID <grojarascio_id>
    Then Sistema grąžina statusą <statuso_kodas>

    Examples:
      | grojarascio_id | exists     | statuso_kodas |
      | 1              | 1          | 200           |
      | 99999          | 0          | 404           |

  Scenario Outline: 6.7. Klaidingo Spotify ID importavimas
    Given Išorinis "Spotify" API veikia sklandžiai
    When Vartotojas bando importuoti grojaraštį su neteisingu ID "<blogas_id>"
    Then Sistema grąžina klaidos kodą <statuso_kodas>
    And Sistema neprideda jokio naujo grojaraščio į duomenų bazę

    Examples:
      | blogas_id          | statuso_kodas |
      | neteisingasID_123  | 400           |
      | fake_spotify_id_!! | 400           |