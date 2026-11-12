package lt.viko.eif.fkabasinskas.model;

import jakarta.persistence.*;
import lt.viko.eif.fkabasinskas.dto.Link;

import java.util.ArrayList;
import java.util.List;


/**
 * Pagrindinis grojarascio modelis, kuris saugomas H2 duomenu bazeje, su jau sudeliota reikalinga informacija.
 */
@Entity
public class Playlist {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;

    private String name;
    private String description;
    private String imageUrl;

    private int rating;

    @OneToMany(mappedBy = "playlist", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private List<TrackItem> tracks = new ArrayList<>();

    @Transient
    private List<Link> links = new ArrayList<>();

    public Playlist() {}

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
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

    public void setDescription(String description) {
        this.description = description;
    }

    public int getRating() {
        return rating;
    }

    public void setRating(int rating) {
        this.rating = rating;
    }

    public List<TrackItem> getTracks() {
        return tracks;
    }

    public void setTracks(List<TrackItem> tracks) {
        this.tracks = tracks;
    }

    public List<lt.viko.eif.fkabasinskas.dto.Link> getLinks() {
        return links;
    }

    public void setLinks(List<lt.viko.eif.fkabasinskas.dto.Link> links) {
        this.links = links;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }
}