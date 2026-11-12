package lt.viko.eif.fkabasinskas.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

/**
 * Laiko dainu elementus
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class SpotifyTracks {
    private List<PlaylistItem> items;

    public SpotifyTracks() {}

    public List<PlaylistItem> getItems() {
        return items;
    }

    public void setItems(List<PlaylistItem> items) {
        this.items = items;
    }
}
