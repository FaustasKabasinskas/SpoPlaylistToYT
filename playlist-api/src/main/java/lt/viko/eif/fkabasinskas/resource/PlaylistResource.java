package lt.viko.eif.fkabasinskas.resource;

import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import lt.viko.eif.fkabasinskas.dto.*;
import lt.viko.eif.fkabasinskas.model.Playlist;
import lt.viko.eif.fkabasinskas.model.TrackItem;
import lt.viko.eif.fkabasinskas.repository.PlaylistRepository;
import lt.viko.eif.fkabasinskas.repository.TrackItemRepository;
import lt.viko.eif.fkabasinskas.service.SpotifyApiService;
import lt.viko.eif.fkabasinskas.service.YoutubeApiPipeline;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.CrossOrigin;

import java.util.List;
import java.util.Map;

/**
 * Sakninis API resursas grojarasciu ir dainu valdymui.
 * Cachinimas vyksta tol iki kada įvykdomas koks pokytis (tada visa informacija atnaujinama).
 */
@Component
@Path("/api")
@Produces(MediaType.APPLICATION_JSON)
//@Consumes(MediaType.APPLICATION_JSON)
public class PlaylistResource {

    @Autowired
    private PlaylistRepository playlistRepository;

    @Autowired
    private TrackItemRepository trackItemRepository;

    @Autowired
    private SpotifyApiService spotifyApiService;

    @Autowired
    private YoutubeApiPipeline youtubeApiPipeline;

    /**
     * Grazina visu grojarasciu sarasa su HATEOAS nuorodomis.
     * @return grojarasciu sarasai su HATEOAS nuorodomis.
     */
    @GET
    @Path("/playlists")
    @Cacheable("playlistsCache")
    public List<Playlist> getAllPlaylists() {
        List<Playlist> playlists = playlistRepository.findAll();

        for (Playlist playlist : playlists) {
            playlist.getLinks().add(new Link("self", "/api/playlists/" + playlist.getId(), "GET"));
            playlist.getLinks().add(new Link("delete", "/api/playlists/" + playlist.getId(), "DELETE"));
            playlist.getLinks().add(new Link("rate", "/api/playlists/" + playlist.getId() + "/rate", "PATCH"));
        }
        return playlists;
    }


    /**
     * Grąžina informaciją apie norimą grojaraštį pagal grojaraščio sąrašo id.
     * @param id norimo gauti grojaraščio sąrašo id.
     * @return informacija visa apie specifinį norimą grojaraštį (pavadinimas, aprašymas, dainos, ju atlikėjai, nuotraukos).
     */
    @GET
    @Path("/playlists/{id}")
    @Cacheable(value = "singlePlaylistCache", key = "#id")
    public Playlist getPlaylistById(@PathParam("id") int id) {
        Playlist playlist = playlistRepository.findById(id).orElseThrow(() ->
                new WebApplicationException("Grojaraštis nerastas", Response.Status.NOT_FOUND));

        playlist.getLinks().add(new Link("self", "/api/playlists/" + id, "GET"));
        playlist.getLinks().add(new Link("delete", "/api/playlists/" + id, "DELETE"));
        playlist.getLinks().add(new Link("rate", "/api/playlists/" + id + "/rate", "PATCH"));

        return playlist;
    }

    /**
     * Ištrina grojaraštį pagal nurodytą grojaraščio sąrašo id.
     * @param id norimo ištrinti grojaraščio sąrašo id.
     * @return 204 atsakymas jei atvėjis sėkmingas.
     */
    @DELETE
    @Path("/playlists/{id}")
    @CacheEvict(value = {"playlistsCache", "singlePlaylistCache"}, allEntries = true)
    public Response deletePlaylist(@PathParam("id") int id) {
        if (!playlistRepository.existsById(id)) {
            throw new WebApplicationException("Grojaraštis nerastas", Response.Status.NOT_FOUND);
        }

        playlistRepository.deleteById(id);
        return Response.noContent().build();
    }

