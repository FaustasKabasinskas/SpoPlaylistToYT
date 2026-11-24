package lt.viko.eif.fkabasinskas.resource;

import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.Response;
import lt.viko.eif.fkabasinskas.dto.Link;
import lt.viko.eif.fkabasinskas.dto.SpotifyPlaylistResponse;
import lt.viko.eif.fkabasinskas.dto.SpotifyTracks;
import lt.viko.eif.fkabasinskas.model.Playlist;
import lt.viko.eif.fkabasinskas.model.TrackItem;
import lt.viko.eif.fkabasinskas.repository.PlaylistRepository;
import lt.viko.eif.fkabasinskas.repository.TrackItemRepository;
import lt.viko.eif.fkabasinskas.service.SpotifyApiService;
import lt.viko.eif.fkabasinskas.service.YoutubeApiPipeline;
import lt.viko.eif.fkabasinskas.support.SpotifyFixtures;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.junit.jupiter.api.*;

import java.util.*;
import java.util.concurrent.atomic.AtomicReference;

import static lt.viko.eif.fkabasinskas.support.SpotifyFixtures.VALID_SPOTIFY_ID;
import static lt.viko.eif.fkabasinskas.support.SpotifyFixtures.playlist;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * UNIT testai PlaylistResource verslo logikai (17 metodų).
 * Viskas (Spotify ir YouTube servisai) pakeistos Mockito mockais,
 * testai veikia izoliuotai: be Spring, be duomenų bazės ir interneto.
 */
@Tag("unit")
@ExtendWith(MockitoExtension.class)
class PlaylistResourceTest {

    private static final String YT_LINK = "https://www.youtube.com/watch?v=abc123";

    @Mock
    private PlaylistRepository playlistRepository;
    @Mock
    private TrackItemRepository trackItemRepository;
    @Mock
    private SpotifyApiService spotifyApiService;
    @Mock
    private YoutubeApiPipeline youtubeApiPipeline;

    @InjectMocks
    private PlaylistResource resource;

    /**  Išsaugotas grojaraštis (fake DB). */
    private final AtomicReference<Playlist> savedPlaylist = new AtomicReference<>();

    @BeforeEach
    void resetSaved() {
        savedPlaylist.set(null);
    }


    private static Playlist playlistEntity(int id, String name) {
        Playlist p = new Playlist();
        p.setId(id);
        p.setName(name);
        return p;
    }

    private static TrackItem trackIn(Playlist playlist, int id, String title) {
        TrackItem t = new TrackItem();
        t.setId(id);
        t.setSongTitle(title);
        t.setPlaylist(playlist);
        if (playlist != null) {
            playlist.getTracks().add(t);
        }
        return t;
    }

    private static void assertHttpError(int expectedStatus, Executable call) {
        WebApplicationException ex = assertThrows(WebApplicationException.class, call);
        assertEquals(expectedStatus, ex.getResponse().getStatus());
    }

    private static Link link(List<Link> links, String rel) {
        return links.stream().filter(l -> rel.equals(l.rel)).findFirst()
                .orElseThrow(() -> new AssertionError("Nerasta nuoroda rel=" + rel));
    }

    /** Daroma save()+findById(): išsaugotam grojaraščiui suteikia 42 id. */
    private void stubSaveAndReload() {
        when(playlistRepository.save(any(Playlist.class))).thenAnswer(inv -> {
            Playlist p = inv.getArgument(0);
            p.setId(42);
            savedPlaylist.set(p);
            return p;
        });
        when(playlistRepository.findById(42)).thenAnswer(inv -> Optional.ofNullable(savedPlaylist.get()));
    }

    // =====================================================================
    // GET /api/playlists
    @Test
    @DisplayName("GET playlists: kiekvienam grojaraščiui pridedamos HATEOAS nuorodos")
    void shouldReturnHATEOASWhenReturiningAllPlaylists() {
        when(playlistRepository.findAll()).thenReturn(List.of(playlistEntity(1, "A"), playlistEntity(2, "B")));

        List<Playlist> result = resource.getAllPlaylists();

        assertEquals(2, result.size());
        for (Playlist p : result) {
            assertEquals(3, p.getLinks().size());
            assertEquals("/api/playlists/" + p.getId(), link(p.getLinks(), "self").href);
            assertEquals("GET", link(p.getLinks(), "self").method);
            assertEquals("DELETE", link(p.getLinks(), "delete").method);
            assertEquals("/api/playlists/" + p.getId() + "/rate", link(p.getLinks(), "rate").href);
            assertEquals("PATCH", link(p.getLinks(), "rate").method);
        }
    }

