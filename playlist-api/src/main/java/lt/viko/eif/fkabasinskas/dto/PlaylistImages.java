package lt.viko.eif.fkabasinskas.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Saugo informacija apie grojarascio nuotrauku linkus
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class PlaylistImages {
    private String url;

    public PlaylistImages() {

    }

    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
    }
}
