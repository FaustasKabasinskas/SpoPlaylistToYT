package lt.viko.eif.fkabasinskas.dto;

/**
 * Atvaizduoja HATEOAS nuorodas
 */
public class Link {
    public String rel;
    public String href;
    public String method;

    public Link(String rel, String href, String method) {
        this.rel = rel;
        this.href = href;
        this.method = method;
    }
}
