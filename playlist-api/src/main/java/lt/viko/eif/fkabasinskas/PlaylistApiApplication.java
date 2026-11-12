package lt.viko.eif.fkabasinskas;

import jakarta.ws.rs.ApplicationPath;
import lt.viko.eif.fkabasinskas.filters.CORSFilter;
import lt.viko.eif.fkabasinskas.resource.PlaylistResource;
import org.glassfish.jersey.server.ResourceConfig;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Pagrindine Spring boot klase, konfiguruojanti backendo resursus
 */
@SpringBootApplication
@ApplicationPath("/")
public class PlaylistApiApplication extends ResourceConfig {


    /**
     * Registruoja API resursus ir CORS filtrus.
     */
    public PlaylistApiApplication() {
        register(PlaylistResource.class);

        register(new CORSFilter());

        property("jersey.config.servlet.filter.forwardOn404", "true");
    }

    public static void main(String[] args) {
        SpringApplication.run(PlaylistApiApplication.class, args);
    }
}