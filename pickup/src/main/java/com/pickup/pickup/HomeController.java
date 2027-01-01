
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

import java.io.IOException;
import java.util.Set;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.multipart.MultipartFile;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Base64;
import org.springframework.http.CacheControl;

import java.time.format.DateTimeFormatter;
import java.util.Locale;

import java.util.ArrayList;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.HashMap;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import java.util.Objects;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;

import java.util.Comparator;



@Controller
public class HomeController {

    private final UserRepository userRepository;
    private final FollowRepository followRepository;
    private final ChatMessageRepository chatMessageRepository;
    private final AttachmentRepository attachmentRepository;
    private final PostRepository postRepository;
    private final SignalingHandler signalingHandler;
    private final PasswordEncoder passwordEncoder;
    private final FollowRequestRepository followRequestRepository;
    private final PostLikeRepository postLikeRepository;
    private final PostCommentRepository postCommentRepository;
    private final CommentLikeRepository commentLikeRepository;
    private final SavedPostRepository savedPostRepository;
    private final ReelRepository reelRepository;

    private static final Path REEL_DIR = Paths.get("uploads", "reels");
    private static final long MAX_VIDEO = 50L * 1024 * 1024;
    private static final Map<String, String> VIDEO_TYPES = Map.of(
            "mp4", "video/mp4", "m4v", "video/mp4",
            "webm", "video/webm", "mov", "video/quicktime");

    private final StoryRepository storyRepository;

    private static final Path STORY_DIR = Paths.get("uploads", "stories");
    private static final Map<String, String> STORY_PHOTO_TYPES = Map.of(
            "png", "image/png", "jpg", "image/jpeg", "jpeg", "image/jpeg",
            "gif", "image/gif", "webp", "image/webp");

    private static final Set<String> BLOCKED_TYPES =
            Set.of("exe", "bat", "cmd", "com", "msi", "scr", "js", "vbs", "jar", "ps1", "sh");
    private static final Set<String> INLINE_IMAGES =
            Set.of("image/png", "image/jpeg", "image/gif", "image/webp");
    private static final Set<String> TOPICS =
            Set.of("Romantic", "Nature", "Travel", "Food", "Music", "Friends", "Funny", "Motivation", "Art", "Study");
    private static final DateTimeFormatter POST_TIME =
            DateTimeFormatter.ofPattern("d MMM yyyy, h:mm a", Locale.ENGLISH);

