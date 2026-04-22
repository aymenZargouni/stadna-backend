package tn.stadna.project.handler;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import tn.stadna.project.services.MessageService;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Logger;

@Component
@RequiredArgsConstructor
public class ChatWebSocketHandler extends TextWebSocketHandler {

    private final MessageService messageService;
    private final ObjectMapper objectMapper = new ObjectMapper().registerModule(new com.fasterxml.jackson.datatype.jsr310.JavaTimeModule());
    private static final Logger logger = Logger.getLogger(ChatWebSocketHandler.class.getName());
    
    // Store sessions by teamId and matchId for broadcasting
    private final Map<Long, Map<String, WebSocketSession>> teamSessions = new ConcurrentHashMap<>();
    private final Map<Long, Map<String, WebSocketSession>> matchSessions = new ConcurrentHashMap<>();
    private final Map<Long, Map<String, WebSocketSession>> userSessions = new ConcurrentHashMap<>(); // userId -> (sessionId -> session)
    private final Map<String, WebSocketSession> allSessions = new ConcurrentHashMap<>();

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        logger.info("WebSocket connection established: " + session.getId());
        allSessions.put(session.getId(), session);
        
        // Extract userId from query parameter
        String query = session.getUri().getQuery();
        if (query != null && query.contains("userId=")) {
            try {
                Long userId = Long.parseLong(query.split("userId=")[1].split("&")[0]);
                userSessions.computeIfAbsent(userId, k -> new ConcurrentHashMap<>()).put(session.getId(), session);
                logger.info("Session " + session.getId() + " mapped to user " + userId);
            } catch (Exception e) {
                logger.warning("Could not extract userId from connection: " + e.getMessage());
            }
        }
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        try {
            String payload = message.getPayload();
            ChatMessage chatMessage = objectMapper.readValue(payload, ChatMessage.class);
            
            logger.info("Received message: " + chatMessage.getType() + " for " + chatMessage.getTargetType() + " " + chatMessage.getTargetId());
            
            switch (chatMessage.getType()) {
                case "team_text":
                    handleTeamTextMessage(session, chatMessage);
                    break;
                case "team_audio":
                    handleTeamAudioMessage(session, chatMessage);
                    break;
                case "match_text":
                    handleMatchTextMessage(session, chatMessage);
                    break;
                case "match_audio":
                    handleMatchAudioMessage(session, chatMessage);
                    break;
                case "subscribe_team":
                    subscribeToTeam(session, chatMessage.getTargetId());
                    break;
                case "subscribe_match":
                    subscribeToMatch(session, chatMessage.getTargetId());
                    break;
                case "unsubscribe_team":
                    unsubscribeFromTeam(session, chatMessage.getTargetId());
                    break;
                case "unsubscribe_match":
                    unsubscribeFromMatch(session, chatMessage.getTargetId());
                    break;
                default:
                    sendMessage(session, new ChatMessage("error", null, null, "Unknown message type: " + chatMessage.getType(), null, null, null));
            }
        } catch (Exception e) {
            logger.severe("Error handling message: " + e.getMessage());
            sendMessage(session, new ChatMessage("error", null, null, "Error processing message: " + e.getMessage(), null, null, null));
        }
    }

    private void handleTeamTextMessage(WebSocketSession session, ChatMessage chatMessage) {
        try {
            var savedMessage = messageService.sendTeamMessage(chatMessage.getSenderId(), chatMessage.getTargetId(), chatMessage.getContent());
            broadcastToTeam(chatMessage.getTargetId(), convertToChatMessage(savedMessage));
        } catch (Exception e) {
            sendMessage(session, new ChatMessage("error", null, null, "Failed to send team message: " + e.getMessage(), null, null, null));
        }
    }

    private void handleTeamAudioMessage(WebSocketSession session, ChatMessage chatMessage) {
        try {
            var savedMessage = messageService.sendTeamAudioMessage(chatMessage.getSenderId(), chatMessage.getTargetId(), chatMessage.getAudioUrl());
            broadcastToTeam(chatMessage.getTargetId(), convertToChatMessage(savedMessage));
        } catch (Exception e) {
            sendMessage(session, new ChatMessage("error", null, null, "Failed to send team audio message: " + e.getMessage(), null, null, null));
        }
    }

    private void handleMatchTextMessage(WebSocketSession session, ChatMessage chatMessage) {
        try {
            var savedMessage = messageService.sendMatchMessage(chatMessage.getSenderId(), chatMessage.getTargetId(), chatMessage.getContent());
            broadcastToMatch(chatMessage.getTargetId(), convertToChatMessage(savedMessage));
        } catch (Exception e) {
            sendMessage(session, new ChatMessage("error", null, null, "Failed to send match message: " + e.getMessage(), null, null, null));
        }
    }

    private void handleMatchAudioMessage(WebSocketSession session, ChatMessage chatMessage) {
        try {
            var savedMessage = messageService.sendMatchAudioMessage(chatMessage.getSenderId(), chatMessage.getTargetId(), chatMessage.getAudioUrl());
            broadcastToMatch(chatMessage.getTargetId(), convertToChatMessage(savedMessage));
        } catch (Exception e) {
            sendMessage(session, new ChatMessage("error", null, null, "Failed to send match audio message: " + e.getMessage(), null, null, null));
        }
    }

    private void subscribeToTeam(WebSocketSession session, Long teamId) {
        teamSessions.computeIfAbsent(teamId, k -> new ConcurrentHashMap<>()).put(session.getId(), session);
        logger.info("Session " + session.getId() + " subscribed to team " + teamId);
    }

    private void subscribeToMatch(WebSocketSession session, Long matchId) {
        matchSessions.computeIfAbsent(matchId, k -> new ConcurrentHashMap<>()).put(session.getId(), session);
        logger.info("Session " + session.getId() + " subscribed to match " + matchId);
    }

    private void unsubscribeFromTeam(WebSocketSession session, Long teamId) {
        Map<String, WebSocketSession> sessions = teamSessions.get(teamId);
        if (sessions != null) {
            sessions.remove(session.getId());
            if (sessions.isEmpty()) {
                teamSessions.remove(teamId);
            }
        }
        logger.info("Session " + session.getId() + " unsubscribed from team " + teamId);
    }

    private void unsubscribeFromMatch(WebSocketSession session, Long matchId) {
        Map<String, WebSocketSession> sessions = matchSessions.get(matchId);
        if (sessions != null) {
            sessions.remove(session.getId());
            if (sessions.isEmpty()) {
                matchSessions.remove(matchId);
            }
        }
        logger.info("Session " + session.getId() + " unsubscribed from match " + matchId);
    }

    private void broadcastToTeam(Long teamId, ChatMessage message) {
        Map<String, WebSocketSession> sessions = teamSessions.get(teamId);
        if (sessions != null) {
            sessions.values().forEach(session -> {
                try {
                    sendMessage(session, message);
                } catch (Exception e) {
                    logger.severe("Error broadcasting to team " + teamId + ": " + e.getMessage());
                }
            });
        }
    }

    private void broadcastToMatch(Long matchId, ChatMessage message) {
        Map<String, WebSocketSession> sessions = matchSessions.get(matchId);
        if (sessions != null) {
            sessions.values().forEach(session -> {
                try {
                    sendMessage(session, message);
                } catch (Exception e) {
                    logger.severe("Error broadcasting to match " + matchId + ": " + e.getMessage());
                }
            });
        }
    }

    private void sendMessage(WebSocketSession session, ChatMessage message) {
        try {
            if (session.isOpen()) {
                session.sendMessage(new TextMessage(objectMapper.writeValueAsString(message)));
            }
        } catch (Exception e) {
            logger.severe("Error sending message to session " + session.getId() + ": " + e.getMessage());
        }
    }

    private ChatMessage convertToChatMessage(tn.stadna.project.entities.Message message) {
        return new ChatMessage(
            message.getMessageType().name().toLowerCase(),
            message.getTeam() != null ? message.getTeam().getId() : null,
            message.getMatch() != null ? message.getMatch().getId() : null,
            message.getContent(),
            message.getAudioUrl(),
            message.getSender() != null ? message.getSender().getId() : null,
            message.getSender() != null ? message.getSender().getUsername() : null
        );
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) throws Exception {
        logger.info("WebSocket connection closed: " + session.getId());
        allSessions.remove(session.getId());
        
        // Remove from all team and match subscriptions
        teamSessions.values().forEach(sessions -> sessions.remove(session.getId()));
        matchSessions.values().forEach(sessions -> sessions.remove(session.getId()));
        userSessions.values().forEach(sessions -> sessions.remove(session.getId()));
    }

    // Public method for sending system messages
    public void sendTeamSystemMessage(Long teamId, String content) {
        try {
            var savedMessage = messageService.sendTeamSystemMessage(teamId, content);
            broadcastToTeam(teamId, convertToChatMessage(savedMessage));
        } catch (Exception e) {
            logger.severe("Error sending team system message: " + e.getMessage());
        }
    }

    public void sendMatchSystemMessage(Long matchId, String content) {
        try {
            var savedMessage = messageService.sendMatchSystemMessage(matchId, content);
            broadcastToMatch(matchId, convertToChatMessage(savedMessage));
        } catch (Exception e) {
            logger.severe("Error sending match system message: " + e.getMessage());
        }
    }

    // Push real-time notification to a specific user
    public void sendMatchNotification(Long userId, Object notification) {
        Map<String, WebSocketSession> sessions = userSessions.get(userId);
        if (sessions != null) {
            String payload;
            try {
                // Wrap in a standard message format if needed, or just send raw
                Map<String, Object> message = new java.util.HashMap<>();
                message.put("type", "notification");
                message.put("content", notification);
                payload = objectMapper.writeValueAsString(message);
                
                sessions.values().forEach(session -> {
                    try {
                        if (session.isOpen()) {
                            session.sendMessage(new TextMessage(payload));
                        }
                    } catch (Exception e) {
                        logger.warning("Error sending notification to session " + session.getId());
                    }
                });
            } catch (Exception e) {
                logger.severe("Error serializing notification: " + e.getMessage());
            }
        }
    }

    // ChatMessage DTO
    public static class ChatMessage {
        private String type;
        private Long targetType; // teamId or matchId
        private Long targetId;  // teamId or matchId
        private String content;
        private String audioUrl;
        private Long senderId;
        private String senderUsername;

        public ChatMessage() {}

        public ChatMessage(String type, Long targetType, Long targetId, String content, String audioUrl, Long senderId, String senderUsername) {
            this.type = type;
            this.targetType = targetType;
            this.targetId = targetId;
            this.content = content;
            this.audioUrl = audioUrl;
            this.senderId = senderId;
            this.senderUsername = senderUsername;
        }

        // Getters and setters
        public String getType() { return type; }
        public void setType(String type) { this.type = type; }

        public Long getTargetType() { return targetType; }
        public void setTargetType(Long targetType) { this.targetType = targetType; }

        public Long getTargetId() { return targetId; }
        public void setTargetId(Long targetId) { this.targetId = targetId; }

        public String getContent() { return content; }
        public void setContent(String content) { this.content = content; }

        public String getAudioUrl() { return audioUrl; }
        public void setAudioUrl(String audioUrl) { this.audioUrl = audioUrl; }

        public Long getSenderId() { return senderId; }
        public void setSenderId(Long senderId) { this.senderId = senderId; }

        public String getSenderUsername() { return senderUsername; }
        public void setSenderUsername(String senderUsername) { this.senderUsername = senderUsername; }
    }
}
