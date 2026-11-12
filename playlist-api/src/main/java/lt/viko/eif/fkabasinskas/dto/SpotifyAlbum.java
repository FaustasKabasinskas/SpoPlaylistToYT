package lt.viko.eif.fkabasinskas.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

/**
 * Saugo nuorodu rarasa naudojama atvaizduoti dainai
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class SpotifyAlbum {
    private List<TrackImages> images;

    public SpotifyAlbum() {}

    public List<TrackImages> getImages() {
        return images;
    }


    public void setImages(List<TrackImages> images) {
        this.images = images;
    }
}