            public HomeController(UserRepository userRepository,
                          FollowRepository followRepository,
                          FollowRequestRepository followRequestRepository,
                          ChatMessageRepository chatMessageRepository,
                          AttachmentRepository attachmentRepository,
                          PostRepository postRepository,
                          PostLikeRepository postLikeRepository,
                          PostCommentRepository postCommentRepository,
                          CommentLikeRepository commentLikeRepository,
                          SavedPostRepository savedPostRepository,
                          ReelRepository reelRepository,
                          StoryRepository storyRepository,
                          SignalingHandler signalingHandler,
                          PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.followRepository = followRepository;
        this.followRequestRepository = followRequestRepository;
        this.chatMessageRepository = chatMessageRepository;
        this.attachmentRepository = attachmentRepository;
        this.postRepository = postRepository;
        this.postLikeRepository = postLikeRepository;
        this.postCommentRepository = postCommentRepository;
        this.commentLikeRepository = commentLikeRepository;
        this.savedPostRepository = savedPostRepository;
        this.reelRepository = reelRepository;
        this.storyRepository = storyRepository;
        this.signalingHandler = signalingHandler;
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

        // The posts of everyone I follow, plus my own
    List<Long> authorIds = new ArrayList<>(followRepository.findByFollowerId(userId).stream()
            .map(Follow::getFollowingId)
            .toList());
    authorIds.add(userId);

    Map<Long, User> authors = userRepository.findAllById(authorIds).stream()
            .collect(Collectors.toMap(User::getId, u -> u));

        List<Post> posts = postRepository.findTop50ByAuthorIdInOrderByIdDesc(authorIds).stream()
            .filter(p -> authors.containsKey(p.getAuthorId()))
            .toList();

    List<Long> postIds = posts.stream().map(Post::getId).toList();
    List<PostLike> likes = postIds.isEmpty() ? List.of() : postLikeRepository.findByPostIdIn(postIds);

    Map<Long, Long> likeCounts = likes.stream()
            .collect(Collectors.groupingBy(PostLike::getPostId, Collectors.counting()));
    Set<Long> likedByMe = likes.stream()
            .filter(l -> l.getUserId().equals(userId))
            .map(PostLike::getPostId)
            .collect(Collectors.toSet());

        Map<Long, Long> commentCounts = new HashMap<>();
    if (!postIds.isEmpty()) {
        for (Object[] row : postCommentRepository.countByPostIds(postIds)) {
            commentCounts.put((Long) row[0], (Long) row[1]);
        }
    }

    Set<Long> savedByMe = postIds.isEmpty() ? Set.of()
            : savedPostRepository.findByUserIdAndPostIdIn(userId, postIds).stream()
                    .map(SavedPost::getPostId)
                    .collect(Collectors.toSet());

    List<FeedPost> feedPosts = posts.stream()
            .map(p -> toFeedPost(p, authors.get(p.getAuthorId()),
                    likeCounts.getOrDefault(p.getId(), 0L), likedByMe.contains(p.getId()),
                    commentCounts.getOrDefault(p.getId(), 0L), savedByMe.contains(p.getId())))
            .toList();
    model.addAttribute("feedPosts", feedPosts);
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

        List<Long> mutualIds = followingIds.stream()
            .filter(followerIds::contains)
            .toList();

    Set<Long> historyIds = new HashSet<>();
    for (ChatMessage m : chatMessageRepository.findBySenderIdOrRecipientId(userId, userId)) {
        historyIds.add(m.getSenderId().equals(userId) ? m.getRecipientId() : m.getSenderId());
    }

    List<User> contacts = others.stream()
            .filter(u -> mutualIds.contains(u.getId()) || historyIds.contains(u.getId()))
            .toList();

    model.addAttribute("users", others);
    model.addAttribute("following", following);
    model.addAttribute("followingIds", followingIds);
    model.addAttribute("followers", followers);

    model.addAttribute("contacts", contacts);
    model.addAttribute("followerIds", followerIds);

    model.addAttribute("mutualIds", mutualIds);
    model.addAttribute("historyIds", historyIds);

    List<Long> requestedIds = followRequestRepository.findBySenderId(userId).stream()
            .map(FollowRequest::getTargetId)
            .toList();
    model.addAttribute("requestedIds", requestedIds);
    return "friends";
}

@PostMapping("/follow/{targetId}")
@ResponseBody
public ResponseEntity<String> toggleFollow(@PathVariable Long targetId, HttpSession session) {
    Long userId = (Long) session.getAttribute("userId");
    if (userId == null || userId.equals(targetId) || !userRepository.existsById(targetId)) {
        return ResponseEntity.badRequest().body("error");
    }

    // Already following: unfollow
    if (followRepository.existsByFollowerIdAndFollowingId(userId, targetId)) {
        boolean theyFollowMe = followRepository.existsByFollowerIdAndFollowingId(targetId, userId);
        followRepository.deleteByFollowerIdAndFollowingId(userId, targetId);
        if (theyFollowMe) {
            signalingHandler.notifyContactChange(targetId, userId, false);
        }
        return ResponseEntity.ok("unfollowed");
    }

    // A request was already sent: cancel it
    if (followRequestRepository.existsBySenderIdAndTargetId(userId, targetId)) {
        followRequestRepository.deleteBySenderIdAndTargetId(userId, targetId);
        return ResponseEntity.ok("cancelled");
    }

    // Otherwise send a follow request
    followRequestRepository.save(new FollowRequest(userId, targetId));
    return ResponseEntity.ok("requested");
}
private MessageDto toDto(ChatMessage m, Long userId) {
    long age = Duration.between(m.getCreatedAt(), LocalDateTime.now()).getSeconds();
    long secondsLeft = Math.max(0, 60 - age);

    return new MessageDto(m.getId(), m.getClientId(), m.getSenderId().equals(userId),
            m.getText(), m.isDelivered(),
            m.getCreatedAt().atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(),
            m.isEdited(), m.isDeleted(),
            m.getAttachmentId(), m.getAttachmentName(),
            m.getAttachmentType(), m.getAttachmentSize(),
            secondsLeft);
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
            .map(m -> toDto(m, userId))
            .toList();
}

private String cleanFileName(String original) {
    String name = (original == null) ? "file" : original;
    name = name.replace("\\", "/");
    name = name.substring(name.lastIndexOf('/') + 1);
    name = name.replaceAll("[^A-Za-z0-9._ ()-]", "_").trim();
    if (name.isEmpty()) {
        name = "file";
    }
    return name.length() > 100 ? name.substring(name.length() - 100) : name;
}

@PostMapping("/messages/{otherId}/attachment")
@ResponseBody
public ResponseEntity<MessageDto> sendAttachment(@PathVariable Long otherId,
                                                 @RequestParam MultipartFile file,
                                                 @RequestParam(defaultValue = "") String caption,
                                                 @RequestParam String cid,
                                                 HttpSession session) throws IOException {
    Long userId = (Long) session.getAttribute("userId");
        boolean allowed = userId != null
            && followRepository.existsByFollowerIdAndFollowingId(userId, otherId)
            && followRepository.existsByFollowerIdAndFollowingId(otherId, userId);

    caption = caption.trim();
    if (!allowed || file.isEmpty() || file.getSize() > 5 * 1024 * 1024
            || caption.length() > 500 || !cid.matches("[A-Za-z0-9-]{1,64}")) {
        return ResponseEntity.badRequest().build();
    }

    String name = cleanFileName(file.getOriginalFilename());
    String extension = name.contains(".")
            ? name.substring(name.lastIndexOf('.') + 1).toLowerCase() : "";
    if (BLOCKED_TYPES.contains(extension)) {
        return ResponseEntity.badRequest().build();
    }

    String type = file.getContentType();
    if (type == null || type.length() > 100) {
        type = "application/octet-stream";
    }

    Attachment attachment = attachmentRepository.save(
            new Attachment(name, type, file.getSize(), file.getBytes()));

    ChatMessage message = new ChatMessage(userId, otherId, cid, caption, false);
    message.setAttachment(attachment.getId(), name, type, file.getSize());
    message = chatMessageRepository.save(message);

    signalingHandler.pushToRecipient(message);

    return ResponseEntity.ok(toDto(message, userId));
}

@GetMapping("/attachments/{id}")
public ResponseEntity<byte[]> downloadAttachment(@PathVariable Long id, HttpSession session) {
    Long userId = (Long) session.getAttribute("userId");
    if (userId == null) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
    }