    /**
     * Ištrina dain1 pagal nurodytą dainos bendro sąrašo id.
     * @param id norimos ištrinti grojaraščio dainos sąrašo id.
     * @return 204 atsakymas jei atvėjis sėkmingas.
     */
    @DELETE
    @Path("/tracks/{id}")
    @CacheEvict(value = {"playlistsCache", "singlePlaylistCache"}, allEntries = true)
    public Response deleteTrack(@PathParam("id") int id) {
        TrackItem track = trackItemRepository.findById(id).orElse(null);

        if (track == null) {
            throw new WebApplicationException("Daina nerasta", Response.Status.NOT_FOUND);
        }

        Playlist playlist = track.getPlaylist();
        if (playlist != null) {
            playlist.getTracks().remove(track);
            playlistRepository.save(playlist);
        } else {
            trackItemRepository.delete(track);
        }

        return Response.noContent().build();
    }

    /**
     * Pakeičia grojaraščio įvertinimą.
     * @param id norimo įvertinti grojaraščio sąrašo id.
     * @param body duomenys kuriuose nurodomas reitingas ("rating": 5).
     * @return atnaujinta grojaraščio informacija.
     */
    @PATCH
    @Path("/playlists/{id}/rate")
    @CacheEvict(value = {"playlistsCache", "singlePlaylistCache"}, allEntries = true)
    public Playlist ratePlaylist(@PathParam("id") int id, Map<String, Integer> body) {
        Playlist playlist = playlistRepository.findById(id).orElse(null);

        if (playlist == null) {
            throw new WebApplicationException("Grojaraštis nerastas", Response.Status.NOT_FOUND);
        }

        int rating = extractRating(body);
        playlist.setRating(rating);
        playlistRepository.save(playlist);

        Playlist freshPlaylist = playlistRepository.findById(id).orElse(null);
        if (freshPlaylist != null) {
            freshPlaylist.getLinks().add(new Link("self", "/api/playlists/" + id, "GET"));
            freshPlaylist.getLinks().add(new Link("delete", "/api/playlists/" + id, "DELETE"));
            freshPlaylist.getLinks().add(new Link("rate", "/api/playlists/" + id + "/rate", "PATCH"));
        }

        return freshPlaylist;
    }

    /**
     * Pakeičia dainos įvertinimą.
     * @param id norimo įvertinti dainos sąrašo id.
     * @param body duomenys kuriuose nurodomas reitingas ("rating": 5).
     * @return atnaujinta dainos informacija.
     */
    @PATCH
    @Path("/tracks/{id}/rate")
    @CacheEvict(value = {"playlistsCache", "singlePlaylistCache"}, allEntries = true)
    public TrackItem rateTrack(@PathParam("id") int id, Map<String, Integer> body) {
        TrackItem track = trackItemRepository.findById(id).orElse(null);

        if (track == null) {
            throw new WebApplicationException("Daina nerasta", Response.Status.NOT_FOUND);
        }

        int rating = extractRating(body);
        track.setPersonalRating(rating);
        trackItemRepository.save(track);

        TrackItem freshTrack = trackItemRepository.findById(id).orElse(null);
        if (freshTrack != null) {
            freshTrack.getLinks().add(new Link("self", "/api/tracks/" + id, "GET"));
            freshTrack.getLinks().add(new Link("rate", "/api/tracks/" + id + "/rate", "PATCH"));
        }

        return freshTrack;    }

    /**
     * Gauna ir patikrina įvertinimą iš užklausos.
     * @param body užklausa ("rating": 5).
     * @return įvertinimas [0; 5].
     */
    static int extractRating(Map<String, Integer> body) {
        Integer rating = (body == null) ? null : body.get("rating");
        if (rating == null || rating < -1000 || rating > 1000) {
            throw new WebApplicationException(Response.status(Response.Status.BAD_REQUEST)
                    .entity(Map.of("error", "Įvertinimas turi būti sveikasis skaičius nuo 0 iki 5"))
                    .type(MediaType.APPLICATION_JSON).build());
        }
        return rating;
    }

