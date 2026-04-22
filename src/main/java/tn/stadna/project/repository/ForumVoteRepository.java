package tn.stadna.project.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.stadna.project.entities.ForumVote;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ForumVoteRepository extends JpaRepository<ForumVote, Long> {

    Optional<ForumVote> findByForum_IdAndUser_Id(Long forumId, Long userId);

    List<ForumVote> findByUser_IdAndForum_IdIn(Long userId, Collection<Long> forumIds);
}