    ChatMessage message = chatMessageRepository.findFirstByAttachmentId(id).orElse(null);
    if (message == null || message.isDeleted()
            || !(message.getSenderId().equals(userId) || message.getRecipientId().equals(userId))) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
    }

    Attachment attachment = attachmentRepository.findById(id).orElse(null);
    if (attachment == null) {
        return ResponseEntity.notFound().build();
    }

    boolean inlineImage = INLINE_IMAGES.contains(attachment.getContentType());
    ContentDisposition disposition = (inlineImage
            ? ContentDisposition.inline() : ContentDisposition.attachment())
            .filename(attachment.getName()).build();

    return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
            .contentType(inlineImage
                    ? MediaType.parseMediaType(attachment.getContentType())
                    : MediaType.APPLICATION_OCTET_STREAM)
            .body(attachment.getData());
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

    model.addAttribute("posts", postRepository.findByAuthorIdOrderByIdDesc(userId)
            .stream().map(this::toView).toList());

    model.addAttribute("followingCount", followRepository.countByFollowerId(userId));
    model.addAttribute("followersCount", followRepository.countByFollowingId(userId));
    model.addAttribute("postCount", postRepository.countByAuthorId(userId));

    model.addAttribute("followingCount", followRepository.countByFollowerId(user.getId()));
    model.addAttribute("followersCount", followRepository.countByFollowingId(user.getId()));
    model.addAttribute("postCount", postRepository.countByAuthorId(user.getId()));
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

@GetMapping("/search/users")
@ResponseBody
public List<UserResult> searchUsers(@RequestParam String q, HttpSession session) {
    Long userId = (Long) session.getAttribute("userId");
    String term = q.trim();
    if (userId == null || term.isEmpty() || term.length() > 50) {
        return List.of();
    }

    return userRepository
            .findTop8ByUsernameContainingIgnoreCaseOrFullNameContainingIgnoreCaseOrderByUsernameAsc(term, term)
            .stream()
            .filter(u -> !u.getId().equals(userId))
            .map(u -> new UserResult(u.getId(), u.getUsername(), u.getFullName(),
                    u.getProfilePicture() != null))
            .toList();
}

@GetMapping("/users/{id}/photo")
public ResponseEntity<byte[]> userPhoto(@PathVariable Long id) {
    User user = userRepository.findById(id).orElse(null);
    String data = (user == null) ? null : user.getProfilePicture();
    if (data == null || !data.startsWith("data:image/")) {
        return ResponseEntity.notFound().build();
    }

    int semi = data.indexOf(';');
    int comma = data.indexOf(',');
    if (semi < 0 || comma < 0 || semi > comma || !data.substring(semi, comma).equals(";base64")) {
        return ResponseEntity.notFound().build();
    }

    String type = data.substring(5, semi);
    if (!INLINE_IMAGES.contains(type)) {
        return ResponseEntity.notFound().build();
    }

    try {
        byte[] bytes = Base64.getDecoder().decode(data.substring(comma + 1));
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(type))
                .cacheControl(CacheControl.maxAge(Duration.ofSeconds(60)))
                .body(bytes);
    } catch (IllegalArgumentException e) {
        return ResponseEntity.notFound().build();
    }
}

private PostView toView(Post p) {
    return new PostView(p.getId(), p.getTitle(), p.getText(), p.getTopic(),
            p.getImageId() != null, p.getCreatedAt().format(POST_TIME));
}

private FeedPost toFeedPost(Post p, User author, long likes, boolean liked,
                            long comments, boolean saved) {
    return new FeedPost(p.getId(), author.getId(), author.getUsername(),
            author.getFullName().substring(0, 1).toUpperCase(),
            author.getProfilePicture() != null,
            p.getTitle(), p.getText(), p.getTopic(),
            p.getImageId() != null,
            p.getCreatedAt().format(POST_TIME),
            likes, liked, comments, saved);
}

@PostMapping("/posts")
@ResponseBody
public ResponseEntity<String> createPost(@RequestParam(defaultValue = "") String title,
                                         @RequestParam(defaultValue = "") String text,
                                         @RequestParam(defaultValue = "") String topic,
                                         @RequestParam(required = false) MultipartFile image,
                                         HttpSession session) throws IOException {
    Long userId = (Long) session.getAttribute("userId");
    if (userId == null) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body("login");
    }

    title = title.trim();
    text = text.trim();
    topic = topic.trim();
    boolean hasImage = image != null && !image.isEmpty();

    if ((text.isEmpty() && !hasImage) || title.length() > 100 || text.length() > 500
            || (!topic.isEmpty() && !TOPICS.contains(topic))) {
        return ResponseEntity.badRequest().body("invalid");
    }

    Long imageId = null;
    if (hasImage) {
        String type = image.getContentType();
        if (type == null || !INLINE_IMAGES.contains(type) || image.getSize() > 5 * 1024 * 1024) {
            return ResponseEntity.badRequest().body("invalid");
        }
        Attachment saved = attachmentRepository.save(
                new Attachment("post-image", type, image.getSize(), image.getBytes()));
        imageId = saved.getId();
    }

    postRepository.save(new Post(userId, title, text, topic, imageId));
    return ResponseEntity.ok("ok");
}

