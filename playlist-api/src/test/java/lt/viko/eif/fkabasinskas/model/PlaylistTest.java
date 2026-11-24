package lt.viko.eif.fkabasinskas.model;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@Tag("unit")
class PlaylistTest {

    @Test
    void ShouldCreatePlaylistAndFields() {
        Playlist playlist = new Playlist();
        playlist.setId(1);
        playlist.setName("Mano Grojaraštis");
        playlist.setDescription("Geriausios dainos");
        playlist.setRating(5);
        List<TrackItem> newTracksList = new ArrayList<>();
        TrackItem track = new TrackItem();
        track.setSongTitle("Nauja Daina");
        newTracksList.add(track);
        playlist.setTracks(newTracksList);

        assertEquals(1, playlist.getId());
        assertEquals("Mano Grojaraštis", playlist.getName());
        assertEquals("Geriausios dainos", playlist.getDescription());
        assertEquals(5, playlist.getRating());
    }

    @Test
    void shouldBeAddingTrackToPlaylist() {
        Playlist playlist = new Playlist();
        playlist.setName("Roko dainos");

        TrackItem track = new TrackItem();
        track.setSongTitle("Bohemian Rhapsody");
        track.setSongArtist("Queen");
        track.setPlaylist(playlist);

        playlist.getTracks().add(track);

        assertNotNull(playlist.getTracks());
        assertEquals(1, playlist.getTracks().size());
        assertEquals("Bohemian Rhapsody", playlist.getTracks().get(0).getSongTitle());
        assertEquals("Queen", playlist.getTracks().get(0).getSongArtist());
    }

    @Test
    void shouldBePlaylistDefaultTracksListIsEmpty() {
        Playlist playlist = new Playlist();

        assertNotNull(playlist.getTracks());
        assertTrue(playlist.getTracks().isEmpty());
    }

}