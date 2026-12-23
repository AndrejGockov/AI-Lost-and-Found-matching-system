package mk.finki.ukim.lost_and_found.repository;

import mk.finki.ukim.lost_and_found.model.domain.ItemMatchNotification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ItemMatchNotificationRepository extends JpaRepository<ItemMatchNotification, String> {

    boolean existsByLostItemIdAndFoundItemId(String lostItemId, String foundItemId);
}