@GetMapping("/posts/{id}/image")
public ResponseEntity<byte[]> postImage(@PathVariable Long id) {
    Post post = postRepository.findById(id).orElse(null);
    if (post == null || post.getImageId() == null) {
        return ResponseEntity.notFound().build();
    }

    Attachment attachment = attachmentRepository.findById(post.getImageId()).orElse(null);
    if (attachment == null || !INLINE_IMAGES.contains(attachment.getContentType())) {
        return ResponseEntity.notFound().build();
    }

    return ResponseEntity.ok()
            .contentType(MediaType.parseMediaType(attachment.getContentType()))
            .cacheControl(CacheControl.maxAge(Duration.ofMinutes(5)))
            .body(attachment.getData());
}

@GetMapping("/follow-requests")
@ResponseBody
public List<UserResult> followRequests(HttpSession session) {
    Long userId = (Long) session.getAttribute("userId");
    if (userId == null) {
        return List.of();
    }

    List<Long> senderIds = followRequestRepository.findByTargetIdOrderByIdDesc(userId).stream()
            .map(FollowRequest::getSenderId)
            .toList();

    Map<Long, User> byId = userRepository.findAllById(senderIds).stream()
            .collect(Collectors.toMap(User::getId, u -> u));

    return senderIds.stream()
            .filter(byId::containsKey)
            .map(id -> {
                User u = byId.get(id);
                return new UserResult(u.getId(), u.getUsername(), u.getFullName(),
                        u.getProfilePicture() != null);
            })
            .toList();
}

@PostMapping("/follow-requests/{senderId}/accept")
@ResponseBody
public ResponseEntity<String> acceptRequest(@PathVariable Long senderId, HttpSession session) {
    Long userId = (Long) session.getAttribute("userId");
    if (userId == null || !followRequestRepository.existsBySenderIdAndTargetId(senderId, userId)) {
        return ResponseEntity.badRequest().body("error");
    }

    followRequestRepository.deleteBySenderIdAndTargetId(senderId, userId);
    if (!followRepository.existsByFollowerIdAndFollowingId(senderId, userId)) {
        followRepository.save(new Follow(senderId, userId));
    }

    boolean mutual = followRepository.existsByFollowerIdAndFollowingId(userId, senderId);
    signalingHandler.notifyFollowAccepted(senderId, userId, mutual);
    return ResponseEntity.ok("ok");
}

@PostMapping("/follow-requests/{senderId}/decline")
@ResponseBody
public ResponseEntity<String> declineRequest(@PathVariable Long senderId, HttpSession session) {
    Long userId = (Long) session.getAttribute("userId");
    if (userId == null) {
        return ResponseEntity.badRequest().body("error");
    }

    followRequestRepository.deleteBySenderIdAndTargetId(senderId, userId);
    return ResponseEntity.ok("ok");
}

@PostMapping("/posts/{id}/like")
@ResponseBody
public ResponseEntity<String> toggleLike(@PathVariable Long id, HttpSession session) {
    Long userId = (Long) session.getAttribute("userId");
    Post post = postRepository.findById(id).orElse(null);
    if (userId == null || post == null) {
        return ResponseEntity.badRequest().body("error");
    }

    boolean allowed = post.getAuthorId().equals(userId)
            || followRepository.existsByFollowerIdAndFollowingId(userId, post.getAuthorId());
    if (!allowed) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body("error");
    }

    String state;
    if (postLikeRepository.existsByPostIdAndUserId(id, userId)) {
        postLikeRepository.deleteByPostIdAndUserId(id, userId);
        state = "unliked";
    } else {
        postLikeRepository.save(new PostLike(id, userId));
        state = "liked";
    }
    return ResponseEntity.ok(state + ":" + postLikeRepository.countByPostId(id));
}

private boolean canSee(Post post, Long userId) {
    return post.getAuthorId().equals(userId)
            || followRepository.existsByFollowerIdAndFollowingId(userId, post.getAuthorId());
}

private CommentView toCommentView(PostComment c, User author, Post post, Long userId,
                                  long likes, boolean liked) {
    return new CommentView(c.getId(), author.getId(), author.getUsername(),
            author.getFullName().substring(0, 1).toUpperCase(),
            author.getProfilePicture() != null,
            c.getText(), c.getCreatedAt().format(POST_TIME),
            c.getUserId().equals(userId) || post.getAuthorId().equals(userId),
            c.getParentId(), likes, liked);
}

