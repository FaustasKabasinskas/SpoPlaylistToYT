package lt.viko.eif.fkabasinskas.model;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@Tag("unit")
class TrackItemTest {

    @Test
    void ShouldCreateTrackItemAndFields() {
        TrackItem track = new TrackItem();
        track.setId(10);
        track.setSpotifyId("3n3Ppam7vgaVa1iaRUc9Lp");
        track.setSongTitle("Mr. Brightside");
        track.setSongArtist("The Killers");
        track.setTrackOrder(1);
        track.setPersonalRating(4);
        track.setUserComment("Gera daina rytiniam bėgimui");

        assertEquals(10, track.getId());
        assertEquals("3n3Ppam7vgaVa1iaRUc9Lp", track.getSpotifyId());
        assertEquals("Mr. Brightside", track.getSongTitle());
        assertEquals("The Killers", track.getSongArtist());
        assertEquals(1, track.getTrackOrder());
        assertEquals(4, track.getPersonalRating());
        assertEquals("Gera daina rytiniam bėgimui", track.getUserComment());
    }

    @Test
    void TrackItemShouldHaveDefaultValues() {
        TrackItem track = new TrackItem();

        assertEquals(0, track.getId());
        assertEquals(0, track.getTrackOrder());
        assertEquals(0, track.getPersonalRating());
        assertNull(track.getSpotifyId());
        assertNull(track.getSongTitle());
        assertNull(track.getSongArtist());
        assertNull(track.getPlaylist());
    }

    @Test
    void ShouldLinkTrackPlaylistRelationshipsCorrectly() {
        Playlist playlist = new Playlist();
        playlist.setName("Mano mėgstamiausi");

        TrackItem track = new TrackItem();
        track.setSongTitle("Smells Like Teen Spirit");
        track.setPlaylist(playlist);

        assertNotNull(track.getPlaylist());
        assertEquals("Mano mėgstamiausi", track.getPlaylist().getName());
    }

    @Test
    void shouldStoreMediaFieldsAndDuration() {
        TrackItem track = new TrackItem();
        track.setDurationMs(215000L);
        track.setYoutubeUrl("https://www.youtube.com/watch?v=abc");
        track.setImageUrl("https://i.scdn.co/image/ab67616d0000b273f3c33fed0a21d3c24b5abeaa");

        assertEquals(215000L, track.getDurationMs());
        assertEquals("https://www.youtube.com/watch?v=abc", track.getYoutubeUrl());
        assertEquals("https://i.scdn.co/image/ab67616d0000b273f3c33fed0a21d3c24b5abeaa", track.getImageUrl());
    }
}