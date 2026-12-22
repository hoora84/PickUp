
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

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ResponseBody;

import java.time.ZoneId;

@Controller
public class HomeController {

    private final UserRepository userRepository;
    private final FollowRepository followRepository;
    private final ChatMessageRepository chatMessageRepository;
    private final PasswordEncoder passwordEncoder;

    public HomeController(UserRepository userRepository,
                          FollowRepository followRepository,
                          ChatMessageRepository chatMessageRepository,
                          PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.followRepository = followRepository;
        this.chatMessageRepository = chatMessageRepository;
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

    List<Long> followingIds = followRepository.findByFollowerId(userId).stream()
            .map(Follow::getFollowingId)
            .toList();

    List<User> others = userRepository.findAll().stream()
            .filter(u -> !u.getId().equals(userId))
            .toList();

    List<User> following = others.stream()
            .filter(u -> followingIds.contains(u.getId()))
            .toList();

    List<Long> followerIds = followRepository.findByFollowingId(userId).stream()
        .map(Follow::getFollowerId)
        .toList();

    List<User> followers = others.stream()
        .filter(u -> followerIds.contains(u.getId()))
        .toList();

    List<User> contacts = others.stream()
        .filter(u -> followingIds.contains(u.getId()) || followerIds.contains(u.getId()))
        .toList();

    model.addAttribute("users", others);
    model.addAttribute("following", following);
    model.addAttribute("followingIds", followingIds);
    model.addAttribute("followers", followers);

    model.addAttribute("contacts", contacts);
    return "friends";
}

@PostMapping("/follow/{targetId}")
@ResponseBody
public ResponseEntity<String> toggleFollow(@PathVariable Long targetId, HttpSession session) {
    Long userId = (Long) session.getAttribute("userId");
    if (userId == null || userId.equals(targetId) || !userRepository.existsById(targetId)) {
        return ResponseEntity.badRequest().body("error");
    }

    if (followRepository.existsByFollowerIdAndFollowingId(userId, targetId)) {
        followRepository.deleteByFollowerIdAndFollowingId(userId, targetId);
        return ResponseEntity.ok("unfollowed");
    }

    followRepository.save(new Follow(userId, targetId));
    return ResponseEntity.ok("followed");
}

@GetMapping("/messages/{otherId}")
@ResponseBody
public List<MessageDto> messages(@PathVariable Long otherId, HttpSession session) {
    Long userId = (Long) session.getAttribute("userId");
    if (userId == null) {
        return List.of();
    }

    return chatMessageRepository.findConversation(userId, otherId).stream()
                                    .filter(m -> !(m.getSenderId().equals(userId) && m.isHiddenBySender()))
                                    .map(m -> new MessageDto(m.getId(), m.getClientId(), m.getSenderId().equals(userId),
                                     m.getText(), m.isDelivered(),
                                     m.getCreatedAt().atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(),
                                     m.isEdited(), m.isDeleted()))
            .toList();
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