@GetMapping("/posts/{id}/comments")
@ResponseBody
public List<CommentView> comments(@PathVariable Long id, HttpSession session) {
    Long userId = (Long) session.getAttribute("userId");
    Post post = postRepository.findById(id).orElse(null);
    if (userId == null || post == null || !canSee(post, userId)) {
        return List.of();
    }

    List<PostComment> list = postCommentRepository.findByPostIdOrderByIdAsc(id);

    Map<Long, User> authors = userRepository
            .findAllById(list.stream().map(PostComment::getUserId).distinct().toList())
            .stream()
            .collect(Collectors.toMap(User::getId, u -> u));

    List<Long> commentIds = list.stream().map(PostComment::getId).toList();
    List<CommentLike> likes = commentIds.isEmpty()
            ? List.of() : commentLikeRepository.findByCommentIdIn(commentIds);

    Map<Long, Long> likeCounts = likes.stream()
            .collect(Collectors.groupingBy(CommentLike::getCommentId, Collectors.counting()));
    Set<Long> likedByMe = likes.stream()
            .filter(l -> l.getUserId().equals(userId))
            .map(CommentLike::getCommentId)
            .collect(Collectors.toSet());

    return list.stream()
            .filter(c -> authors.containsKey(c.getUserId()))
            .map(c -> toCommentView(c, authors.get(c.getUserId()), post, userId,
                    likeCounts.getOrDefault(c.getId(), 0L), likedByMe.contains(c.getId())))
            .toList();
}

@PostMapping("/posts/{id}/comments")
@ResponseBody
public ResponseEntity<CommentView> addComment(@PathVariable Long id,
                                              @RequestParam String text,
                                              @RequestParam(required = false) Long parentId,
                                              HttpSession session) {
    Long userId = (Long) session.getAttribute("userId");
    Post post = postRepository.findById(id).orElse(null);
    text = text.trim();

    if (userId == null || post == null || !canSee(post, userId)
            || text.isEmpty() || text.length() > 300) {
        return ResponseEntity.badRequest().build();
    }

    // A reply always belongs to the main comment of its thread
    Long threadId = null;
    if (parentId != null) {
        PostComment parent = postCommentRepository.findById(parentId).orElse(null);
        if (parent == null || !parent.getPostId().equals(id)) {
            return ResponseEntity.badRequest().build();
        }
        threadId = (parent.getParentId() != null) ? parent.getParentId() : parent.getId();
    }

    User me = userRepository.findById(userId).orElse(null);
    if (me == null) {
        return ResponseEntity.badRequest().build();
    }

    PostComment saved = postCommentRepository.save(new PostComment(id, userId, text, threadId));
    return ResponseEntity.ok(toCommentView(saved, me, post, userId, 0L, false));
}

@PostMapping("/comments/{id}/delete")
@ResponseBody
public ResponseEntity<String> deleteComment(@PathVariable Long id, HttpSession session) {
    Long userId = (Long) session.getAttribute("userId");
    PostComment comment = postCommentRepository.findById(id).orElse(null);
    if (userId == null || comment == null) {
        return ResponseEntity.badRequest().body("error");
    }

    Post post = postRepository.findById(comment.getPostId()).orElse(null);
    boolean allowed = comment.getUserId().equals(userId)
            || (post != null && post.getAuthorId().equals(userId));
    if (!allowed) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body("error");
    }

    if (comment.getParentId() == null) {
        for (PostComment reply : postCommentRepository.findByParentId(comment.getId())) {
            commentLikeRepository.deleteByCommentId(reply.getId());
        }
        postCommentRepository.deleteByParentId(comment.getId());
    }
    commentLikeRepository.deleteByCommentId(comment.getId());
    postCommentRepository.delete(comment);
    return ResponseEntity.ok("ok");
}

@PostMapping("/comments/{id}/like")
@ResponseBody
public ResponseEntity<String> toggleCommentLike(@PathVariable Long id, HttpSession session) {
    Long userId = (Long) session.getAttribute("userId");
    PostComment comment = postCommentRepository.findById(id).orElse(null);
    Post post = (comment == null) ? null : postRepository.findById(comment.getPostId()).orElse(null);

    if (userId == null || comment == null || post == null || !canSee(post, userId)) {
        return ResponseEntity.badRequest().body("error");
    }

    String state;
    if (commentLikeRepository.existsByCommentIdAndUserId(id, userId)) {
        commentLikeRepository.deleteByCommentIdAndUserId(id, userId);
        state = "unliked";
    } else {
        commentLikeRepository.save(new CommentLike(id, userId));
        state = "liked";
    }
    return ResponseEntity.ok(state + ":" + commentLikeRepository.countByCommentId(id));
}

@GetMapping("/p/{id}")
public String postPage(@PathVariable Long id, HttpSession session, Model model) {
    Post post = postRepository.findById(id).orElse(null);
    User author = (post == null) ? null : userRepository.findById(post.getAuthorId()).orElse(null);
    if (post == null || author == null) {
        return "redirect:/";
    }

    String base = ServletUriComponentsBuilder.fromCurrentContextPath().toUriString();

    String description = (post.getText() != null && !post.getText().isBlank())
            ? post.getText() : "A post on Pickup";
    if (description.length() > 150) {
        description = description.substring(0, 150) + "...";
    }

    model.addAttribute("p", toFeedPost(post, author, 0L, false, 0L, false));
    model.addAttribute("loggedIn", session.getAttribute("userId") != null);
    model.addAttribute("ogTitle", author.getUsername() + " on Pickup");
    model.addAttribute("ogDescription", description);
    model.addAttribute("ogImage", post.getImageId() != null ? base + "/posts/" + post.getId() + "/image" : null);
    model.addAttribute("pageUrl", base + "/p/" + post.getId());
    return "post";
}