    /**
     * Importuoja grojaraštį iš Spotify platformos naudojant Spotify id, sukuria grojaraščio kopiją duomenų bazėje, automatiškai surenka dainų informaciją, perduoda ir atgauna informaciją pipeline'ui Youtube nuorodai gauti ir papildyti.
     * @param spotifyId spotify grojaraščio nuorodos unikalus kodas (paskutinis laukas).
     * @return 201 atsakas su su sukurtu grojaraščio objektu.
     */
    @POST
    @Path("/playlists/import/{spotifyId}")
    @CacheEvict(value = {"playlistsCache", "singlePlaylistCache"}, allEntries = true)
    public Response importPlaylist(@PathParam("spotifyId") String spotifyId) {
        SpotifyPlaylistResponse spotifyData = spotifyApiService.fetchPlaylistData(spotifyId);

        if (spotifyData == null || spotifyData.getTracks() == null) {
            throw new WebApplicationException(Response.status(400)
                    .entity(Map.of("error", "Nepavyko gauti grojaraščio informacijos iš Spotify."))
                    .type(MediaType.APPLICATION_JSON).build());
        }

        if (spotifyData.getTracks().getItems() == null) {
            SpotifyTracks tracks = spotifyApiService.fetchPlaylistTracks(spotifyId);
            if (tracks == null || tracks.getItems() == null || tracks.getItems().isEmpty()) {
                throw new WebApplicationException(Response.status(400)
                        .entity(Map.of("error", "Nepavyko gauti grojaraščio dainų."))
                        .type(MediaType.APPLICATION_JSON).build());            }
            spotifyData.setTracks(tracks);
        }
        Playlist newPlaylist = new Playlist();
        newPlaylist.setName(spotifyData.getName() + "(ID: " + spotifyId + ")");
        newPlaylist.setDescription(spotifyData.getDescription());
        if (spotifyData.getImages() != null && !spotifyData.getImages().isEmpty()) {
            newPlaylist.setImageUrl(spotifyData.getImages().get(0).getUrl());
        }
        newPlaylist.setRating(0);

        int order = 1;
        for (PlaylistItem item : spotifyData.getTracks().getItems()) {
            if (item.getTrack() != null) {
                TrackItem trackEntity = new TrackItem();
                trackEntity.setSpotifyId(item.getTrack().getId());
                trackEntity.setSongTitle(item.getTrack().getName());
                trackEntity.setDurationMs(item.getTrack().getDurationMs());

                if (item.getTrack().getAlbum() != null &&
                        item.getTrack().getAlbum().getImages() != null &&
                        !item.getTrack().getAlbum().getImages().isEmpty()) {

                    String coverUrl = item.getTrack().getAlbum().getImages().get(0).getUrl();
                    trackEntity.setImageUrl(coverUrl);
                } else {
                    trackEntity.setImageUrl("Nuotrauka nerasta");
                }

                if (item.getTrack().getArtists() != null && !item.getTrack().getArtists().isEmpty()) {

                    List<String> artistNames = new java.util.ArrayList<>();

                    for (SpotifyArtist artist : item.getTrack().getArtists()) {
                        artistNames.add(artist.getName());
                    }

                    String combinedArtists = String.join(", ", artistNames);
                    trackEntity.setSongArtist(combinedArtists);

                } else {
                    trackEntity.setSongArtist("Nežinomas atlikėjas");
                }
                trackEntity.setTrackOrder(order++);
                trackEntity.setPersonalRating(0);

                String searchQuery = trackEntity.getSongArtist() + " " + trackEntity.getSongTitle();
                String ytLink = youtubeApiPipeline.getYoutubeLinkForTrack(searchQuery);
                trackEntity.setYoutubeUrl(ytLink);

                trackEntity.setPlaylist(newPlaylist);
                newPlaylist.getTracks().add(trackEntity);
            }
        }

        Playlist savedPlaylist = playlistRepository.save(newPlaylist);
        Playlist dbPlaylist = playlistRepository.findById(savedPlaylist.getId()).orElse(null);

        if (dbPlaylist != null) {
            dbPlaylist.getLinks().add(new Link("self", "/api/playlists/" + dbPlaylist.getId(), "GET"));
            dbPlaylist.getLinks().add(new Link("delete", "/api/playlists/" + dbPlaylist.getId(), "DELETE"));
            dbPlaylist.getLinks().add(new Link("rate", "/api/playlists/" + dbPlaylist.getId() + "/rate", "PATCH"));
        }

        return Response.status(Response.Status.CREATED).entity(dbPlaylist).build();
    }

}