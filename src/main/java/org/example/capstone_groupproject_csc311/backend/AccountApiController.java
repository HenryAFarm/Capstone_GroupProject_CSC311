package org.example.capstone_groupproject_csc311.backend;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;

@RestController
public class AccountApiController {

    public record CurrentAccount(String username) {
    }

    @GetMapping("/api/account/me")
    public CurrentAccount currentAccount(Principal user) {
        return new CurrentAccount(user.getName());
    }
}
