package tn.stadna.project.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tn.stadna.project.entities.Message;
import tn.stadna.project.entities.Message.MessageType;

import java.time.LocalDateTime;
import java.util.List;

public interface MessageRepository extends JpaRepository<Message, Long> {
    
    // Get messages for a specific team
    @Query("SELECT m FROM Message m WHERE m.team.id = :teamId ORDER BY m.timestamp ASC")
    List<Message> findByTeamIdOrderByTimestampAsc(@Param("teamId") Long teamId);
    
    // Get messages for a specific match
    @Query("SELECT m FROM Message m WHERE m.match.id = :matchId ORDER BY m.timestamp ASC")
    List<Message> findByMatchIdOrderByTimestampAsc(@Param("matchId") Long matchId);
    
    // Get messages for a team after a specific timestamp (for WebSocket updates)
    @Query("SELECT m FROM Message m WHERE m.team.id = :teamId AND m.timestamp > :timestamp ORDER BY m.timestamp ASC")
    List<Message> findByTeamIdAndTimestampAfter(@Param("teamId") Long teamId, @Param("timestamp") LocalDateTime timestamp);
    
    // Get messages for a match after a specific timestamp (for WebSocket updates)
    @Query("SELECT m FROM Message m WHERE m.match.id = :matchId AND m.timestamp > :timestamp ORDER BY m.timestamp ASC")
    List<Message> findByMatchIdAndTimestampAfter(@Param("matchId") Long matchId, @Param("timestamp") LocalDateTime timestamp);
    
    // Get unread messages count for a user in a team
    @Query("SELECT COUNT(m) FROM Message m WHERE m.team.id = :teamId AND m.isRead = false AND m.sender.id != :userId")
    Long countUnreadMessagesByTeamIdAndUserId(@Param("teamId") Long teamId, @Param("userId") Long userId);
    
    // Get unread messages count for a user in a match
    @Query("SELECT COUNT(m) FROM Message m WHERE m.match.id = :matchId AND m.isRead = false AND m.sender.id != :userId")
    Long countUnreadMessagesByMatchIdAndUserId(@Param("matchId") Long matchId, @Param("userId") Long userId);
    
    // Get system messages for a match
    @Query("SELECT m FROM Message m WHERE m.match.id = :matchId AND m.messageType = :messageType ORDER BY m.timestamp ASC")
    List<Message> findByMatchIdAndMessageTypeOrderByTimestampAsc(@Param("matchId") Long matchId, @Param("messageType") MessageType messageType);
    
    // Get system messages for a team
    @Query("SELECT m FROM Message m WHERE m.team.id = :teamId AND m.messageType = :messageType ORDER BY m.timestamp ASC")
    List<Message> findByTeamIdAndMessageTypeOrderByTimestampAsc(@Param("teamId") Long teamId, @Param("messageType") MessageType messageType);
}
