package mk.finki.ukim.lost_and_found.repository;

import mk.finki.ukim.lost_and_found.model.domain.FoundItem;
import mk.finki.ukim.lost_and_found.model.domain.User;
import mk.finki.ukim.lost_and_found.model.enums.ItemStatus;
import mk.finki.ukim.lost_and_found.repository.specifications.JpaSpecificationRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface FoundItemRepository extends JpaSpecificationRepository<FoundItem, String> {
    @Override
    @EntityGraph(attributePaths = {"poster", "holder"})
    List<FoundItem> findAll();

    @EntityGraph(attributePaths = {"poster", "holder"})
    List<FoundItem> findAllByStatus(ItemStatus status);

    List<FoundItem> findAllByEmbeddingIsNullAndStatus(ItemStatus status);

    @EntityGraph(attributePaths = {"poster", "holder"})
    List<FoundItem> findAllByHolder(User holder);

    @Modifying
    @Query("UPDATE FoundItem fi SET fi.embedding = :embedding WHERE fi.id = :id")
    void updateEmbedding(@Param("id") String id, @Param("embedding") double[] embedding);

    List<FoundItem> findAllByStatusAndPoster_IdNotAndHolder_IdNot(ItemStatus status, String posterId, String holderId);

}
