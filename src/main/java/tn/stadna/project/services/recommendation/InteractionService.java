package tn.stadna.project.services.recommendation;

import org.springframework.stereotype.Service;
import tn.stadna.project.entities.UserMatchInteraction;
import tn.stadna.project.entities.UserMatchInteraction.MatchAction;
import tn.stadna.project.entities.User;
import tn.stadna.project.entities.Match;
import tn.stadna.project.repository.UserMatchInteractionRepository;
import tn.stadna.project.repository.UserRepository;
import tn.stadna.project.repository.MatchRepository;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class InteractionService {

    private final UserMatchInteractionRepository repository;
    private final UserRepository userRepository;
    private final MatchRepository matchRepository;

    public void logInteraction(Long userId, Long matchId, MatchAction action) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));
        Match match = matchRepository.findById(matchId)
                .orElseThrow(() -> new RuntimeException("Match not found"));

        UserMatchInteraction interaction = UserMatchInteraction.builder()
                .user(user)
                .match(match)
                .action(action)
                .build();

        repository.save(interaction);
    }
}