private void fillSettings(Model model, User user) {
    model.addAttribute("fullName", user.getFullName());
    model.addAttribute("username", user.getUsername());
    model.addAttribute("email", user.getEmail());
}

@GetMapping("/settings")
public String settings(@RequestParam(required = false) String saved,
                       HttpSession session, Model model) {
    Long userId = (Long) session.getAttribute("userId");
    User user = (userId == null) ? null : userRepository.findById(userId).orElse(null);
    if (user == null) {
        return "redirect:/login";
    }

    fillSettings(model, user);
    model.addAttribute("saved", saved);
    return "settings";
}

@PostMapping("/settings/profile")
public String saveProfile(@RequestParam String fullName,
                          @RequestParam String username,
                          @RequestParam String email,
                          HttpSession session, Model model) {
    Long userId = (Long) session.getAttribute("userId");
    User user = (userId == null) ? null : userRepository.findById(userId).orElse(null);
    if (user == null) {
        return "redirect:/login";
    }

    fullName = fullName.trim();
    username = username.trim();
    email = email.trim().toLowerCase();

    String error = null;
    if (fullName.isEmpty() || username.isEmpty() || email.isEmpty()) {
        error = "Please fill in all fields.";
    } else if (fullName.length() > 100 || username.length() > 30) {
        error = "The name or username is too long.";
    } else if (!email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
        error = "Please enter a valid email address.";
    } else if (!username.equals(user.getUsername()) && userRepository.existsByUsername(username)) {
        error = "This username is already taken.";
    } else if (!email.equals(user.getEmail()) && userRepository.existsByEmail(email)) {
        error = "This email is already registered.";
    }

    if (error != null) {
        model.addAttribute("fullName", fullName);
        model.addAttribute("username", username);
        model.addAttribute("email", email);
        model.addAttribute("profileError", error);
        return "settings";
    }

    user.setFullName(fullName);
    user.setUsername(username);
    user.setEmail(email);
    userRepository.save(user);
    return "redirect:/settings?saved=profile";
}

@PostMapping("/settings/password")
public String changePassword(@RequestParam String currentPassword,
                             @RequestParam String newPassword,
                             @RequestParam String confirmPassword,
                             HttpSession session, Model model) {
    Long userId = (Long) session.getAttribute("userId");
    User user = (userId == null) ? null : userRepository.findById(userId).orElse(null);
    if (user == null) {
        return "redirect:/login";
    }

    String error = null;
    if (!passwordEncoder.matches(currentPassword, user.getPassword())) {
        error = "Your current password is incorrect.";
    } else if (newPassword.length() < 6) {
        error = "The new password must be at least 6 characters.";
    } else if (!newPassword.equals(confirmPassword)) {
        error = "The new passwords do not match.";
    } else if (passwordEncoder.matches(newPassword, user.getPassword())) {
        error = "The new password must be different from the current one.";
    }

    if (error != null) {
        fillSettings(model, user);
        model.addAttribute("passwordError", error);
        return "settings";
    }

    user.setPassword(passwordEncoder.encode(newPassword));
    userRepository.save(user);
    return "redirect:/settings?saved=password";
}

@PostMapping("/posts/{id}/save")
@ResponseBody
public ResponseEntity<String> toggleSave(@PathVariable Long id, HttpSession session) {
    Long userId = (Long) session.getAttribute("userId");
    Post post = postRepository.findById(id).orElse(null);
    if (userId == null || post == null || !canSee(post, userId)) {
        return ResponseEntity.badRequest().body("error");
    }

    if (savedPostRepository.existsByUserIdAndPostId(userId, id)) {
        savedPostRepository.deleteByUserIdAndPostId(userId, id);
        return ResponseEntity.ok("unsaved");
    }

    savedPostRepository.save(new SavedPost(userId, id));
    return ResponseEntity.ok("saved");
}

@GetMapping("/saved")
public String savedPosts(HttpSession session, Model model) {
    Long userId = (Long) session.getAttribute("userId");
    if (userId == null) {
        return "redirect:/login";
    }

    List<Long> savedIds = savedPostRepository.findByUserIdOrderByIdDesc(userId).stream()
            .map(SavedPost::getPostId)
            .toList();

    Map<Long, Post> postsById = postRepository.findAllById(savedIds).stream()
            .collect(Collectors.toMap(Post::getId, p -> p));

    Set<Long> followingIds = followRepository.findByFollowerId(userId).stream()
            .map(Follow::getFollowingId)
            .collect(Collectors.toSet());

    // Only posts I am still allowed to see
    List<Post> visible = savedIds.stream()
            .map(postsById::get)
            .filter(Objects::nonNull)
            .filter(p -> p.getAuthorId().equals(userId) || followingIds.contains(p.getAuthorId()))
            .toList();

    Map<Long, User> authors = userRepository
            .findAllById(visible.stream().map(Post::getAuthorId).distinct().toList())
            .stream()
            .collect(Collectors.toMap(User::getId, u -> u));

    List<FeedPost> savedPosts = visible.stream()
            .filter(p -> authors.containsKey(p.getAuthorId()))
            .map(p -> toFeedPost(p, authors.get(p.getAuthorId()), 0L, false, 0L, true))
            .toList();

    model.addAttribute("savedPosts", savedPosts);
    return "saved";
}

