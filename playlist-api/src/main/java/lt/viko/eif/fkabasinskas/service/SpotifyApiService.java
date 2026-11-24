package lt.viko.eif.fkabasinskas.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import lt.viko.eif.fkabasinskas.dto.SpotifyPlaylistResponse;
import lt.viko.eif.fkabasinskas.dto.SpotifyTracks;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

/**
 * Servisas, skirtas duomenų gavimui iš išorinio RAPIDAPI Spotify81 API.
 */
@Service
public class SpotifyApiService {

    @Value("${rapidapi.spotify.url}")
    private String apiUrl;

    @Value("${rapidapi.spotify.host}")
    private String apiHost;

    @Value("${rapidapi.spotify.key}")
    private String apiKey;

    @Value("${rapidapi.spotify.tracks.url}")
    private String tracksUrl;

    public SpotifyPlaylistResponse fetchPlaylistData(String playlistId) {
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(apiUrl + "?id=" + playlistId + "&locale=en-US"))
                    .header("x-rapidapi-key", apiKey)
                    .header("x-rapidapi-host", apiHost)
                    .method("GET", HttpRequest.BodyPublishers.noBody())
                    .build();

            HttpResponse<String> response = HttpClient.newHttpClient()
                    .send(request, HttpResponse.BodyHandlers.ofString());

//            System.out.println("Playlist STATUS: " + response.statusCode());
//            System.out.println("Playlist BODY: " + response.body().substring(0, Math.min(500, response.body().length())));


            ObjectMapper mapper = new ObjectMapper();
            System.out.println(response.body());
            return mapper.readValue(response.body(), SpotifyPlaylistResponse.class);

        } catch (Exception e) {
            System.out.println("Failed to fetch data from RapidAPI Spotify!");
            e.printStackTrace();
            return null;
        }
    }

    public SpotifyTracks fetchPlaylistTracks(String playlistId) {
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(tracksUrl + "?id=" + playlistId + "&offset=0&limit=100"))
                    .header("x-rapidapi-key", apiKey)
                    .header("x-rapidapi-host", apiHost)
                    .GET()
                    .build();

            HttpResponse<String> response = HttpClient.newHttpClient()
                    .send(request, HttpResponse.BodyHandlers.ofString());
//
//            System.out.println("TRACKS STATUS: " + response.statusCode());
//            System.out.println("TRACKS BODY: " + response.body().substring(0, Math.min(500, response.body().length())));


            return new ObjectMapper().readValue(response.body(), SpotifyTracks.class);
        } catch (Exception e) {
            System.out.println("Failed to fetch playlist tracks from RapidAPI Spotify!");
            e.printStackTrace();
            return null;
        }
    }
}