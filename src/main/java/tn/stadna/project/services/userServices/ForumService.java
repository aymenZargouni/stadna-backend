package tn.stadna.project.services.userServices;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import tn.stadna.project.entities.Forum;
import tn.stadna.project.entities.ForumVote;
import tn.stadna.project.entities.User;
import tn.stadna.project.entities.VoteType;
import tn.stadna.project.repository.ForumRepository;
import tn.stadna.project.repository.ForumVoteRepository;
import tn.stadna.project.repository.UserRepository;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class ForumService {

    private final ForumRepository forumRepository;
    private final UserRepository userRepository;
    private final ForumVoteRepository forumVoteRepository;
    private final ForumSentimentClient forumSentimentClient;

    public ForumService(
            ForumRepository forumRepository,
            UserRepository userRepository,
            ForumVoteRepository forumVoteRepository,
            ForumSentimentClient forumSentimentClient) {
        this.forumRepository = forumRepository;
        this.userRepository = userRepository;
        this.forumVoteRepository = forumVoteRepository;
        this.forumSentimentClient = forumSentimentClient;
    }

    public List<ForumResponse> getAll(Long currentUserId) {
        List<ForumResponse> roots = buildTree(forumRepository.findAll());
        flattenThreads(roots);
        sortRootThreads(roots);
        enrichUserVotes(roots, currentUserId);
        return roots;
    }

    public ForumResponse getById(Long id, Long currentUserId) {
        Forum forum = forumRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Forum not found"));
        return toResponseTree(forum, currentUserId);
    }

    public ForumResponse create(ForumWriteRequest payload, Long currentUserId) {
        validateForCreateOrUpdate(payload, true);

        User author = userRepository.findById(payload.getAuthorId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "authorId must reference an existing user"));

        Forum parent = resolveParent(payload.getParentId());
        ensureReplyParentIsThreadRoot(parent);
        Forum forum = new Forum();
        forum.setTitle(normalizeTitle(payload, parent));
        forum.setContent(payload.getContent().trim());
        forum.setParent(parent);
        forum.setParentId(parent != null ? parent.getId() : null);
        forum.setAuthor(author);
        forum.setAuthorId(author.getId());

        applySentimentIfAvailable(forum);

        return toResponseTree(forumRepository.save(forum), currentUserId);
    }

    public ForumResponse update(Long id, ForumWriteRequest payload, Long currentUserId) {
        validateForCreateOrUpdate(payload, false);

        Forum existing = getEntityById(id);
        User author = userRepository.findById(payload.getAuthorId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "authorId must reference an existing user"));
        Forum parent = resolveParent(payload.getParentId());
        ensureReplyParentIsThreadRoot(parent);

        if (parent != null && parent.getId().equals(existing.getId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A post cannot reply to itself");
        }

        existing.setTitle(normalizeTitle(payload, parent));
        existing.setContent(payload.getContent().trim());
        existing.setAuthorId(author.getId());
        existing.setAuthor(author);
        existing.setParent(parent);
        existing.setParentId(parent != null ? parent.getId() : null);

        applySentimentIfAvailable(existing);

        return toResponseTree(forumRepository.save(existing), currentUserId);
    }

    public void delete(Long id) {
        forumRepository.delete(getEntityById(id));
    }

    @Transactional
    public ForumVoteResult vote(long forumId, String username, String voteRaw) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found"));
        Forum forum = getEntityById(forumId);

        String action = voteRaw == null || voteRaw.isBlank()
                ? ""
                : voteRaw.trim().toUpperCase();
        Optional<ForumVote> existingOpt = forumVoteRepository.findByForum_IdAndUser_Id(forumId, user.getId());

        switch (action) {
            case "LIKE" -> applyVoteChange(forum, user, existingOpt, VoteType.LIKE);
            case "DISLIKE" -> applyVoteChange(forum, user, existingOpt, VoteType.DISLIKE);
            case "NONE" -> clearVote(forum, existingOpt);
            default -> throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "vote must be LIKE, DISLIKE, or NONE");
        }

        forum = forumRepository.save(forum);
        String userVoteStr = forumVoteRepository
                .findByForum_IdAndUser_Id(forumId, user.getId())
                .map(v -> v.getVoteType().name())
                .orElse(null);
        return new ForumVoteResult(forum.getId(), forum.getLikeCount(), forum.getDislikeCount(), userVoteStr);
    }

    private void applyVoteChange(
            Forum forum, User user, Optional<ForumVote> existingOpt, VoteType desired) {
        if (existingOpt.isEmpty()) {
            ForumVote nv = new ForumVote();
            nv.setForum(forum);
            nv.setUser(user);
            nv.setVoteType(desired);
            forumVoteRepository.save(nv);
            bumpCount(forum, desired, 1);
            return;
        }
        ForumVote ev = existingOpt.get();
        VoteType old = ev.getVoteType();
        if (old == desired) {
            return;
        }
        bumpCount(forum, old, -1);
        bumpCount(forum, desired, 1);
        ev.setVoteType(desired);
        forumVoteRepository.save(ev);
    }

    private void clearVote(Forum forum, Optional<ForumVote> existingOpt) {
        if (existingOpt.isEmpty()) {
            return;
        }
        ForumVote ev = existingOpt.get();
        bumpCount(forum, ev.getVoteType(), -1);
        forumVoteRepository.delete(ev);
    }

    private static void bumpCount(Forum forum, VoteType type, int delta) {
        if (type == VoteType.LIKE) {
            forum.setLikeCount(Math.max(0, forum.getLikeCount() + delta));
        } else {
            forum.setDislikeCount(Math.max(0, forum.getDislikeCount() + delta));
        }
    }

    private Forum getEntityById(Long id) {
        return forumRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Forum not found"));
    }

    private Forum resolveParent(Long parentId) {
        if (parentId == null) {
            return null;
        }
        return forumRepository.findById(parentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "parentId must reference an existing forum post"));
    }

    /**
     * Replies attach only to the thread root (one level). Nesting under another reply is not allowed.
     */
    private void ensureReplyParentIsThreadRoot(Forum parent) {
        if (parent == null) {
            return;
        }
        if (parent.getParentId() != null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Replies must be posted on the thread, not on another reply");
        }
    }

    private void validateForCreateOrUpdate(ForumWriteRequest forum, boolean isCreate) {
        if (forum == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Request body is required");
        }
        if (forum.getContent() == null || forum.getContent().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "content is required");
        }
        if (forum.getAuthorId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "authorId is required");
        }
        boolean isReply = forum.getParentId() != null;
        if (!isReply && (forum.getTitle() == null || forum.getTitle().isBlank())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "title is required for a thread");
        }
        if (forum.getTitle() != null && forum.getTitle().trim().length() > 150) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "title is too long");
        }
        if (!isCreate && forum.getParentId() == null && (forum.getTitle() == null || forum.getTitle().isBlank())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "title is required for a thread");
        }
    }

    private void applySentimentIfAvailable(Forum forum) {
        forumSentimentClient.analyze(buildSentimentText(forum)).ifPresent(r -> {
            if (r.mood() != null && !r.mood().isBlank()) {
                forum.setSentimentMood(r.mood().trim().toUpperCase(Locale.ROOT));
            }
            forum.setSentimentScore(r.confidence());
            forum.setSentimentRawLabel(r.rawLabel());
        });
    }

    private static String buildSentimentText(Forum forum) {
        StringBuilder sb = new StringBuilder();
        if (forum.getParentId() == null) {
            sb.append(forum.getTitle()).append("\n\n");
        } else {
            Forum p = forum.getParent();
            if (p != null && p.getTitle() != null && !p.getTitle().isBlank()) {
                sb.append(p.getTitle()).append("\n\n");
            }
        }
        sb.append(forum.getContent() != null ? forum.getContent() : "");
        return sb.toString();
    }

    private String normalizeTitle(ForumWriteRequest payload, Forum parent) {
        if (parent == null) {
            return payload.getTitle().trim();
        }
        String own = payload.getTitle() != null ? payload.getTitle().trim() : "";
        return !own.isBlank() ? own : parent.getTitle();
    }

    private List<ForumResponse> buildTree(List<Forum> forums) {
        Map<Long, ForumResponse> responses = forums.stream()
                .collect(Collectors.toMap(Forum::getId, this::toResponseShallow));

        List<ForumResponse> roots = new ArrayList<>();
        forums.stream()
                .sorted(Comparator.comparing(Forum::getCreatedAt))
                .forEach(forum -> {
                    ForumResponse current = responses.get(forum.getId());
                    if (forum.getParentId() == null) {
                        roots.add(current);
                        return;
                    }
                    ForumResponse parent = responses.get(forum.getParentId());
                    if (parent != null) {
                        parent.getReplies().add(current);
                    } else {
                        roots.add(current);
                    }
                });

        return roots;
    }

    private static void sortRootThreads(List<ForumResponse> roots) {
        roots.sort(Comparator
                .comparingInt(ForumResponse::getLikeCount).reversed()
                .thenComparing(ForumResponse::getCreatedAt, Comparator.reverseOrder()));
    }

    /**
     * Legacy data may have nested replies; API always exposes a single flat list under each thread root.
     */
    private void flattenThreads(List<ForumResponse> roots) {
        for (ForumResponse root : roots) {
            List<ForumResponse> flat = new ArrayList<>();
            collectRepliesDepthFirst(root.getReplies(), flat);
            flat.sort(Comparator
                    .comparingInt(ForumService::netScore).reversed()
                    .thenComparing(ForumResponse::getCreatedAt));
            for (ForumResponse r : flat) {
                r.setReplies(new ArrayList<>());
            }
            root.setReplies(flat);
        }
    }

    private static int netScore(ForumResponse r) {
        return r.getLikeCount() - r.getDislikeCount();
    }

    private void collectRepliesDepthFirst(List<ForumResponse> replies, List<ForumResponse> out) {
        for (ForumResponse r : replies) {
            out.add(r);
            collectRepliesDepthFirst(r.getReplies(), out);
        }
    }

    private ForumResponse toResponseTree(Forum forum, Long currentUserId) {
        List<ForumResponse> forest = buildTree(forumRepository.findAll());
        flattenThreads(forest);
        sortRootThreads(forest);

        ForumResponse result;
        if (forum.getParentId() == null) {
            result = forest.stream()
                    .filter(item -> item.getId().equals(forum.getId()))
                    .findFirst()
                    .orElseGet(() -> toResponseShallow(forum));
        } else {
            Forum root = forum;
            while (root.getParent() != null) {
                root = root.getParent();
            }
            final Long rootId = root.getId();

            result = forest.stream()
                    .filter(item -> item.getId().equals(rootId))
                    .findFirst()
                    .flatMap(thread -> flatten(thread).stream()
                            .filter(item -> item.getId().equals(forum.getId()))
                            .findFirst())
                    .orElseGet(() -> toResponseShallow(forum));
        }

        enrichUserVotes(List.of(result), currentUserId);
        return result;
    }

    private List<ForumResponse> flatten(ForumResponse forum) {
        List<ForumResponse> all = new ArrayList<>();
        all.add(forum);
        for (ForumResponse reply : forum.getReplies()) {
            all.addAll(flatten(reply));
        }
        return all;
    }

    private void enrichUserVotes(List<ForumResponse> roots, Long userId) {
        if (userId == null) {
            return;
        }
        List<Long> ids = new ArrayList<>();
        for (ForumResponse root : roots) {
            collectForumIdsInThread(root, ids);
        }
        if (ids.isEmpty()) {
            return;
        }
        List<ForumVote> votes = forumVoteRepository.findByUser_IdAndForum_IdIn(userId, ids);
        Map<Long, String> byForum = new HashMap<>();
        for (ForumVote v : votes) {
            byForum.put(v.getForum().getId(), v.getVoteType().name());
        }
        for (ForumResponse root : roots) {
            applyUserVoteMap(root, byForum);
        }
    }

    private static void collectForumIdsInThread(ForumResponse thread, List<Long> ids) {
        ids.add(thread.getId());
        for (ForumResponse r : thread.getReplies()) {
            ids.add(r.getId());
        }
    }

    private static void applyUserVoteMap(ForumResponse node, Map<Long, String> byForum) {
        node.setUserVote(byForum.get(node.getId()));
        for (ForumResponse r : node.getReplies()) {
            r.setUserVote(byForum.get(r.getId()));
        }
    }

    private ForumResponse toResponseShallow(Forum forum) {
        ForumResponse response = new ForumResponse();
        response.setId(forum.getId());
        response.setTitle(forum.getTitle());
        response.setContent(forum.getContent());
        response.setAuthorId(forum.getAuthorId());
        response.setAuthorUsername(forum.getAuthor() != null ? forum.getAuthor().getUsername() : null);
        if (forum.getAuthor() != null && forum.getAuthor().getRole() != null) {
            response.setAuthorRole(forum.getAuthor().getRole().name());
        }
        response.setParentId(forum.getParentId());
        if (forum.getParent() != null) {
            response.setReplyToAuthorId(forum.getParent().getAuthorId());
            response.setReplyToAuthorUsername(
                    forum.getParent().getAuthor() != null ? forum.getParent().getAuthor().getUsername() : null);
        }
        response.setCreatedAt(forum.getCreatedAt());
        response.setUpdatedAt(forum.getUpdatedAt());
        response.setLikeCount(forum.getLikeCount());
        response.setDislikeCount(forum.getDislikeCount());
        response.setSentimentMood(forum.getSentimentMood());
        response.setSentimentScore(forum.getSentimentScore());
        response.setSentimentRawLabel(forum.getSentimentRawLabel());
        return response;
    }
}
