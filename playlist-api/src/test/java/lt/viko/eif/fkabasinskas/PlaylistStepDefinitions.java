package lt.viko.eif.fkabasinskas;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.cucumber.java.Before;
import io.cucumber.java.en.And;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.When;
import io.cucumber.java.en.Then;
import io.cucumber.spring.CucumberContextConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import lt.viko.eif.fkabasinskas.model.Playlist;
import lt.viko.eif.fkabasinskas.model.TrackItem;
import lt.viko.eif.fkabasinskas.repository.PlaylistRepository;
import lt.viko.eif.fkabasinskas.repository.TrackItemRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.TestPropertySource;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@CucumberContextConfiguration
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        classes = PlaylistApiApplication.class)
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:testdb",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
public class PlaylistStepDefinitions {

    @LocalServerPort
    private int port;

    private final HttpClient httpClient = HttpClient.newHttpClient();
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Autowired
    private PlaylistRepository playlistRepository;

    @Autowired
    private TrackItemRepository trackItemRepository;

    private HttpResponse<String> paskutinisAtsakymas;
    private int grojarascioId;
    private int dainosId;
    private int naujasIvertinimas;

    private String url(String path) {
        return "http://localhost:" + port + "/api" + path;
    }

    @Before
    public void setup() {
        trackItemRepository.deleteAll();
        playlistRepository.deleteAll();
    }

    // ==============================
    // 6.1. Grojaraščio importavimas
    // ==============================

    @Given("Išorinis {string} API veikia sklandžiai")
    public void isorinis_api_veikia_sklandziai(String apiName) {
        assertTrue(true);
    }

