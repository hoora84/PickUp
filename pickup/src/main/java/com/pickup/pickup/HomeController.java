
package com.pickup.pickup;


import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import jakarta.servlet.http.HttpSession;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.List;

@Controller
public class HomeController {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public HomeController(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
}

     private static final Logger logger =
            LoggerFactory.getLogger(HomeController.class);

    @GetMapping("/")
    public String home() {

        try {
            logger.debug("Loading home page...");
            return "index";

        } catch (Exception e) {
            logger.error("Error while loading home page", e);
            throw e;
        }
    }

    @GetMapping("/signup")
    public String signup() {
        logger.info("Signup page request received");

        try {
            logger.debug("Loading signup page...");
            return "signup";

        } catch (Exception e) {
            logger.error("Error while loading signup page", e);
            throw e;
        }
    }

    @PostMapping("/signup")
    public String registerUser(@RequestParam String fullName,
                           @RequestParam String username,
                           @RequestParam String email,
                           @RequestParam String password,
                           @RequestParam(required = false) String terms,
                           Model model,
                           HttpSession session) {

    fullName = fullName.trim();
    username = username.trim();
    email = email.trim().toLowerCase();

    // keep what the user typed, so they don't have to type it again
    model.addAttribute("fullName", fullName);
    model.addAttribute("username", username);
    model.addAttribute("email", email);

    String error = null;

    if (fullName.isEmpty() || username.isEmpty() || email.isEmpty() || password.isEmpty()) {
        error = "Please fill in all fields.";
    } else if (password.length() < 6) {
        error = "Password must be at least 6 characters.";
    } else if (terms == null) {
        error = "Please agree to the Terms and Privacy to continue.";
    } else if (userRepository.existsByUsername(username)) {
        error = "This username is already taken.";
    } else if (userRepository.existsByEmail(email)) {
        error = "This email is already registered.";
    }

    if (error != null) {
        model.addAttribute("error", error);
        return "signup";
    }

    User user = new User();
    user.setFullName(fullName);
    user.setUsername(username);
    user.setEmail(email);
    user.setPassword(passwordEncoder.encode(password));
    userRepository.save(user);

    session.setAttribute("userId", user.getId());

    return "redirect:/feed";

    
}



    @GetMapping("/login")
    public String login() {
    return "login";
    }

    @PostMapping("/login")
public String loginUser(@RequestParam String username,
                        @RequestParam String password,
                        Model model,
                        HttpSession session) {

    String login = username.trim();

    User user = userRepository.findByUsername(login)
            .or(() -> userRepository.findByEmail(login.toLowerCase()))
            .orElse(null);

    if (user == null || !passwordEncoder.matches(password, user.getPassword())) {
        model.addAttribute("error", "Incorrect username/email or password.");
        model.addAttribute("username", login);
        return "login";
    }

    session.setAttribute("userId", user.getId());
    return "redirect:/feed";
}

    @GetMapping("/feed")
public String feed(HttpSession session, Model model) {
    Long userId = (Long) session.getAttribute("userId");
    if (userId == null) {
        return "redirect:/login";
    }

    User user = userRepository.findById(userId).orElse(null);
    if (user == null) {
        return "redirect:/login";
    }

    model.addAttribute("fullName", user.getFullName());
    model.addAttribute("email", user.getEmail());
    model.addAttribute("initial", user.getFullName().substring(0, 1).toUpperCase());

    model.addAttribute("picture", user.getProfilePicture());
    return "feed";
}

@GetMapping("/friends")
public String friends(HttpSession session, Model model) {
    Long userId = (Long) session.getAttribute("userId");
    if (userId == null) {
        return "redirect:/login";
    }

    List<User> others = userRepository.findAll().stream()
            .filter(u -> !u.getId().equals(userId))
            .toList();

    model.addAttribute("users", others);
    return "friends";
}

@GetMapping("/profile")
public String profile(HttpSession session, Model model) {
    Long userId = (Long) session.getAttribute("userId");
    if (userId == null) {
        return "redirect:/login";
    }

    User user = userRepository.findById(userId).orElse(null);
    if (user == null) {
        return "redirect:/login";
    }

    model.addAttribute("username", user.getUsername());
    model.addAttribute("email", user.getEmail());
    model.addAttribute("initial", user.getFullName().substring(0, 1).toUpperCase());

    model.addAttribute("picture", user.getProfilePicture());

    model.addAttribute("isOwner", true);
    return "profile";
}

@GetMapping("/u/{username}")
public String publicProfile(@PathVariable String username, HttpSession session, Model model) {
    User user = userRepository.findByUsername(username).orElse(null);
    if (user == null) {
        return "redirect:/";
    }

    Long viewerId = (Long) session.getAttribute("userId");
    boolean isOwner = viewerId != null && viewerId.equals(user.getId());

    model.addAttribute("username", user.getUsername());
    model.addAttribute("email", isOwner ? user.getEmail() : null);
    model.addAttribute("initial", user.getFullName().substring(0, 1).toUpperCase());
    model.addAttribute("picture", user.getProfilePicture());
    model.addAttribute("isOwner", isOwner);
    return "profile";
}


@PostMapping("/profile/picture")
public String savePicture(@RequestParam String image, HttpSession session) {
    Long userId = (Long) session.getAttribute("userId");
    if (userId == null) {
        return "redirect:/login";
    }

    User user = userRepository.findById(userId).orElse(null);
    if (user != null && image.startsWith("data:image/") && image.length() < 500000) {
        user.setProfilePicture(image);
        userRepository.save(user);
    }
    return "redirect:/profile";
}

@PostMapping("/profile/picture/remove")
public String removePicture(HttpSession session) {
    Long userId = (Long) session.getAttribute("userId");
    if (userId == null) {
        return "redirect:/login";
    }

    User user = userRepository.findById(userId).orElse(null);
    if (user != null) {
        user.setProfilePicture(null);
        userRepository.save(user);
    }
    return "redirect:/profile";
}

@GetMapping("/logout")
public String logout(HttpSession session) {
    session.invalidate();
    return "redirect:/login";
}
}
