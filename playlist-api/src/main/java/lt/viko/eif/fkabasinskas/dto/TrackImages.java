package lt.viko.eif.fkabasinskas.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Saugo informacija apie dainu nuotrauku linkus
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class TrackImages {

    private String url;

    public TrackImages() {}

    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
    }
}
