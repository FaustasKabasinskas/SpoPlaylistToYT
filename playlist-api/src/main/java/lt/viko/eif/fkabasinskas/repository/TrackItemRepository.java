package lt.viko.eif.fkabasinskas.repository;

import lt.viko.eif.fkabasinskas.model.TrackItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface TrackItemRepository extends JpaRepository<TrackItem, Integer> {
}
