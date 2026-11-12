package lt.viko.eif.fkabasinskas.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Laiko atlikejo varda
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class SpotifyArtist {

    private String name;

    public SpotifyArtist() {
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }
}