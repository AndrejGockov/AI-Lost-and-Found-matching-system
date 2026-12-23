package mk.finki.ukim.lost_and_found.repository;

import mk.finki.ukim.lost_and_found.model.domain.LostItemImage;
import mk.finki.ukim.lost_and_found.model.enums.ItemStatus;
import mk.finki.ukim.lost_and_found.repository.specifications.JpaSpecificationRepository;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface LostItemImageRepository extends JpaSpecificationRepository<LostItemImage, String> {

    @Query("SELECT img FROM LostItemImage img WHERE img.item.status = :status AND img.embedding IS NULL")
    List<LostItemImage> findAllUnresolvedWithoutEmbedding(@Param("status") ItemStatus status);

    @Modifying
    @Query("UPDATE LostItemImage img SET img.embedding = :embedding WHERE img.id = :id")
    void updateEmbedding(@Param("id") String id, @Param("embedding") double[] embedding);
}