@GetMapping("/notifications")
@ResponseBody
public List<NotificationItem> notifications(HttpSession session) {
    Long userId = (Long) session.getAttribute("userId");
    if (userId == null) {
        return List.of();
    }

    List<Long> requestSenders = followRequestRepository.findByTargetIdOrderByIdDesc(userId).stream()
            .map(FollowRequest::getSenderId)
            .toList();

    Map<Long, Long> unread = chatMessageRepository.findByRecipientIdAndSeenFalse(userId).stream()
            .filter(m -> !m.isDeleted())
            .collect(Collectors.groupingBy(ChatMessage::getSenderId, Collectors.counting()));

    List<Long> allIds = new ArrayList<>(requestSenders);
    allIds.addAll(unread.keySet());

    Map<Long, User> users = userRepository.findAllById(allIds.stream().distinct().toList()).stream()
            .collect(Collectors.toMap(User::getId, u -> u));

    List<NotificationItem> items = new ArrayList<>();

    for (Long id : requestSenders) {
        User u = users.get(id);
        if (u != null) {
            items.add(new NotificationItem("follow", u.getId(), u.getUsername(),
                    u.getFullName().substring(0, 1).toUpperCase(),
                    u.getProfilePicture() != null, 1));
        }
    }

    for (Map.Entry<Long, Long> entry : unread.entrySet()) {
        User u = users.get(entry.getKey());
        if (u != null) {
            items.add(new NotificationItem("message", u.getId(), u.getUsername(),
                    u.getFullName().substring(0, 1).toUpperCase(),
                    u.getProfilePicture() != null, entry.getValue()));
        }
    }

    return items;
}

@PostMapping("/messages/{otherId}/seen")
@ResponseBody
public ResponseEntity<String> markSeen(@PathVariable Long otherId, HttpSession session) {
    Long userId = (Long) session.getAttribute("userId");
    if (userId == null) {
        return ResponseEntity.badRequest().body("error");
    }

    List<ChatMessage> list = chatMessageRepository.findBySenderIdAndRecipientIdAndSeenFalse(otherId, userId);
    list.forEach(m -> m.setSeen(true));
    chatMessageRepository.saveAll(list);
    return ResponseEntity.ok("ok");
}

@PostMapping("/reels")
@ResponseBody
public ResponseEntity<String> createReel(@RequestParam MultipartFile video,
                                         HttpSession session) throws IOException {
    Long userId = (Long) session.getAttribute("userId");
    if (userId == null) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body("login");
    }

    String name = cleanFileName(video.getOriginalFilename());
    String extension = name.contains(".")
            ? name.substring(name.lastIndexOf('.') + 1).toLowerCase() : "";

    if (video.isEmpty() || video.getSize() > MAX_VIDEO || !VIDEO_TYPES.containsKey(extension)) {
        return ResponseEntity.badRequest().body("invalid");
    }

    Files.createDirectories(REEL_DIR);
    String fileName = UUID.randomUUID() + "." + extension;
    Files.copy(video.getInputStream(), REEL_DIR.resolve(fileName), StandardCopyOption.REPLACE_EXISTING);

    reelRepository.save(new Reel(userId, fileName, VIDEO_TYPES.get(extension)));
    return ResponseEntity.ok("ok");
}

@GetMapping("/reels")
public String reels(HttpSession session, Model model) {
    Long userId = (Long) session.getAttribute("userId");
    if (userId == null) {
        return "redirect:/login";
    }

    List<Long> authorIds = new ArrayList<>(followRepository.findByFollowerId(userId).stream()
            .map(Follow::getFollowingId)
            .toList());
    authorIds.add(userId);

    List<Reel> reels = reelRepository.findTop30ByAuthorIdInOrderByIdDesc(authorIds);

    Map<Long, User> authors = userRepository.findAllById(authorIds).stream()
            .collect(Collectors.toMap(User::getId, u -> u));

    List<ReelView> views = reels.stream()
            .filter(r -> authors.containsKey(r.getAuthorId()))
            .map(r -> {
                User a = authors.get(r.getAuthorId());
                return new ReelView(r.getId(), a.getId(), a.getUsername(),
                        a.getFullName().substring(0, 1).toUpperCase(),
                        a.getProfilePicture() != null,
                        r.getCreatedAt().format(POST_TIME),
                        a.getId().equals(userId));
            })
            .toList();

    model.addAttribute("reels", views);
    return "reels";
}

@GetMapping("/reels/{id}/video")
public ResponseEntity<Resource> reelVideo(@PathVariable Long id, HttpSession session) {
    Long userId = (Long) session.getAttribute("userId");
    Reel reel = reelRepository.findById(id).orElse(null);
    if (userId == null || reel == null) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
    }

    boolean allowed = reel.getAuthorId().equals(userId)
            || followRepository.existsByFollowerIdAndFollowingId(userId, reel.getAuthorId());
    if (!allowed) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
    }

    Path file = REEL_DIR.resolve(reel.getFileName());
    if (!Files.exists(file)) {
        return ResponseEntity.notFound().build();
    }

    return ResponseEntity.ok()
            .contentType(MediaType.parseMediaType(reel.getContentType()))
            .body(new FileSystemResource(file));
}

