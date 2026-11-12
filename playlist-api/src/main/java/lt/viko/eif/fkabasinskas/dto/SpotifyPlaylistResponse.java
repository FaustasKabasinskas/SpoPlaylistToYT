package lt.viko.eif.fkabasinskas.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;

/**
 * DTO objektas nuo kurio pradedamas konvertavimas is gauto JSON failo is RAPIDAPI endpointo
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class SpotifyPlaylistResponse {

    private String name;
    private String description;
    private List<PlaylistImages> images;

    private SpotifyTracks tracks;

    public SpotifyPlaylistResponse() {
    }

    public SpotifyTracks getTracks() {
        return tracks;
    }

    public void setTracks(SpotifyTracks tracks) {
        this.tracks = tracks;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public List<PlaylistImages> getImages() {
        return images;
    }

    public void setImages(List<PlaylistImages> images) {
        this.images = images;
    }

    public void setDescription(String description) {
        this.description = description;
    }
}