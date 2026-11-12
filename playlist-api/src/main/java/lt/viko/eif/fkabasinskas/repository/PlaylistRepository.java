package lt.viko.eif.fkabasinskas.repository;

import lt.viko.eif.fkabasinskas.model.Playlist;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;


/**
 *
 */
@Repository
public interface PlaylistRepository extends JpaRepository<Playlist, Integer> {
}
