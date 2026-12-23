package mk.finki.ukim.lost_and_found.repository;

import mk.finki.ukim.lost_and_found.model.domain.FoundItemImage;
import mk.finki.ukim.lost_and_found.model.enums.ItemStatus;
import mk.finki.ukim.lost_and_found.repository.specifications.JpaSpecificationRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface FoundItemImageRepository extends JpaSpecificationRepository<FoundItemImage, String> {

    @Query("SELECT img FROM FoundItemImage img WHERE img.item.status = :status AND img.embedding IS NULL")
    List<FoundItemImage> findAllUnresolvedWithoutEmbedding(@Param("status") ItemStatus status);

    @Modifying
    @Query("UPDATE FoundItemImage img SET img.embedding = :embedding WHERE img.id = :id")
    void updateEmbedding(@Param("id") String id, @Param("embedding") double[] embedding);
}