    // =====================================================================
    // GET /api/playlists/{id}
    @Test
    @DisplayName("GET by ID: egzistuojantis grojaraštis grąžinamas su nuorodomis")
    void shouldReturnPlaylistWithLinks() {
        Playlist p = playlistEntity(5, "Music");
        when(playlistRepository.findById(5)).thenReturn(Optional.of(p));

        Playlist result = resource.getPlaylistById(5);

        assertSame(p, result);
        assertEquals(3, result.getLinks().size());
        assertEquals("/api/playlists/5", link(result.getLinks(), "self").href);
    }

    @Test
    @DisplayName("GET pagal ID: neegzistuojantis -> 404")
    void shouldThrow404WhenPlaylistDoesNotExist() {
        when(playlistRepository.findById(99)).thenReturn(Optional.empty());

        assertHttpError(404, () -> resource.getPlaylistById(99));
    }

    // =====================================================================
    // DELETE /api/playlists/{id}
    @Test
    @DisplayName("DELETE playlist - sėkmingai ištrinama")
    void shouldDeletePlaylistAndReturn404() {
        when(playlistRepository.existsById(3)).thenReturn(true);

        Response response = resource.deletePlaylist(3);

        assertEquals(204, response.getStatus());
        verify(playlistRepository).deleteById(3);
    }

    @Test
    @DisplayName("DELETE playlist: neegzistuojantis -> 404")
    void shouldNotDeleteAnythingWhenGives404() {
        when(playlistRepository.existsById(99)).thenReturn(false);

        assertHttpError(404, () -> resource.deletePlaylist(99));
        verify(playlistRepository, never()).deleteById(any());
    }

    // =====================================================================
    // DELETE /api/tracks/{id}
    @Test
    @DisplayName("DELETE track - jei neegzistuoja = 404, no action")
    void shouldNotDeleteAnythingAndThrow404WhenDeletingNonExistantTrack() {
        when(trackItemRepository.findById(99)).thenReturn(Optional.empty());

        assertHttpError(404, () -> resource.deleteTrack(99));
        verify(playlistRepository, never()).save(any());
        verify(trackItemRepository, never()).delete(any());
    }

    @Test
    @DisplayName("DELETE track: daina pašalinama iš grojaraščio")
    void shouldDeleteTrackFromPlaylist() {
        Playlist p = playlistEntity(1, "P");
        TrackItem keep = trackIn(p, 10, "Lieka");
        TrackItem remove = trackIn(p, 11, "Trinama");
        when(trackItemRepository.findById(11)).thenReturn(Optional.of(remove));

        Response response = resource.deleteTrack(11);

        assertEquals(204, response.getStatus());
        assertEquals(List.of(keep), p.getTracks());
        verify(playlistRepository).save(p);
        verify(trackItemRepository, never()).delete(any());
    }

    // =====================================================================
    // PATCH /api/playlists/{id}/rate
    @Test
    @DisplayName("PATCH grojaraščio įvertinimas teisingai išsaugomas ir grąžinamas su nuorodomis")
    void shouldReturnCorrectRatingsAndItsLinks() {
        Playlist p = playlistEntity(1, "P");
        when(playlistRepository.findById(1)).thenReturn(Optional.of(p));

        Playlist result = resource.ratePlaylist(1, Map.of("rating", 4));

        assertEquals(4, result.getRating());
        assertEquals(3, result.getLinks().size());
        verify(playlistRepository).save(p);
    }

    @ParameterizedTest(name = "neleistinas įvertinimas {0} -> 400")
    @ValueSource(ints = {-1, 6, 100})
    @DisplayName("PATCH grojaraščio įvertinimas: už ribų [0;5] -> 400 ir neišsaugoma")
    void shouldThrow400WhenRatingIsInvalid(int rating) {
        when(playlistRepository.findById(1)).thenReturn(Optional.of(playlistEntity(1, "P")));

        assertHttpError(400, () -> resource.ratePlaylist(1, Map.of("rating", rating)));
        verify(playlistRepository, never()).save(any());
    }

