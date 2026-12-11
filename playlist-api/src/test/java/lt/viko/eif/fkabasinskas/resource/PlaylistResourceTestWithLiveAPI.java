package lt.viko.eif.fkabasinskas.resource;

import jakarta.ws.rs.WebApplicationException;
import lt.viko.eif.fkabasinskas.model.Playlist;
import lt.viko.eif.fkabasinskas.model.TrackItem;
import lt.viko.eif.fkabasinskas.repository.PlaylistRepository;
import lt.viko.eif.fkabasinskas.repository.TrackItemRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@Tag("live")
@SpringBootTest
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:testdb1",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class PlaylistResourceTestWithLiveAPI {

    @Autowired
    private PlaylistResource playlistResource;

    @Autowired
    private PlaylistRepository playlistRepository;

    @Autowired
    private TrackItemRepository trackItemRepository;

    @AfterEach
    void tearDown() {
        trackItemRepository.deleteAll();
        playlistRepository.deleteAll();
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

        Playlist updatedPlaylist = playlistResource.ratePlaylist(savedPlaylist.getId(), Map.of("rating", 5));
        assertEquals(5, updatedPlaylist.getRating());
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

        TrackItem updatedTrack = playlistResource.rateTrack(savedTrack.getId(), Map.of("rating", 4));
        assertEquals(4, updatedTrack.getPersonalRating());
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
    }

    @Test
    void shouldImportPlaylistSuccessfully() {
        String SpotifyId = "0iPQ4lGrvXDAoipBLBYDc5";

        jakarta.ws.rs.core.Response response = playlistResource.importPlaylist(SpotifyId);

        assertEquals(201, response.getStatus());

        Playlist savedPlaylist = (Playlist) response.getEntity();
        assertNotNull(savedPlaylist);
        assertEquals(0, savedPlaylist.getRating());

        java.util.List<TrackItem> tracks = savedPlaylist.getTracks();
        assertNotNull(tracks);
        assertTrue(tracks.size() > 0);

        TrackItem firstTrack = tracks.get(0);
        assertNotNull(firstTrack.getSongTitle());
        assertNotNull(firstTrack.getSongArtist());
        assertEquals(1, firstTrack.getTrackOrder());
    }
}