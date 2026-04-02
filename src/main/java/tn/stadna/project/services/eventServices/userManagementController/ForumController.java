package tn.stadna.project.services.eventServices.userManagementController;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tn.stadna.project.entities.Forum;
import tn.stadna.project.services.userServices.ForumService;

import java.util.List;

@RestController
@RequestMapping("/api/forums")
public class ForumController {

    private final ForumService forumService;

    public ForumController(ForumService forumService) {
        this.forumService = forumService;
    }

    @GetMapping
    public List<Forum> getAll() {
        return forumService.getAll();
    }

    @GetMapping("/{id}")
    public Forum getById(@PathVariable Long id) {
        return forumService.getById(id);
    }

    @PostMapping
    public ResponseEntity<Forum> create(@RequestBody Forum payload) {
        Forum created = forumService.create(payload);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping("/{id}")
    public Forum update(@PathVariable Long id, @RequestBody Forum payload) {
        return forumService.update(id, payload);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        forumService.delete(id);
        return ResponseEntity.noContent().build();
    }
}