    @When("Vartotojas pateikia galiojantį grojaraščio ID")
    public void vartotojas_pateikia_galiojanti_grojarascio_id() throws Exception {
        String spotifyId = "37i9dQZF1DXcBWIGoYBM5M";
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url("/playlists/import/" + spotifyId)))
                .POST(HttpRequest.BodyPublishers.noBody())
                .build();
        paskutinisAtsakymas = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
    }

    @Then("Sistema išsaugo grojaraštį duomenų bazėje")
    public void sistema_issaugo_grojarasti_duomenu_bazeje() throws Exception {
        JsonNode json = objectMapper.readTree(paskutinisAtsakymas.body());
        grojarascioId = json.get("id").asInt();
        assertTrue(playlistRepository.existsById(grojarascioId));
    }

    @Then("Sistema grąžina sėkmingo importavimo statusą su išsaugotų dainų sąrašu")
    public void sistema_grazina_sekmingo_importavimo_statusa() throws Exception {
        assertEquals(201, paskutinisAtsakymas.statusCode());
        JsonNode json = objectMapper.readTree(paskutinisAtsakymas.body());
        assertTrue(json.has("tracks"));
        assertTrue(json.get("tracks").size() > 0);
    }

    // =============================
    // 6.2. Grojaraščio ištrinimas
    // =============================

    @Given("Duomenų bazėje egzistuoja išsaugotas grojaraštis su konkrečiu ID")
    public void duomenu_bazeje_egzistuoja_issaugotas_grojarastis() {
        Playlist p = new Playlist();
        p.setName("Testinis grojarastis trynimui");
        p = playlistRepository.save(p);
        grojarascioId = p.getId();
    }

    @When("Vartotojas siunčia užklausą ištrinti grojaraštį pagal jo ID")
    public void vartotojas_siuncia_uzklausa_istrinti_grojarasti() throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url("/playlists/" + grojarascioId)))
                .DELETE()
                .build();
        paskutinisAtsakymas = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
    }

    @Then("Sistema visam laikui pašalina tą grojaraštį ir visas jam priklausančias dainas iš duomenų bazės")
    public void sistema_visam_laikui_pasalina_grojarasti() {
        assertFalse(playlistRepository.existsById(grojarascioId));
    }

    @Then("Sistema grąžina sėkmingo ištrynimo patvirtinimą")
    public void sistema_grazina_sekmingo_istrynimo_patvirtinima() {
        assertEquals(204, paskutinisAtsakymas.statusCode());
    }

    // ==============================
    // 6.3. Grojaraščio įvertinimas
    // ==============================

    @Given("Duomenų bazėje egzistuoja išsaugotas grojaraštis")
    public void duomenu_bazeje_egzistuoja_grojarastis() {
        Playlist p = new Playlist();
        p.setName("Grojarastis vertinimui");
        p.setRating(0);
        p = playlistRepository.save(p);
        grojarascioId = p.getId();
    }

    @When("Vartotojas pateikia grojaraščio įvertinimą {int}")
    public void vartotojas_pateikia_grojarascio_ivertinima(Integer balas) throws Exception {
        naujasIvertinimas = balas;
        String jsonBody = objectMapper.writeValueAsString(Map.of("rating", naujasIvertinimas));

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url("/playlists/" + grojarascioId + "/rate")))
                .method("PATCH", HttpRequest.BodyPublishers.ofString(jsonBody))
                .header("Content-Type", "application/json")
                .build();
        paskutinisAtsakymas = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
    }

    @Then("Sistema atnaujina grojaraščio informaciją duomenų bazėje, priskirdama jam naują bendrą įvertinimą")
    public void sistema_atnaujina_grojarascio_informacija() {
        Playlist dbPlaylist = playlistRepository.findById(grojarascioId).orElseThrow();
        assertEquals(naujasIvertinimas, dbPlaylist.getRating());
    }

    @Then("Sistema grąžina atnaujintus grojaraščio duomenis su išsaugotu įvertinimu")
    public void sistema_grazina_atnaujintus_grojarascio_duomenis() throws Exception {
        assertEquals(200, paskutinisAtsakymas.statusCode());
        JsonNode json = objectMapper.readTree(paskutinisAtsakymas.body());
        assertEquals(naujasIvertinimas, json.get("rating").asInt());
    }

    // =======================
    // 6.4. Dainos ištrinimas
    // =======================

    @Given("Duomenų bazėje egzistuoja grojaraštis su išsaugota daina")
    public void duomenu_bazeje_egzistuoja_grojarastis_su_daina() {
        Playlist p = new Playlist();
        p = playlistRepository.save(p);

        TrackItem t = new TrackItem();
        t.setSongTitle("Daina trynimui");
        t.setPlaylist(p);
        t = trackItemRepository.save(t);

        dainosId = t.getId();
    }

    @When("Vartotojas siunčia užklausą ištrinti konkrečią dainą pagal jos ID")
    public void vartotojas_siuncia_uzklausa_istrinti_daina() throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url("/tracks/" + dainosId)))
                .DELETE()
                .build();
        paskutinisAtsakymas = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
    }

    @Then("Sistema visam laikui pašalina tą dainą iš duomenų bazės")
    public void sistema_visam_laikui_pasalina_daina() {
        assertFalse(trackItemRepository.existsById(dainosId));
    }

    // ========================
    // 6.5. Dainos vertinimas
    // ========================

    @Given("Duomenų bazėje egzistuoja išsaugota daina")
    public void duomenu_bazeje_egzistuoja_daina() {
        Playlist p = new Playlist();
        p = playlistRepository.save(p);

        TrackItem t = new TrackItem();
        t.setSongTitle("Daina vertinimui");
        t.setPersonalRating(0);
        t.setPlaylist(p);
        t = trackItemRepository.save(t);

        dainosId = t.getId();
    }

    @When("Vartotojas pateikia dainos įvertinimą {int}")
    public void vartotojas_pateikia_dainos_ivertinima(Integer balas) throws Exception {
        naujasIvertinimas = balas;
        String jsonBody = objectMapper.writeValueAsString(Map.of("rating", naujasIvertinimas));

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url("/tracks/" + dainosId + "/rate")))
                .method("PATCH", HttpRequest.BodyPublishers.ofString(jsonBody))
                .header("Content-Type", "application/json")
                .build();
        paskutinisAtsakymas = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
    }

    @Then("Sistema atnaujina dainos informaciją duomenų bazėje, priskirdama naują įvertinimą")
    public void sistema_atnaujina_dainos_informacija_daina() {
        TrackItem dbTrack = trackItemRepository.findById(dainosId).orElseThrow();
        assertEquals(naujasIvertinimas, dbTrack.getPersonalRating());
    }

    @Then("Sistema grąžina atnaujintus dainos duomenis")
    public void sistema_grazina_atnaujintus_dainos_duomenis() throws Exception {
        assertEquals(200, paskutinisAtsakymas.statusCode());
        JsonNode json = objectMapper.readTree(paskutinisAtsakymas.body());
        assertEquals(naujasIvertinimas, json.get("personalRating").asInt());
    }


    // ===========================================
    // 6.6. Neegzistuojančio grojaraščio paieška
    // ===========================================

    @Given("Duomenų bazė yra paruošta testui su egzistuojančiu grojaraščiu {int}")
    public void duomenu_baze_yra_paruosta_testui_su_egzistuojanciu_grojarasciu(Integer egzistuoja) {
        if (egzistuoja==1) {
            Playlist p = new Playlist();
            p.setName("Egzistuojantis");
            playlistRepository.save(p);
            grojarascioId = p.getId();
        } else {
            grojarascioId = 99999;
        }
    }

    @When("Vartotojas bando gauti informaciją apie grojaraštį su ID {int}")
    public void vartotojas_bando_gauti_informacija_apie_grojarasti_su_id(Integer id) throws Exception {
        int idNaudojimui;

        if (id == 1 && grojarascioId != 0) {
            idNaudojimui = grojarascioId;
        } else {
            idNaudojimui = id;
        }
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url("/playlists/" + idNaudojimui)))
                .GET()
                .build();
        paskutinisAtsakymas = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
    }

    @Then("Sistema grąžina statusą {int}")
    public void sistema_grazina_statusa(Integer kodas) {
        assertEquals(kodas, paskutinisAtsakymas.statusCode());
    }

    // =========================================
    // 6.7. Klaidingo Spotify ID importavimas
    // =========================================

    @When("Vartotojas bando importuoti grojaraštį su neteisingu ID {string}")
    public void vartotojas_bando_importuoti_grojarasti_su_neteisingu_id(String blogasId) throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url("/playlists/import/" + blogasId)))
                .POST(HttpRequest.BodyPublishers.noBody())
                .build();
        paskutinisAtsakymas = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
    }

    @Then("Sistema grąžina klaidos kodą {int}")
    public void sistema_grazina_klaidos_koda(Integer kodas) {
        assertEquals(kodas, paskutinisAtsakymas.statusCode());
    }

    @And("Sistema neprideda jokio naujo grojaraščio į duomenų bazę")
    public void sistema_neprideda_jokio_naujo_grojarascio_i_duomenu_baze() {
        long count = playlistRepository.count();
        assertEquals(0, count);
    }
}
