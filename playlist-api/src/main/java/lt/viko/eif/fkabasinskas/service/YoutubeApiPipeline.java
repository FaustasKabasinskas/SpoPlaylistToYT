package lt.viko.eif.fkabasinskas.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;


/**
 * Servisas/ API pipeline, skirtas Youtube nuorodų paieškai per Invidious API.
 * Youtube API nenaudojamas dėl to nes oficialus google Youtube Data v3 API suteikia tik 100 paieškų į dieną limitą.
 * RAPIDAPI Youtube API nenaudojamas dėl to nes suteikia tik 100 paieškų į mėnesį limitą.
 * Naudoju Ividious (Atvirojo kodo Youtube frontend'o) API
 * Išgauti videoId yra identiški Youtube platformos videoId
 */
@Service
public class YoutubeApiPipeline {
//    @Value("${invidious.datasource.url}")
//    private String apiUrl;
//
//    private final HttpClient httpClient = HttpClient.newHttpClient();
//
//    public String getYoutubeLinkForTrack(String searchQuery) {
//        try {
//            String encodedQuery = URLEncoder.encode(searchQuery, StandardCharsets.UTF_8);
//            String urlString = apiUrl + encodedQuery;
//
//            HttpRequest request = HttpRequest.newBuilder()
//                    .uri(URI.create(urlString))
//                    .header("Content-Type", "application/json")
//                    .GET()
//                    .build();
//
//            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
//
//            if (response.statusCode() != 200) {
//                System.err.println("Klaida ieškant '" + searchQuery + "'");
//                System.err.println("HTTP status: " + response.statusCode());
//                System.err.println("API response: " + response.body());
//                return "Nuoroda nerasta";
//            }
//
//            ObjectMapper mapper = new ObjectMapper();
//            JsonNode rootNode = mapper.readTree(response.body());
//
//            if (rootNode.isArray() && !rootNode.isEmpty()) {
//                for (int i = 0; i < 3; i++) {
//                    String videoId = rootNode.get(i).path("videoId").asText();
//
//                    if (videoId != null && !videoId.isEmpty()) {
//                        return "https://www.youtube.com/watch?v=" + videoId;
//                    } else {
//                        System.err.println(i + " netinkamas dainai: " + searchQuery + ", tikrinamas sekantis");
//                    }
//                }
//            } else {
//                System.err.println("YouTube negrąžino jokių paieškos rezultatų dainai: " + searchQuery);
//                System.err.println("Visas API atsakymas: " + response.body());
//            }
//
//        } catch (Exception e) {
//            System.out.println("Failed to fetch data from YouTube!");
//            e.printStackTrace();
//        }
//
//        return "Nuoroda nerasta";
//    }
@Value("${invidious.instances}")
private String[] instances;   // keli serveriai, atskirti kableliais

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5)).build();
    private final ObjectMapper mapper = new ObjectMapper();

    public String getYoutubeLinkForTrack(String searchQuery) {
        String encoded = URLEncoder.encode(searchQuery, StandardCharsets.UTF_8);

        for (String base : instances) {
            try {
                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(base + "/api/v1/search?type=video&q=" + encoded))
                        .timeout(Duration.ofSeconds(5))
                        .GET().build();
                HttpResponse<String> response =
                        httpClient.send(request, HttpResponse.BodyHandlers.ofString());

                if (response.statusCode() != 200) continue;   // 429/5xx -> kitas serveris

                for (JsonNode item : mapper.readTree(response.body())) {
                    String videoId = item.path("videoId").asText("");
                    if (!videoId.isEmpty()) {
                        return "https://www.youtube.com/watch?v=" + videoId;
                    }
                }
                break;   // serveris atsakė, bet rezultatų nėra – kitų klausti nereikia
            } catch (Exception e) {
                // šis serveris neveikia, bandome kitą
            }
        }
        // Atsarginis variantas: YouTube paieškos nuoroda, kuri visada veikia
        return "https://www.youtube.com/results?search_query=" + encoded;
    }
}