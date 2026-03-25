package tn.stadna.project.services.userServices;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import tn.stadna.project.entities.Forum;
import tn.stadna.project.entities.User;
import tn.stadna.project.repository.ForumRepository;
import tn.stadna.project.repository.UserRepository;

import java.util.List;

@Service
public class ForumService {

    private final ForumRepository forumRepository;
    private final UserRepository userRepository;

    public ForumService(ForumRepository forumRepository, UserRepository userRepository) {
        this.forumRepository = forumRepository;
        this.userRepository = userRepository;
    }

    public List<Forum> getAll() {
        return forumRepository.findAll();
    }

    public Forum getById(Long id) {
        return forumRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Forum not found"));
    }

    public Forum create(Forum payload) {
        validateForCreateOrUpdate(payload, true);

        User author = userRepository.findById(payload.getAuthorId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "authorId must reference an existing user"));

        payload.setAuthor(author);
        payload.setAuthorId(author.getId());

        return forumRepository.save(payload);
    }

    public Forum update(Long id, Forum payload) {
        validateForCreateOrUpdate(payload, false);

        Forum existing = getById(id);

        User author = userRepository.findById(payload.getAuthorId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "authorId must reference an existing user"));

        existing.setTitle(payload.getTitle());
        existing.setContent(payload.getContent());
        existing.setAuthorId(author.getId());
        existing.setAuthor(author);

        return forumRepository.save(existing);
    }

    public void delete(Long id) {
        if (!forumRepository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Forum not found");
        }
        forumRepository.deleteById(id);
    }

    private void validateForCreateOrUpdate(Forum forum, boolean isCreate) {
        if (forum == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Request body is required");
        }
        if (forum.getTitle() == null || forum.getTitle().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "title is required");
        }
        if (forum.getContent() == null || forum.getContent().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "content is required");
        }
        if (forum.getAuthorId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "authorId is required");
        }

        if (isCreate && forum.getId() != null) {
            // Id is generated; ignore client-supplied id to prevent accidental updates.
            forum.setId(null);
        }
    }
}

