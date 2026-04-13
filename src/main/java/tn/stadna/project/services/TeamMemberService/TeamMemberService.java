package tn.stadna.project.services.TeamMemberService;


import jakarta.transaction.Transactional;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.server.ResponseStatusException;
import tn.stadna.project.entities.TeamMember;
import tn.stadna.project.repository.TeamMemberRepository;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class TeamMemberService {

    private final TeamMemberRepository repo;

    public TeamMemberService(TeamMemberRepository repo) {
        this.repo = repo;
    }

    public List<TeamMember> getAll() {
        return repo.findAll();
    }

    public TeamMember getById(Long id) {
        return repo.findById(id)
                .orElseThrow(() ->
                        new ResponseStatusException(HttpStatus.NOT_FOUND, "TeamMember not found"));
    }
    public List<TeamMember> getByTeamId(Long teamId) {
        return repo.findAllByTeamIdAndIsActiveTrue(teamId); // ← changer ici
    }
    public TeamMember create(TeamMember member){
        if (repo.existsByUserIdAndTeamIdNot(member.getUserId(), member.getTeamId())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "User already belongs to another team"
            );
        }

        return repo.save(member);
    }

    public TeamMember update(Long id, TeamMember data) {

        TeamMember existing = getById(id);

        if (data.getUserId() != null) {

            if (repo.existsByUserIdAndTeamIdNot(data.getUserId(), existing.getTeamId())) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "User already in another team"
                );
            }

            existing.setUserId(data.getUserId());
        }

        if (data.getPosition() != null)
            existing.setPosition(data.getPosition());

        return repo.save(existing);
    }

    public void delete(Long id) {
        repo.deleteById(id);
    }
    public TeamMember requestJoin(TeamMember member) {

        if (repo.existsByUserIdAndIsActiveTrue(member.getUserId())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "User already in a team"
            );
        }

        if (repo.existsByUserIdAndTeamId(member.getUserId(), member.getTeamId())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Already requested to join this team"
            );
        }

        long count = repo.countByTeamIdAndIsActiveTrue(member.getTeamId());
        if (count >= 7) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Team is full"
            );
        }

        // forcer les valeurs obligatoires côté serveur
        member.setIsActive(false);
        member.setPrice(5.0);

        return repo.save(member);
    }

    @Transactional // IMPORTANT
    public TeamMember accept(Long id) {
        TeamMember member = getById(id);

        // Vérifier que l'équipe n'est pas pleine
        long count = repo.countByTeamIdAndIsActiveTrue(member.getTeamId());
        if (count >= 7) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Team is full"
            );
        }

        // Activer ce membre
        member.setIsActive(true);
        TeamMember saved = repo.save(member);

        // Supprimer TOUTES ses autres demandes en attente dans d'autres équipes
        repo.deleteByUserIdAndIsActiveFalse(member.getUserId());

        return saved;
    }

    public void reject(Long id) {
        repo.deleteById(id); // supprimer la demande
    }

    public List<TeamMember> getPending(Long teamId) {
        return repo.findByTeamIdAndIsActiveFalse(teamId);
    }


    public Map<String, Object> getMyStatus(Long userId) {
        Map<String, Object> status = new HashMap<>();

        Optional<TeamMember> active = repo.findByUserIdAndIsActiveTrue(userId);
        if (active.isPresent()) {
            status.put("status", "ACCEPTED");
            status.put("teamId", active.get().getTeamId());
            status.put("teamName", active.get().getTeam().getName());
            return status;
        }

        List<TeamMember> pending = repo.findByUserIdAndIsActiveFalse(userId);
        if (!pending.isEmpty()) {
            status.put("status", "PENDING");
            status.put("count", pending.size());
            return status;
        }

        status.put("status", "NONE");
        return status;
    }
}