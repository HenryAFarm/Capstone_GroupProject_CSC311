package org.example.capstone_groupproject_csc311.UserProfile;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.security.Principal;

@Controller
public class ProfilePageController {

    @GetMapping("/profile")
    public String profilePage(Principal user, Model model) {
        model.addAttribute("username", user.getName());
        return "profile";
    }
}
