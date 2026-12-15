package mk.finki.ukim.lost_and_found.jobs;

import lombok.AllArgsConstructor;
import mk.finki.ukim.lost_and_found.model.domain.FoundItem;
import mk.finki.ukim.lost_and_found.model.domain.LostItem;
import mk.finki.ukim.lost_and_found.model.enums.ItemStatus;
import mk.finki.ukim.lost_and_found.service.domain.FoundItemService;
import mk.finki.ukim.lost_and_found.service.domain.GoogleTranslateService;
import mk.finki.ukim.lost_and_found.service.domain.LostItemService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@AllArgsConstructor
public class ItemSchedulerService {
    private final LostItemService lostItemService;
    private final FoundItemService foundItemService;
    private final GoogleTranslateService googleTranslateService;

//    10 seconds, uncomment for testing
    @Scheduled(cron = "*/10 * * * * *")
//    Every 10 minutes
//    @Scheduled(cron = "0 */10 * * * *")
    @Transactional
    public void ItemEmbeddingsScheduler(){
        List<LostItem>unresolvedLostItems = lostItemService.findAllWithEmptyEmbeddingsAndStatus(ItemStatus.UNRESOLVED);
        List<FoundItem>unresolvedFoundItems = foundItemService.findAllWithEmptyEmbeddingsAndStatus(ItemStatus.UNRESOLVED);

        System.out.println("Lost Items:\n");

        for(LostItem item : unresolvedLostItems){
//            System.out.println("Title: " + item.getTitle() + "\nDescription:\n" + item.getDescription() + "\nStatus: " + item.getStatus() + "\n");
            System.out.println(googleTranslateService.translateTextForEmbedding(item.getTitle()));
            System.out.println(googleTranslateService.translateTextForEmbedding(item.getDescription()));
            System.out.println(googleTranslateService.translateTextForEmbedding(item.getLocationLost()));
        }

//        System.out.println("\n------------------\n");
//        System.out.println("Found Items:\n");
//
//        for(FoundItem item : unresolvedFoundItems){
//            System.out.println("Title: " + item.getTitle() + "\nDescription:\n" + item.getDescription() + "\nStatus: " + item.getStatus() + "\n");
//        }
    }
}
