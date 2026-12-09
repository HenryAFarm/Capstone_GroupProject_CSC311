package org.example.capstone_groupproject_csc311.backend;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/** Serves the React app for its own page addresses, so refreshing or bookmarking one works. */
@Controller
public class SpaController {

    // Keep in step with the routes in frontend/src/App.tsx. "/" is index.html already.
    @GetMapping({"/login", "/register", "/forgot-username", "/forgot-password", "/reset-password",
            "/profile", "/history", "/report"})
    public String reactApp() {
        return "forward:/index.html";
    }
}
