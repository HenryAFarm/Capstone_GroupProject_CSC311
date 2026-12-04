package org.example.capstone_groupproject_csc311.history;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;

import java.security.Principal;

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

    @PostMapping("/history/{id}/delete")
    public String delete(@PathVariable("id") Long id, Principal user) {
        history.delete(user.getName(), id);
        return "redirect:/history";
    }
}
