package lt.viko.eif.fkabasinskas.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Konteineris dainai
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class PlaylistItem {

    private SpotifyTrack track;

    public PlaylistItem() {
    }

    public SpotifyTrack getTrack() {
        return track;
    }

    public void setTrack(SpotifyTrack track) {
        this.track = track;
    }
}