    // =====================================================================
    // PATCH /api/tracks/{id}/rate
    @Test
    @DisplayName("PATCH dainos įvertinimas: rating=null -> 400, ne 500")
    void shouldThrow400AndNot500WhenIsNull() {
        when(trackItemRepository.findById(7)).thenReturn(Optional.of(trackIn(null, 7, "Daina")));

        assertHttpError(400, () -> resource.rateTrack(7, Collections.singletonMap("rating", null)));
        verify(trackItemRepository, never()).save(any());
    }

    // =====================================================================
    // POST /api/playlists/import/{spotifyId}
    @Test
    @DisplayName("Importas: When Spotify negrąžino duomenų -> 400")
    void shouldThrow400WhenNoDataFromAPI() {
        when(spotifyApiService.fetchPlaylistData("blogas")).thenReturn(null);

        assertHttpError(400, () -> resource.importPlaylist("blogas"));
        verify(playlistRepository, never()).save(any());
        verifyNoInteractions(youtubeApiPipeline);
    }

    @Test
    @DisplayName("Spotify81 /playlist atsakymas (10 dainų) -> 201, visi laukai perkelti")
    void shouldImportPlaylistProperly() {
        when(spotifyApiService.fetchPlaylistData(VALID_SPOTIFY_ID)).thenReturn(SpotifyFixtures.playlistFromJson());
        when(youtubeApiPipeline.getYoutubeLinkForTrack(anyString())).thenReturn(YT_LINK);
        stubSaveAndReload();

        Response response = resource.importPlaylist(VALID_SPOTIFY_ID);

        assertEquals(201, response.getStatus());
        Playlist result = (Playlist) response.getEntity();
        assertEquals("10 Songs(ID: " + VALID_SPOTIFY_ID + ")", result.getName());
        assertEquals("10 New Songs Every Friday", result.getDescription());
        assertEquals("https://image-cdn-ak.spotifycdn.com/image/ab67706c0000da843e40a92e38ce71d27a08968d",
                result.getImageUrl());
        assertEquals(10, result.getTracks().size());

        TrackItem first = result.getTracks().get(0);
        assertEquals("5iiXCD866dD7JrdReizZRH", first.getSpotifyId());
        assertEquals("Je Ne Sais Pas", first.getSongTitle());
        assertEquals("Frog", first.getSongArtist());
        assertEquals(196416L, first.getDurationMs());
        assertEquals("https://i.scdn.co/image/ab67616d0000b273f3c33fed0a21d3c24b5abeaa", first.getImageUrl());

        assertEquals("Olivia Rodrigo, Robert Smith", result.getTracks().get(3).getSongArtist());
        assertEquals(List.of(1, 2, 3, 4, 5, 6, 7, 8, 9, 10),
                result.getTracks().stream().map(TrackItem::getTrackOrder).toList());

        verify(spotifyApiService, never()).fetchPlaylistTracks(anyString());
    }

    @Test
    @DisplayName("Importuojami kraštutiniai atvejai (null daina, be atlikėjų) -> 3 dainos")
    void shouldHandleNegativeAndOrBoundryData() {
        // Tikras viršus (pavadinimas, viršelis) + dirbtinės dainos su kraštutiniais atvejais
        when(spotifyApiService.fetchPlaylistData(VALID_SPOTIFY_ID)).thenReturn(SpotifyFixtures.playlistWithEdgeCaseTracks());
        when(youtubeApiPipeline.getYoutubeLinkForTrack(anyString())).thenReturn(YT_LINK);
        stubSaveAndReload();

        Response response = resource.importPlaylist(VALID_SPOTIFY_ID);

        assertEquals(201, response.getStatus());
        Playlist result = (Playlist) response.getEntity();
        assertEquals(0, result.getRating());
        assertEquals(3, result.getLinks().size());

        List<TrackItem> saved = result.getTracks();
        assertEquals(3, saved.size());

        TrackItem first = saved.get(0);
        assertEquals("track-1", first.getSpotifyId());
        assertEquals("First Song", first.getSongTitle());
        assertEquals("Artist A, Artist B", first.getSongArtist());
        assertEquals(201000L, first.getDurationMs());
        assertEquals("https://i.scdn.co/image/album.jpg", first.getImageUrl());
        assertEquals(YT_LINK, first.getYoutubeUrl());
        assertEquals(0, first.getPersonalRating());
        assertSame(result, first.getPlaylist());
        assertEquals(List.of(1, 2, 3), saved.stream().map(TrackItem::getTrackOrder).toList());
    }

