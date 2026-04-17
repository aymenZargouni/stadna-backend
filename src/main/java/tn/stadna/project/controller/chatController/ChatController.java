package tn.stadna.project.controller.chatController;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import tn.stadna.project.entities.Message;
import tn.stadna.project.services.MessageService;

import java.io.File;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/chat")
@RequiredArgsConstructor
public class ChatController {
    
    private final MessageService messageService;
    
    // Get team chat history
    @GetMapping("/team/{teamId}/history")
    public ResponseEntity<List<Message>> getTeamChatHistory(@PathVariable Long teamId) {
        List<Message> messages = messageService.getTeamChatHistory(teamId);
        return ResponseEntity.ok(messages);
    }
    
    // Get match chat history
    @GetMapping("/match/{matchId}/history")
    public ResponseEntity<List<Message>> getMatchChatHistory(@PathVariable Long matchId) {
        List<Message> messages = messageService.getMatchChatHistory(matchId);
        return ResponseEntity.ok(messages);
    }
    
    // Get unread team messages count
    @GetMapping("/team/{teamId}/unread/{userId}")
    public ResponseEntity<Long> getUnreadTeamMessagesCount(
            @PathVariable Long teamId, 
            @PathVariable Long userId) {
        Long count = messageService.getUnreadTeamMessagesCount(teamId, userId);
        return ResponseEntity.ok(count);
    }
    
    // Get unread match messages count
    @GetMapping("/match/{matchId}/unread/{userId}")
    public ResponseEntity<Long> getUnreadMatchMessagesCount(
            @PathVariable Long matchId, 
            @PathVariable Long userId) {
        Long count = messageService.getUnreadMatchMessagesCount(matchId, userId);
        return ResponseEntity.ok(count);
    }
    
    // Mark team messages as read
    @PostMapping("/team/{teamId}/read/{userId}")
    public ResponseEntity<Void> markTeamMessagesAsRead(
            @PathVariable Long teamId, 
            @PathVariable Long userId) {
        messageService.markTeamMessagesAsRead(teamId, userId);
        return ResponseEntity.ok().build();
    }
    
    // Mark match messages as read
    @PostMapping("/match/{matchId}/read/{userId}")
    public ResponseEntity<Void> markMatchMessagesAsRead(
            @PathVariable Long matchId, 
            @PathVariable Long userId) {
        messageService.markMatchMessagesAsRead(matchId, userId);
        return ResponseEntity.ok().build();
    }
    
    // Send system message to team (for internal use)
    @PostMapping("/team/{teamId}/system")
    public ResponseEntity<Message> sendTeamSystemMessage(
            @PathVariable Long teamId,
            @RequestBody String content) {
        Message message = messageService.sendTeamSystemMessage(teamId, content);
        return ResponseEntity.ok(message);
    }
    
    // Send system message to match (for internal use)
    @PostMapping("/match/{matchId}/system")
    public ResponseEntity<Message> sendMatchSystemMessage(
            @PathVariable Long matchId,
            @RequestBody String content) {
        Message message = messageService.sendMatchSystemMessage(matchId, content);
        return ResponseEntity.ok(message);
    }
    
    @PostMapping("/upload-audio")
    public ResponseEntity<Map<String, String>> uploadAudio(@RequestParam("file") MultipartFile file) {
        try {
            // Generate unique filename
            String originalName = file.getOriginalFilename();
            String extension = originalName != null && originalName.contains(".") 
                ? originalName.substring(originalName.lastIndexOf(".")) 
                : ".webm";
            String fileName = UUID.randomUUID().toString() + extension;
            
            // Use absolute path for upload directory
            String uploadDir = System.getProperty("user.dir") + File.separator + "uploads" + File.separator + "audio";
            File uploadPath = new File(uploadDir);
            
            if (!uploadPath.exists()) {
                boolean created = uploadPath.mkdirs();
                System.out.println("Upload directory created: " + created + " at " + uploadPath.getAbsolutePath());
            }
            
            File dest = new File(uploadPath + File.separator + fileName);
            file.transferTo(dest);
            
            System.out.println("Audio file saved to: " + dest.getAbsolutePath());
            
            String audioUrl = "/uploads/audio/" + fileName;
            Map<String, String> response = new HashMap<>();
            response.put("audioUrl", audioUrl);
            
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            e.printStackTrace();
            Map<String, String> errorResponse = new HashMap<>();
            errorResponse.put("error", e.getMessage());
            return ResponseEntity.status(500).body(errorResponse);
        }
    }
}