@PostMapping("/reels/{id}/delete")
@ResponseBody
public ResponseEntity<String> deleteReel(@PathVariable Long id, HttpSession session) throws IOException {
    Long userId = (Long) session.getAttribute("userId");
    Reel reel = reelRepository.findById(id).orElse(null);
    if (userId == null || reel == null || !reel.getAuthorId().equals(userId)) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body("error");
    }

    Files.deleteIfExists(REEL_DIR.resolve(reel.getFileName()));
    reelRepository.delete(reel);
    return ResponseEntity.ok("ok");
}

@PostMapping("/stories")
@ResponseBody
public ResponseEntity<String> createStory(@RequestParam MultipartFile media,
                                          @RequestParam(defaultValue = "") String caption,
                                          HttpSession session) throws IOException {
    Long userId = (Long) session.getAttribute("userId");
    if (userId == null) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body("login");
    }

    caption = caption.trim();

    String name = cleanFileName(media.getOriginalFilename());
    String extension = name.contains(".")
            ? name.substring(name.lastIndexOf('.') + 1).toLowerCase() : "";

    boolean isPhoto = STORY_PHOTO_TYPES.containsKey(extension);
    String type = isPhoto ? STORY_PHOTO_TYPES.get(extension) : VIDEO_TYPES.get(extension);
    long limit = isPhoto ? 10L * 1024 * 1024 : MAX_VIDEO;

    if (media.isEmpty() || type == null || media.getSize() > limit || caption.length() > 200) {
        return ResponseEntity.badRequest().body("invalid");
    }

    Files.createDirectories(STORY_DIR);
    String fileName = UUID.randomUUID() + "." + extension;
    Files.copy(media.getInputStream(), STORY_DIR.resolve(fileName), StandardCopyOption.REPLACE_EXISTING);

    storyRepository.save(new Story(userId, fileName, type, caption));
    return ResponseEntity.ok("ok");
}

@GetMapping("/stories/data")
@ResponseBody
public List<StoryGroup> storyData(HttpSession session) {
    Long userId = (Long) session.getAttribute("userId");
    if (userId == null) {
        return List.of();
    }

    List<Long> authorIds = new ArrayList<>(followRepository.findByFollowerId(userId).stream()
            .map(Follow::getFollowingId)
            .toList());
    authorIds.add(userId);

    // Stories live for 24 hours
    List<Story> stories = storyRepository.findByAuthorIdInAndCreatedAtAfterOrderByIdAsc(
            authorIds, LocalDateTime.now().minusHours(24));

    Map<Long, List<Story>> byAuthor = stories.stream()
            .collect(Collectors.groupingBy(Story::getAuthorId));

    Map<Long, User> users = userRepository.findAllById(byAuthor.keySet()).stream()
            .collect(Collectors.toMap(User::getId, u -> u));

    List<StoryGroup> groups = new ArrayList<>();
    for (Map.Entry<Long, List<Story>> entry : byAuthor.entrySet()) {
        User u = users.get(entry.getKey());
        if (u == null) {
            continue;
        }
        List<StoryItem> items = entry.getValue().stream()
                .map(s -> new StoryItem(s.getId(),
                        s.getContentType().startsWith("video/") ? "video" : "image",
                        s.getCaption() == null ? "" : s.getCaption()))
                .toList();
        groups.add(new StoryGroup(u.getId(), u.getUsername(),
                u.getFullName().substring(0, 1).toUpperCase(),
                u.getProfilePicture() != null, u.getId().equals(userId), items));
    }

    // My own stories first, then the newest
    groups.sort(Comparator.comparing((StoryGroup gr) -> !gr.mine())
            .thenComparing(gr -> -gr.items().get(gr.items().size() - 1).id()));
    return groups;
}

@GetMapping("/stories/{id}/media")
public ResponseEntity<Resource> storyMedia(@PathVariable Long id, HttpSession session) {
    Long userId = (Long) session.getAttribute("userId");
    Story story = storyRepository.findById(id).orElse(null);
    if (userId == null || story == null) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
    }

    boolean allowed = story.getAuthorId().equals(userId)
            || followRepository.existsByFollowerIdAndFollowingId(userId, story.getAuthorId());
    boolean fresh = story.getCreatedAt().isAfter(LocalDateTime.now().minusHours(24));
    if (!allowed || !fresh) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
    }

    Path file = STORY_DIR.resolve(story.getFileName());
    if (!Files.exists(file)) {
        return ResponseEntity.notFound().build();
    }

    return ResponseEntity.ok()
            .contentType(MediaType.parseMediaType(story.getContentType()))
            .body(new FileSystemResource(file));
}

@PostMapping("/stories/{id}/delete")
@ResponseBody
public ResponseEntity<String> deleteStory(@PathVariable Long id, HttpSession session) throws IOException {
    Long userId = (Long) session.getAttribute("userId");
    Story story = storyRepository.findById(id).orElse(null);
    if (userId == null || story == null || !story.getAuthorId().equals(userId)) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body("error");
    }

    Files.deleteIfExists(STORY_DIR.resolve(story.getFileName()));
    storyRepository.delete(story);
    return ResponseEntity.ok("ok");
}

@GetMapping("/logout")
public String logout(HttpSession session) {
    session.invalidate();
    return "redirect:/login";
}
}
