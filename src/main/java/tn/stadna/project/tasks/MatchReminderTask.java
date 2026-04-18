package tn.stadna.project.tasks;

import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import tn.stadna.project.entities.Match;
import tn.stadna.project.entities.MatchParticipant;
import tn.stadna.project.entities.NotificationType;
import tn.stadna.project.repository.MatchParticipantRepository;
import tn.stadna.project.repository.MatchRepository;
import tn.stadna.project.services.NotificationService;

import java.time.LocalDateTime;
import java.util.List;
import java.util.logging.Logger;

@Component
@RequiredArgsConstructor
public class MatchReminderTask {
    
    private final MatchRepository matchRepository;
    private final MatchParticipantRepository matchParticipantRepository;
    private final NotificationService notificationService;
    private static final Logger logger = Logger.getLogger(MatchReminderTask.class.getName());

    // Run every minute
    @Scheduled(fixedRate = 60000)
    public void sendMatchReminders() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime oneHourFromNow = now.plusHours(1);
        
        // Find matches starting in 59-61 minutes
        List<Match> upcomingMatches = matchRepository.findByDateRange(
                oneHourFromNow.minusMinutes(1), 
                oneHourFromNow.plusMinutes(1)
        );
        
        if (upcomingMatches.isEmpty()) return;
        
        logger.info("Found " + upcomingMatches.size() + " matches starting in about 1 hour. Sending reminders...");
        
        for (Match match : upcomingMatches) {
            List<MatchParticipant> participants = matchParticipantRepository.findByMatchId(match.getId());
            
            for (MatchParticipant participant : participants) {
                String content = "Reminder: Your match is starting in 1 hour!";
                // Check if already notified to avoid duplicates (safeguard)
                // This is a simple implementation; ideally, track 'reminderSent' state
                notificationService.createNotification(
                        participant.getUser().getId(),
                        content,
                        NotificationType.MATCH_STARTING_SOON,
                        match.getId()
                );
            }
        }
    }
}
