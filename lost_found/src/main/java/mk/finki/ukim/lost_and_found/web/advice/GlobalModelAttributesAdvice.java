package mk.finki.ukim.lost_and_found.web.advice;

import lombok.AllArgsConstructor;
import mk.finki.ukim.lost_and_found.model.domain.User;
import mk.finki.ukim.lost_and_found.service.domain.NotificationService;
import mk.finki.ukim.lost_and_found.service.domain.UserService;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.security.Principal;

// Shared info across multiple pages
@ControllerAdvice
@AllArgsConstructor
public class GlobalModelAttributesAdvice {

    private final UserService userService;
    private final NotificationService notificationService;

    @ModelAttribute("unreadNotificationsCount")
    public Integer unreadNotificationsCount(Principal principal) {
        if (principal == null) {
            return 0;
        }

        User user = userService.findByUsername(principal.getName());
        return notificationService.countUnread(user);
    }
}