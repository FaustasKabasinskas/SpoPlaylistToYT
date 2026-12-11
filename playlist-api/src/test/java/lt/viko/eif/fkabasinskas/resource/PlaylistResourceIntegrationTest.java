package lt.viko.eif.fkabasinskas.resource;

import jakarta.ws.rs.WebApplicationException;
import lt.viko.eif.fkabasinskas.model.Playlist;
import lt.viko.eif.fkabasinskas.model.TrackItem;
import lt.viko.eif.fkabasinskas.repository.PlaylistRepository;
import lt.viko.eif.fkabasinskas.repository.TrackItemRepository;
import lt.viko.eif.fkabasinskas.service.SpotifyApiService;
import lt.viko.eif.fkabasinskas.service.YoutubeApiPipeline;
import lt.viko.eif.fkabasinskas.support.ExternalApiMocksConfig;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;


@Tag("integration")
@SpringBootTest
@ActiveProfiles("test")
@Import(ExternalApiMocksConfig.class)
class PlaylistResourceIntegrationTest {

    @Autowired
    private PlaylistResource playlistResource;
    @Autowired
    private PlaylistRepository playlistRepository;
    @Autowired
    private TrackItemRepository trackItemRepository;
    @Autowired
    private SpotifyApiService spotifyApiService;
    @Autowired
    private YoutubeApiPipeline youtubeApiPipeline;

    @BeforeEach
    void tearDown() {
        trackItemRepository.deleteAll();
        playlistRepository.deleteAll();
        ExternalApiMocksConfig.resetToDefaults(spotifyApiService, youtubeApiPipeline);
    }

    @Test
    void shouldThrowExceptionWhenPlaylistNotFoundById(){
        WebApplicationException exception = assertThrows(WebApplicationException.class, () -> {playlistResource.getPlaylistById(99);});
        assertEquals(404, exception.getResponse().getStatus());
    }

    @Test
    void shouldThrowExceptionWhenDeletingNonExistentPlaylist() {
        WebApplicationException exception = assertThrows(WebApplicationException.class, () -> {
            playlistResource.deletePlaylist(99);
        });
        assertEquals(404, exception.getResponse().getStatus());
    }

    @Test
    void shouldThrowExceptionWhenDeletingNonExistentTrack() {
        WebApplicationException exception = assertThrows(WebApplicationException.class, () -> {
            playlistResource.deleteTrack(99);
        });
        assertEquals(404, exception.getResponse().getStatus());
    }

    @Test
    void shouldThrowExceptionWhenRatingNonExistentPlaylist() {
        WebApplicationException exception = assertThrows(WebApplicationException.class, () -> {
            playlistResource.ratePlaylist(99, Map.of("rating", 5));
        });
        assertEquals(404, exception.getResponse().getStatus());
    }

    @Test
    void shouldReturnEmptyListWhenNoPlaylistsExist() {
        List<Playlist> playlists = playlistResource.getAllPlaylists();
        assertTrue(playlists.isEmpty());
    }

    @Test
    void shouldReturnAllPlaylists() {
        Playlist playlist = new Playlist();
        playlist.setName("Test");
        playlistRepository.save(playlist);

        List<Playlist> playlists = playlistResource.getAllPlaylists();
        assertEquals(1, playlists.size());
        assertEquals("Test", playlists.get(0).getName());
    }
    @Test
    void shouldUpdatePlaylistRating() {
        Playlist playlist = new Playlist();
        playlist.setName("Test Rating");
        Playlist savedPlaylist = playlistRepository.save(playlist);

        playlistResource.ratePlaylist(savedPlaylist.getId(), Map.of("rating", 5));
        assertEquals(5, playlistRepository.findById(savedPlaylist.getId()).orElseThrow().getRating());
    }

    @Test
    void shouldUpdateTrackRating() {
        Playlist playlist = new Playlist();
        playlist.setName("Test Track Rating");
        Playlist savedPlaylist = playlistRepository.save(playlist);

        TrackItem track = new TrackItem();
        track.setSongTitle("Test Song");
        track.setPlaylist(savedPlaylist);
        TrackItem savedTrack = trackItemRepository.save(track);

        playlistResource.rateTrack(savedTrack.getId(), Map.of("rating", 4));
        assertEquals(4, trackItemRepository.findById(savedTrack.getId()).orElseThrow().getPersonalRating());
    }

    @Test
    void shouldThrowExceptionWhenRatingNonExistentTrack() {
        WebApplicationException exception = assertThrows(WebApplicationException.class, () -> {
            playlistResource.rateTrack(99, Map.of("rating", 4));
        });
        assertEquals(404, exception.getResponse().getStatus());
    }

    @Test
    void shouldThrowExceptionWhenImportingWithInvalidId() {
        WebApplicationException exception = assertThrows(WebApplicationException.class, () -> {
            playlistResource.importPlaylist("invalidId");
        });
        assertEquals(400, exception.getResponse().getStatus());
        assertEquals(0, playlistRepository.count());
        assertEquals(0, trackItemRepository.count());
    }

    @Test
    void shouldImportPlaylistSuccessfully() {
        String SpotifyId = "0iPQ4lGrvXDAoipBLBYDc5";

        jakarta.ws.rs.core.Response response = playlistResource.importPlaylist(SpotifyId);

        assertEquals(201, response.getStatus());

        Playlist savedPlaylist = (Playlist) response.getEntity();
        assertNotNull(savedPlaylist);
        assertEquals(0, savedPlaylist.getRating());

        List<TrackItem> tracks = savedPlaylist.getTracks();
        assertNotNull(tracks);
        assertTrue(tracks.size() > 0);

        TrackItem firstTrack = tracks.get(0);
        assertNotNull(firstTrack.getSongTitle());
        assertNotNull(firstTrack.getSongArtist());
        assertEquals(1, firstTrack.getTrackOrder());

        assertEquals(10, trackItemRepository.count());
        assertEquals(1, playlistRepository.count());
    }

    @Test
    void shouldDeletePlaylistTogetherWithItsTracks() {
        Playlist playlist = new Playlist();
        playlist.setName("Trinamas");
        TrackItem track = new TrackItem();
        track.setSongTitle("Daina");
        track.setPlaylist(playlist);
        playlist.getTracks().add(track);
        Playlist saved = playlistRepository.save(playlist);

        playlistResource.deletePlaylist(saved.getId());

        assertEquals(0, playlistRepository.count());
        assertEquals(0, trackItemRepository.count());
    }

    @Test
    void shouldDeleteOnlyOneTrackFromPlaylist() {
        Playlist playlist = new Playlist();
        playlist.setName("P");
        for (String title : List.of("Lieka", "Trinama")) {
            TrackItem t = new TrackItem();
            t.setSongTitle(title);
            t.setPlaylist(playlist);
            playlist.getTracks().add(t);
        }
        Playlist saved = playlistRepository.save(playlist);
        int toDelete = saved.getTracks().get(1).getId();

        playlistResource.deleteTrack(toDelete);

        assertEquals(1, trackItemRepository.count());
        assertEquals("Lieka", trackItemRepository.findAll().get(0).getSongTitle());
    }

    @Test
    void invalidRatingShouldNotChangeDb() {
        Playlist playlist = new Playlist();
        playlist.setName("Vertinamas");
        Playlist saved = playlistRepository.save(playlist);
        playlistResource.ratePlaylist(saved.getId(), Map.of("rating", 3));

        assertThrows(WebApplicationException.class,
                () -> playlistResource.ratePlaylist(saved.getId(), Map.of("rating", 9)));

        assertEquals(3, playlistRepository.findById(saved.getId()).orElseThrow().getRating());
    }
}