    @Test
    @DisplayName("Importuojant track be nuotraukų ir dainą be atlikėjų naudojama klaidų prevencija")
    void shouldPreventFailuresOfMissingTrackImagesOrAuthors() {
        when(spotifyApiService.fetchPlaylistData(VALID_SPOTIFY_ID)).thenReturn(SpotifyFixtures.playlistWithEdgeCaseTracks());
        when(youtubeApiPipeline.getYoutubeLinkForTrack(anyString())).thenReturn(YT_LINK);
        stubSaveAndReload();

        Playlist result = (Playlist) resource.importPlaylist(VALID_SPOTIFY_ID).getEntity();

        assertEquals("Nuotrauka nerasta", result.getTracks().get(1).getImageUrl());
        assertEquals("Nežinomas atlikėjas", result.getTracks().get(2).getSongArtist()); // artists = []
    }

    @Test
    @DisplayName("Kai spotify api /playlist be dainų, dainos parsisiunčiamos per /playlist_tracks")
    void shouldUseAlternativeWayForFindingTracksInPlaylist() {
        when(spotifyApiService.fetchPlaylistData("x")).thenReturn(playlist("P", "https://img/p.jpg", new SpotifyTracks()));
        when(spotifyApiService.fetchPlaylistTracks("x")).thenReturn(SpotifyFixtures.realTracksFromJson());
        when(youtubeApiPipeline.getYoutubeLinkForTrack(anyString())).thenReturn(YT_LINK);
        stubSaveAndReload();

        Response response = resource.importPlaylist("x");

        assertEquals(201, response.getStatus());
        assertEquals(10, ((Playlist) response.getEntity()).getTracks().size());
        verify(spotifyApiService).fetchPlaylistTracks("x");
    }

    // Netuščias grojaraštis visada turi viršelį ar bent turėtų, bet tuščias jo neturi jei neįkelta pati nuotrauka nes nėra iš ko padaryti image
    // (trumpai pasakius iš testavimo ir praktikos dirbant su darbu: nuotraukos padaromos iš tracks nuotraukų pvz yra ė tracks ir tie tracks yra atvaizduojami playlist image)
    @Test
    @DisplayName("Importas: tuščias grojaraštis be viršelio (items: [], images: []) -> 201")
    void shouldHandleEmptyplaylistsAndOrPlaylistsWithoutImages() {
        SpotifyTracks noItems = new SpotifyTracks();
        noItems.setItems(new ArrayList<>());
        SpotifyPlaylistResponse data = playlist("Naujas tuščias", null, noItems);
        data.setImages(new ArrayList<>());
        when(spotifyApiService.fetchPlaylistData("empty")).thenReturn(data);
        stubSaveAndReload();

        Response response = resource.importPlaylist("empty");

        assertEquals(201, response.getStatus());
        Playlist result = (Playlist) response.getEntity();
        assertNull(result.getImageUrl());
        assertTrue(result.getTracks().isEmpty());
        verifyNoInteractions(youtubeApiPipeline);
    }

    @Test
    @DisplayName("Importas: atsarginis /playlist_tracks grąžino 0 dainų -> 400, niekas neišsaugoma")
    void shouldHandleSecondaryAPIMissingTracks() {
        when(spotifyApiService.fetchPlaylistData("x")).thenReturn(playlist("P", null, new SpotifyTracks()));
        SpotifyTracks none = new SpotifyTracks();
        none.setItems(new ArrayList<>());
        when(spotifyApiService.fetchPlaylistTracks("x")).thenReturn(none);

        assertHttpError(400, () -> resource.importPlaylist("x"));
        verify(playlistRepository, never()).save(any());
        verifyNoInteractions(youtubeApiPipeline);
    }
}