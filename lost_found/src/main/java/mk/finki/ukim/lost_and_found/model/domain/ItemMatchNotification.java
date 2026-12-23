package mk.finki.ukim.lost_and_found.model.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/** Records that the users of a lost/found pair were already told about the match. */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "item_match_notification")
public class ItemMatchNotification {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(name = "lost_item_id", nullable = false)
    private String lostItemId;

    @Column(name = "found_item_id", nullable = false)
    private String foundItemId;

    @Column(name = "date_notified", nullable = false)
    private Instant dateNotified;

    @PrePersist
    void onCreate() {
        dateNotified = Instant.now();
    }
}