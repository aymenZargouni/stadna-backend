package tn.stadna.project.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.stadna.project.entities.Forum;

public interface ForumRepository extends JpaRepository<Forum, Long> {
}

