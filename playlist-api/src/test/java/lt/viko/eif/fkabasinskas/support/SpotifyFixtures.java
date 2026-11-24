package lt.viko.eif.fkabasinskas.support;

import com.fasterxml.jackson.databind.ObjectMapper;
import lt.viko.eif.fkabasinskas.dto.PlaylistImages;
import lt.viko.eif.fkabasinskas.dto.PlaylistItem;
import lt.viko.eif.fkabasinskas.dto.SpotifyAlbum;
import lt.viko.eif.fkabasinskas.dto.SpotifyArtist;
import lt.viko.eif.fkabasinskas.dto.SpotifyPlaylistResponse;
import lt.viko.eif.fkabasinskas.dto.SpotifyTrack;
import lt.viko.eif.fkabasinskas.dto.SpotifyTracks;
import lt.viko.eif.fkabasinskas.dto.TrackImages;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Pagalbinė klasė testams: paruošia Spotify DTO objektus be tikro API kvietimo.
 */
public final class SpotifyFixtures {

    /** Spotify ID, kuri testuose laikome galiojanciu. */
    public static final String VALID_SPOTIFY_ID = "0iPQ4lGrvXDAoipBLBYDc5";

    private SpotifyFixtures() {
    }

    /** Nuskaito faila iš src/test/resources kaip teksta. */
    public static String readResource(String path) {
        try (InputStream in = SpotifyFixtures.class.getClassLoader().getResourceAsStream(path)) {
            if (in == null) {
                throw new IllegalArgumentException("Nerastas testinis failas: " + path);
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static <T> T readJson(String path, Class<T> type) {
        try {
            return new ObjectMapper().readValue(readResource(path), type);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /**
     * True spotify /playlist atsakymas: pavadinimas, cover.
     */
    public static SpotifyPlaylistResponse playlistFromJson() {
        return readJson("fixtures/spotify-playlist.json", SpotifyPlaylistResponse.class);
    }

    public static SpotifyPlaylistResponse playlistWithEdgeCaseTracks() {
        SpotifyPlaylistResponse response = playlistFromJson();
        response.setTracks(tracksFromJson());
        return response;
    }

    /**
     * Dirbtinis /playlist_tracks atsakymas su negative/border cases:
     * 2 atlikėjai, albumas be nuotraukų, "track": null, daina be albumo ir be atlikėjų.
     */
    public static SpotifyTracks tracksFromJson() {
        return readJson("fixtures/spotify-playlist-tracks.json", SpotifyTracks.class);
    }

    /** Tikras /playlist_tracks atsakymas */
    public static SpotifyTracks realTracksFromJson() {
        return readJson("fixtures/spotify-playlist-tracks-real.json", SpotifyTracks.class);
    }

    public static SpotifyTrack track(String id, String name, long durationMs, String coverUrl, String... artists) {
        SpotifyTrack track = new SpotifyTrack();
        track.setId(id);
        track.setName(name);
        track.setDurationMs(durationMs);
        if (coverUrl != null) {
            TrackImages image = new TrackImages();
            image.setUrl(coverUrl);
            SpotifyAlbum album = new SpotifyAlbum();
            album.setImages(List.of(image));
            track.setAlbum(album);
        }
        List<SpotifyArtist> artistList = new ArrayList<>();
        for (String artistName : artists) {
            SpotifyArtist artist = new SpotifyArtist();
            artist.setName(artistName);
            artistList.add(artist);
        }
        track.setArtists(artistList);
        return track;
    }

    public static PlaylistItem item(SpotifyTrack track) {
        PlaylistItem item = new PlaylistItem();
        item.setTrack(track);
        return item;
    }

    public static SpotifyTracks tracks(PlaylistItem... items) {
        SpotifyTracks tracks = new SpotifyTracks();
        tracks.setItems(new ArrayList<>(List.of(items)));
        return tracks;
    }

    public static SpotifyPlaylistResponse playlist(String name, String coverUrl, SpotifyTracks tracks) {
        SpotifyPlaylistResponse response = new SpotifyPlaylistResponse();
        response.setName(name);
        response.setDescription("Aprašymas");
        if (coverUrl != null) {
            PlaylistImages image = new PlaylistImages();
            image.setUrl(coverUrl);
            response.setImages(List.of(image));
        }
        response.setTracks(tracks);
        return response;
    }
}
