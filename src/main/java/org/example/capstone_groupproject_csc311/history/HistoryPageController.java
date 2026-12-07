package org.example.capstone_groupproject_csc311.history;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;

import java.security.Principal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/** The /history web page: the logged-in user's saved descriptions. */
@Controller
public class HistoryPageController {

    private final DescriptionHistoryService history;

    public HistoryPageController(DescriptionHistoryService history) {
        this.history = history;
    }

    @GetMapping("/history")
    public String historyPage(Principal user, Model model) {
        model.addAttribute("username", user.getName());
        model.addAttribute("descriptions", history.listFor(user.getName()));
        return "history";
    }

    /** A printable report of the signed-in user's saved descriptions. */
    @GetMapping("/history/report")
    public String report(Principal user, Model model) {
        List<DescriptionView> descriptions = history.listFor(user.getName());
        model.addAttribute("username", user.getName());
        model.addAttribute("descriptions", descriptions);
        model.addAttribute("total", descriptions.size());
        model.addAttribute("withText", descriptions.stream()
                .filter(item -> item.description().contains("contains the text")).count());
        model.addAttribute("generated", DateTimeFormatter.ofPattern("MMMM d, yyyy 'at' h:mm a")
                .format(LocalDateTime.now()));
        return "report";
    }

    @PostMapping("/history/{id}/delete")
    public String delete(@PathVariable("id") Long id, Principal user) {
        history.delete(user.getName(), id);
        return "redirect:/history";
    }
}
