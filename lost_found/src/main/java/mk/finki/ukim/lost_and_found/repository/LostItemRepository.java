package mk.finki.ukim.lost_and_found.repository;

import mk.finki.ukim.lost_and_found.model.domain.LostItem;
import mk.finki.ukim.lost_and_found.model.domain.User;
import mk.finki.ukim.lost_and_found.model.enums.ItemStatus;
import mk.finki.ukim.lost_and_found.repository.specifications.JpaSpecificationRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

@Repository
public interface LostItemRepository extends JpaSpecificationRepository<LostItem, String> {
    @Override
    @EntityGraph(attributePaths = "poster")
    List<LostItem> findAll();

    @EntityGraph(attributePaths = "poster")
    List<LostItem> findAllByStatus(ItemStatus status);

    List<LostItem> findAllByEmbeddingIsNullAndStatus(ItemStatus status);

    @EntityGraph(attributePaths = "poster")
    List<LostItem> findAllByPoster(User poster);

    @Modifying
    @Query("UPDATE LostItem li SET li.embedding = :embedding WHERE li.id = :id")
    void updateEmbedding(@Param("id") String id, @Param("embedding") double[] embedding);

    List<LostItem> findAllByStatusAndPoster_IdNot(ItemStatus status, String posterId);

    List<LostItem> findAllByStatusAndPoster_IdNotIn(ItemStatus status, Collection<String> posterIds);

}
