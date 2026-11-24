package lt.viko.eif.fkabasinskas.dto;

import com.fasterxml.jackson.databind.ObjectMapper;
import lt.viko.eif.fkabasinskas.support.SpotifyFixtures;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * UNIT testai Spotify JSON -> DTO konvertavimui.
 * Rizika: išorinio API formato pasikeitimas. Šie testai užfiksuoja, kokius laukus programa tikisi gauti.
 */
@Tag("unit")
class SpotifyDtoMappingTest {

    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    @DisplayName("Tikras /playlist atsakymas: pavadinimas, aprašymas, virselis, dainos(10)")
    void mapsRealPlaylistResponse() {
        SpotifyPlaylistResponse response = SpotifyFixtures.playlistFromJson();

        assertEquals("10 Songs", response.getName());
        assertEquals("10 New Songs Every Friday", response.getDescription());
        assertEquals("https://image-cdn-ak.spotifycdn.com/image/ab67706c0000da843e40a92e38ce71d27a08968d",
                response.getImages().get(0).getUrl());
        assertNotNull(response.getTracks());
        assertEquals(10, response.getTracks().getItems().size());
        assertEquals("Je Ne Sais Pas", response.getTracks().getItems().get(0).getTrack().getName());
    }

    @Test
    @DisplayName("Tikras /playlist_tracks atsakymas (10 dainų) konvertuojamas be klaidų")
    void mapsRealTracksResponse() {
        SpotifyTracks tracks = SpotifyFixtures.realTracksFromJson();

        assertEquals(10, tracks.getItems().size());
        SpotifyTrack first = tracks.getItems().get(0).getTrack();
        assertEquals("Je Ne Sais Pas", first.getName());
        assertEquals("Frog", first.getArtists().get(0).getName());
        assertEquals(196416L, first.getDurationMs());
        assertEquals("https://i.scdn.co/image/ab67616d0000b273f3c33fed0a21d3c24b5abeaa",
                first.getAlbum().getImages().get(0).getUrl());

        SpotifyTrack duet = tracks.getItems().get(3).getTrack();
        assertEquals("Olivia Rodrigo", duet.getArtists().get(0).getName());
        assertEquals("Robert Smith", duet.getArtists().get(1).getName());
    }

    @Test
    @DisplayName("Snake case teisingai priskiriamas laukams")
    void mapsSnakeCaseDuration() {
        SpotifyTrack track = SpotifyFixtures.tracksFromJson().getItems().get(0).getTrack();

        assertEquals("track-1", track.getId());
        assertEquals(201000L, track.getDurationMs());
        assertEquals(2, track.getArtists().size());
        assertEquals("Artist B", track.getArtists().get(1).getName());
        assertEquals("https://i.scdn.co/image/album.jpg", track.getAlbum().getImages().get(0).getUrl());
    }

    @Test
    @DisplayName("\"track\": null įrašas nekelia klaidos (grojaraščiuose būna ištrintų dainų)")
    void handlesNullTrackItem() {
        PlaylistItem item = SpotifyFixtures.tracksFromJson().getItems().get(2);
        assertNull(item.getTrack());
    }

    @Test
    @DisplayName("Nežinomi laukai ignoruojami (@JsonIgnoreProperties) – API papildymai nesugriauna programos")
    void ignoresUnknownFields() throws Exception {
        String json = "{\"name\":\"X\",\"kokiaPieva\":{\"a\":1},\"tracks\":{\"items\":[],\"next\":null}}";

        SpotifyPlaylistResponse response = mapper.readValue(json, SpotifyPlaylistResponse.class);
        assertEquals("X", response.getName());
        assertTrue(response.getTracks().getItems().isEmpty());
    }

    @Test
    @DisplayName("Tuščias JSON objektas - visi laukai null (pvz. API error)")
    void emptyObjectGivesNullFields() throws Exception {
        SpotifyPlaylistResponse response = mapper.readValue("{}", SpotifyPlaylistResponse.class);
        assertNull(response.getName());
        assertNull(response.getImages());
        assertNull(response.getTracks());
    }

    @Test
    @DisplayName("HATEOAS Link saugo rel, href ir HTTP būdą")
    void linkStoresAllFields() {
        Link link = new Link("self", "/api/playlists/1", "GET");
        assertEquals("self", link.rel);
        assertEquals("/api/playlists/1", link.href);
        assertEquals("GET", link.method);
    }
}






