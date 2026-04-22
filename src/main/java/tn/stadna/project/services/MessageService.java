package tn.stadna.project.services;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.stadna.project.entities.Message;
import tn.stadna.project.entities.Message.MessageType;
import tn.stadna.project.entities.User;
import tn.stadna.project.entities.Team;
import tn.stadna.project.entities.Match;
import tn.stadna.project.entities.MatchNotificationType;
import tn.stadna.project.repository.MessageRepository;
import tn.stadna.project.repository.UserRepository;
import tn.stadna.project.repository.TeamRepository;
import tn.stadna.project.repository.MatchRepository;
import tn.stadna.project.repository.TeamMemberRepository;
import tn.stadna.project.repository.MatchParticipantRepository;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class MessageService {
    
    private final MessageRepository messageRepository;
    private final UserRepository userRepository;
    private final TeamRepository teamRepository;
    private final MatchRepository matchRepository;
    private final TeamMemberRepository teamMemberRepository;
    private final MatchParticipantRepository matchParticipantRepository;
    private final MatchNotificationService matchNotificationService;
    
    // Send text message to team
    @Transactional
    public Message sendTeamMessage(Long senderId, Long teamId, String content) {
        User sender = userRepository.findById(senderId)
                .orElseThrow(() -> new RuntimeException("Sender not found"));
        
        Team team = teamRepository.findById(teamId)
                .orElseThrow(() -> new RuntimeException("Team not found"));
        
        Message message = new Message();
        message.setSender(sender);
        message.setTeam(team);
        message.setMessageType(MessageType.TEXT);
        message.setContent(content);
        
        Message saved = messageRepository.save(message);

        // Explicitly hydrate sender for real-time broadcast
        if (saved.getSender() != null) {
            String username = saved.getSender().getUsername();
            System.out.println("[MessageService] Sending team message from: " + username);
        }

        // Notify team members
        teamMemberRepository.findByTeamId(teamId).forEach(member -> {
            if (!member.getUser().getId().equals(senderId)) {
                matchNotificationService.createMatchNotification(
                    member.getUser().getId(),
                    "New message in team " + team.getName() + ": " + content,
                    MatchNotificationType.CHAT_MESSAGE,
                    teamId
                );
            }
        });

        return saved;
    }
    
    // Send audio message to team
    @Transactional
    public Message sendTeamAudioMessage(Long senderId, Long teamId, String audioUrl) {
        User sender = userRepository.findById(senderId)
                .orElseThrow(() -> new RuntimeException("Sender not found"));
        
        Team team = teamRepository.findById(teamId)
                .orElseThrow(() -> new RuntimeException("Team not found"));
        
        Message message = new Message();
        message.setSender(sender);
        message.setTeam(team);
        message.setMessageType(MessageType.AUDIO);
        message.setAudioUrl(audioUrl);
        
        Message saved = messageRepository.save(message);

        // Notify team members
        teamMemberRepository.findByTeamId(teamId).forEach(member -> {
            if (!member.getUser().getId().equals(senderId)) {
                matchNotificationService.createMatchNotification(
                    member.getUser().getId(),
                    "New audio message in team " + team.getName(),
                    MatchNotificationType.CHAT_MESSAGE,
                    teamId
                );
            }
        });

        return saved;
    }
    
    // Send text message to match
    @Transactional
    public Message sendMatchMessage(Long senderId, Long matchId, String content) {
        User sender = userRepository.findById(senderId)
                .orElseThrow(() -> new RuntimeException("Sender not found"));
        
        Match match = matchRepository.findById(matchId)
                .orElseThrow(() -> new RuntimeException("Match not found"));
        
        Message message = new Message();
        message.setSender(sender);
        message.setMatch(match);
        message.setMessageType(MessageType.TEXT);
        message.setContent(content);
        
        Message saved = messageRepository.save(message);

        // Explicitly hydrate sender for real-time broadcast
        if (saved.getSender() != null) {
            String username = saved.getSender().getUsername();
            System.out.println("[MessageService] Sending match message from: " + username);
        }

        // Notify match participants
        matchParticipantRepository.findByMatchId(matchId).forEach(participant -> {
            if (!participant.getUser().getId().equals(senderId)) {
                matchNotificationService.createMatchNotification(
                    participant.getUser().getId(),
                    "New message in match chat: " + content,
                    MatchNotificationType.CHAT_MESSAGE,
                    matchId
                );
            }
        });

        return saved;
    }
    
    // Send audio message to match
    @Transactional
    public Message sendMatchAudioMessage(Long senderId, Long matchId, String audioUrl) {
        User sender = userRepository.findById(senderId)
                .orElseThrow(() -> new RuntimeException("Sender not found"));
        
        Match match = matchRepository.findById(matchId)
                .orElseThrow(() -> new RuntimeException("Match not found"));
        
        Message message = new Message();
        message.setSender(sender);
        message.setMatch(match);
        message.setMessageType(MessageType.AUDIO);
        message.setAudioUrl(audioUrl);
        
        Message saved = messageRepository.save(message);

        // Explicitly hydrate sender for real-time broadcast
        if (saved.getSender() != null) {
            String username = saved.getSender().getUsername();
            System.out.println("[MessageService] Sending match audio from: " + username);
        }

        // Notify match participants
        matchParticipantRepository.findByMatchId(matchId).forEach(participant -> {
            if (!participant.getUser().getId().equals(senderId)) {
                matchNotificationService.createMatchNotification(
                    participant.getUser().getId(),
                    "New audio message in match chat",
                    MatchNotificationType.CHAT_MESSAGE,
                    matchId
                );
            }
        });

        return saved;
    }
    
    // Send system message to team
    @Transactional
    public Message sendTeamSystemMessage(Long teamId, String content) {
        Team team = teamRepository.findById(teamId)
                .orElseThrow(() -> new RuntimeException("Team not found"));
        
        // Create a system user or use a default user for system messages
        User systemUser = userRepository.findById(1L)
                .orElseThrow(() -> new RuntimeException("System user not found"));
        
        Message message = new Message();
        message.setSender(systemUser);
        message.setTeam(team);
        message.setMessageType(MessageType.SYSTEM);
        message.setContent(content);
        
        return messageRepository.save(message);
    }
    
    // Send system message to match
    @Transactional
    public Message sendMatchSystemMessage(Long matchId, String content) {
        Match match = matchRepository.findById(matchId)
                .orElseThrow(() -> new RuntimeException("Match not found"));
        
        // Create a system user or use a default user for system messages
        User systemUser = userRepository.findById(1L)
                .orElseThrow(() -> new RuntimeException("System user not found"));
        
        Message message = new Message();
        message.setSender(systemUser);
        message.setMatch(match);
        message.setMessageType(MessageType.SYSTEM);
        message.setContent(content);
        
        return messageRepository.save(message);
    }
    
    // Get team chat history
    public List<Message> getTeamChatHistory(Long teamId) {
        return messageRepository.findByTeamIdOrderByTimestampAsc(teamId);
    }
    
    // Get match chat history
    public List<Message> getMatchChatHistory(Long matchId) {
        return messageRepository.findByMatchIdOrderByTimestampAsc(matchId);
    }
    
    // Get unread messages count for user in team
    public Long getUnreadTeamMessagesCount(Long teamId, Long userId) {
        return messageRepository.countUnreadMessagesByTeamIdAndUserId(teamId, userId);
    }
    
    // Get unread messages count for user in match
    public Long getUnreadMatchMessagesCount(Long matchId, Long userId) {
        return messageRepository.countUnreadMessagesByMatchIdAndUserId(matchId, userId);
    }
    
    // Mark messages as read for user in team
    @Transactional
    public void markTeamMessagesAsRead(Long teamId, Long userId) {
        List<Message> unreadMessages = messageRepository.findByTeamIdOrderByTimestampAsc(teamId);
        unreadMessages.stream()
                .filter(m -> !m.getIsRead() && !m.getSender().getId().equals(userId))
                .forEach(m -> m.setIsRead(true));
        messageRepository.saveAll(unreadMessages);
    }
    
    // Mark messages as read for user in match
    @Transactional
    public void markMatchMessagesAsRead(Long matchId, Long userId) {
        List<Message> unreadMessages = messageRepository.findByMatchIdOrderByTimestampAsc(matchId);
        unreadMessages.stream()
                .filter(m -> !m.getIsRead() && !m.getSender().getId().equals(userId))
                .forEach(m -> m.setIsRead(true));
        messageRepository.saveAll(unreadMessages);
    }
}
