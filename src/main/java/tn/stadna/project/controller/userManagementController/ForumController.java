package tn.stadna.project.controller.userManagementController;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tn.stadna.project.entities.User;
import tn.stadna.project.repository.UserRepository;
import tn.stadna.project.services.userServices.ForumResponse;
import tn.stadna.project.services.userServices.ForumService;
import tn.stadna.project.services.userServices.ForumVoteRequest;
import tn.stadna.project.services.userServices.ForumVoteResult;
import tn.stadna.project.services.userServices.ForumWriteRequest;

import java.util.List;

@RestController
@RequestMapping("/api/forums")
public class ForumController {

    private final ForumService forumService;
    private final UserRepository userRepository;

    public ForumController(ForumService forumService, UserRepository userRepository) {
        this.forumService = forumService;
        this.userRepository = userRepository;
    }

    @GetMapping
    public List<ForumResponse> getAll(Authentication authentication) {
        return forumService.getAll(resolveUserId(authentication));
    }

    @GetMapping("/{id}")
    public ForumResponse getById(@PathVariable Long id, Authentication authentication) {
        return forumService.getById(id, resolveUserId(authentication));
    }

    @PostMapping
    public ResponseEntity<ForumResponse> create(
            @RequestBody ForumWriteRequest payload,
            Authentication authentication) {
        ForumResponse created = forumService.create(payload, resolveUserId(authentication));
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping("/{id}")
    public ForumResponse update(
            @PathVariable Long id,
            @RequestBody ForumWriteRequest payload,
            Authentication authentication) {
        return forumService.update(id, payload, resolveUserId(authentication));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        forumService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/vote")
    public ForumVoteResult vote(
            @PathVariable Long id,
            @RequestBody(required = false) ForumVoteRequest payload,
            Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication required");
        }
        String vote = payload != null ? payload.getVote() : null;
        return forumService.vote(id, authentication.getName(), vote);
    }

    private Long resolveUserId(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return null;
        }
        return userRepository.findByUsername(authentication.getName())
                .map(User::getId)
                .orElse(null);
    }
}
