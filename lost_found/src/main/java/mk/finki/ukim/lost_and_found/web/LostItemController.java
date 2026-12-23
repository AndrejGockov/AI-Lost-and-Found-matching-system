package mk.finki.ukim.lost_and_found.web;

import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import mk.finki.ukim.lost_and_found.model.domain.User;
import mk.finki.ukim.lost_and_found.model.dto.CreateOrUpdateLostItemRequestDto;
import mk.finki.ukim.lost_and_found.model.dto.DisplayLostItemResponseDto;
import mk.finki.ukim.lost_and_found.model.enums.ItemStatus;
import mk.finki.ukim.lost_and_found.model.exceptions.CanOnlyModifyUnresolvedItemsException;
import mk.finki.ukim.lost_and_found.model.exceptions.LostItemNotFoundException;
import mk.finki.ukim.lost_and_found.service.application.LostItemApplicationService;
import mk.finki.ukim.lost_and_found.service.domain.UserService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import mk.finki.ukim.lost_and_found.service.application.ItemMatchApplicationService;
import mk.finki.ukim.lost_and_found.service.application.ItemMatchApplicationService;


@RequestMapping({"/lost-items"})
@Controller
@AllArgsConstructor
public class LostItemController {
    private static final int MATCH_LIMIT = 5;

    private final LostItemApplicationService lostItemApplicationService;
    private final ItemMatchApplicationService itemMatchApplicationService;
    private final UserService userService;



    @GetMapping
    public String getLostItemsPage(@RequestParam(required = false) String title,
                                   @RequestParam(required = false) String posterName,
                                   @RequestParam(required = false) ItemStatus status,
                                   @RequestParam(defaultValue = "1") int pageNum,
                                   @RequestParam(name = "results", defaultValue = "9") int pageSize,
                                   Principal principal,
                                   Model model){
        User user = userService.findByUsername(principal.getName());

        model.addAttribute("items", lostItemApplicationService.findPage(title, posterName, status, user, pageNum - 1, pageSize));
        model.addAttribute("user", user);
        model.addAttribute("isStudent", userService.isStudent(user));
        model.addAttribute("itemStatus", ItemStatus.values());

        return "lostItems/lostItems";
    }

    @GetMapping("/{id}")
    public String findById(@PathVariable String id,
                           Principal principal,
                           Model model){
        User user = userService.findByUsername(principal.getName());
        boolean isStudent = userService.isStudent(user);

        DisplayLostItemResponseDto item = lostItemApplicationService.findById(id)
                .orElseThrow(() -> new LostItemNotFoundException(id));

        // Matches only for the poster or staff, and only while the item is still open
        boolean canSeeMatches = item.posterId().equals(user.getId()) || !isStudent;
        if (canSeeMatches && item.status() == ItemStatus.UNRESOLVED) {
            model.addAttribute("matches",
                    itemMatchApplicationService.findFoundMatchesForLostItem(id, user, MATCH_LIMIT));
        }

        model.addAttribute("item", item);
        model.addAttribute("user", user);
        model.addAttribute("isStudent", isStudent);
        model.addAttribute("itemStatus", ItemStatus.values());
        return "lostItems/lostItemDetails";
    }
    @GetMapping("/add")
    public String addLostItem(){
        return "lostItems/lostItemForm";
    }

    @PostMapping
    public String create(@Valid @ModelAttribute CreateOrUpdateLostItemRequestDto createOrUpdateLostItemRequestDto,
                         BindingResult bindingResult,
                         Principal principal,
                         RedirectAttributes redirectAttributes){
        User user = userService.findByUsername(principal.getName());
        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("error", bindingResult.getAllErrors().get(0).getDefaultMessage());
            return "redirect:/lost-items/add";
        }

        try {
            DisplayLostItemResponseDto item = lostItemApplicationService.create(createOrUpdateLostItemRequestDto, user);
            return "redirect:/lost-items/" + item.id();
        } catch (RuntimeException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
            return "redirect:/lost-items/add";
        }
    }

    @GetMapping("/edit/{id}")
    public String editLostItem(@PathVariable String id,
                               Model model,
                               RedirectAttributes redirectAttributes){
        DisplayLostItemResponseDto itemDto = lostItemApplicationService.findById(id)
                .orElseThrow(() -> new LostItemNotFoundException(id));

        // Only unresolved items can be edited
        if (!itemDto.status().equals(ItemStatus.UNRESOLVED)) {
            throw new CanOnlyModifyUnresolvedItemsException();
        }

        model.addAttribute("item", itemDto);

        if (itemDto.dateLost() != null) {
            String formattedDate = LocalDateTime.ofInstant(itemDto.dateLost(), ZoneId.systemDefault())
                    .format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
            model.addAttribute("dateLostValue", formattedDate);
        }

        return "lostItems/lostItemForm";
    }

    @PostMapping("/{id}")
    public String edit(@PathVariable String id,
                       @Valid @ModelAttribute CreateOrUpdateLostItemRequestDto updateLostItemRequestDto,
                       BindingResult bindingResult,
                       Principal principal,
                       RedirectAttributes redirectAttributes){
        User user = userService.findByUsername(principal.getName());
        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("error", bindingResult.getAllErrors().get(0).getDefaultMessage());
            return "redirect:/lost-items/edit/" + id;
        }

        try {
            lostItemApplicationService.update(id, updateLostItemRequestDto, user);
        } catch (RuntimeException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
            return "redirect:/lost-items/edit/" + id;
        }
        return "redirect:/lost-items/{id}";
    }

    @PostMapping("/update-status/{id}")
    public String updateStatus(@PathVariable String id,
                               @RequestParam ItemStatus itemStatus,
                               Principal principal,
                               RedirectAttributes redirectAttributes){
        User user = userService.findByUsername(principal.getName());
        try {
            lostItemApplicationService.updateStatus(id, itemStatus, user);
        } catch (RuntimeException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/lost-items/{id}";
    }

    @PostMapping("/delete/{id}")
    public String delete(@PathVariable String id,
                         Principal principal,
                         RedirectAttributes redirectAttributes){
        User user = userService.findByUsername(principal.getName());
        try {
            lostItemApplicationService.deleteById(id, user);
        } catch (RuntimeException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
            return "redirect:/lost-items/{id}";
        }
        return "redirect:/my-reports";
    }
}