package tn.stadna.project.services.TeamMemberService;

import jakarta.transaction.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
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

    public List<TeamMember> getAll() { return repo.findAll(); }

    public TeamMember getById(Long id) {
        return repo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "TeamMember not found"));
    }

    public List<TeamMember> getByTeamId(Long teamId) {
        // Retourner uniquement les membres actifs (pas les pending)
        return repo.findAllByTeamIdAndIsActiveTrue(teamId);
    }

    // ─────────────────────────────────────────────────────────────────
    //  CREATE —
    // ─────────────────────────────────────────────────────────────────
    public TeamMember create(TeamMember member) {

        // 1. Déjà dans cette même équipe (actif ou pending) ?
        if (repo.existsByUserIdAndTeamId(member.getUserId(), member.getTeamId())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "User is already a member (or has a pending request) in this team");
        }

        // 2. Déjà actif dans une autre équipe ?
        if (Boolean.TRUE.equals(member.getIsActive())
                && repo.existsByUserIdAndIsActiveTrue(member.getUserId())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "User is already an active member of another team");
        }

        // 3. Forcer les valeurs
        if (member.getIsActive() == null) member.setIsActive(true);
        member.setPrice(5.0);

        return repo.save(member);
    }

    public TeamMember update(Long id, TeamMember data) {
        TeamMember existing = getById(id);

        if (data.getUserId() != null) {
            // Vérifier conflit seulement avec UNE AUTRE équipe
            if (repo.existsByUserIdAndTeamIdNot(data.getUserId(), existing.getTeamId())) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "User already in another team");
            }
            existing.setUserId(data.getUserId());
        }

        if (data.getPosition() != null)
            existing.setPosition(data.getPosition());

        if (data.getIsActive() != null)
            existing.setIsActive(data.getIsActive());

        return repo.save(existing);
    }

    public void delete(Long id) { repo.deleteById(id); }

    // ─────────────────────────────────────────────────────────────────
    //  JOIN REQUEST —
    // ─────────────────────────────────────────────────────────────────
    public TeamMember requestJoin(TeamMember member) {

        // Déjà actif dans une équipe ?
        if (repo.existsByUserIdAndIsActiveTrue(member.getUserId())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "User already in a team");
        }

        // Déjà une demande pour cette équipe ?
        if (repo.existsByUserIdAndTeamId(member.getUserId(), member.getTeamId())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Already requested to join this team");
        }

        // Équipe pleine ?
        long count = repo.countByTeamIdAndIsActiveTrue(member.getTeamId());
        if (count >= 7) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Team is full");
        }

        // Forcer pending
        member.setIsActive(false);
        member.setPrice(5.0);

        return repo.save(member);
    }

    @Transactional
    public TeamMember accept(Long id) {
        TeamMember member = getById(id);

        long count = repo.countByTeamIdAndIsActiveTrue(member.getTeamId());
        if (count >= 7) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Team is full");
        }

        member.setIsActive(true);
        TeamMember saved = repo.save(member);

        // Supprimer toutes ses autres demandes pending dans d'autres équipes
        repo.deleteByUserIdAndIsActiveFalse(member.getUserId());

        return saved;
    }

    public void reject(Long id) { repo.deleteById(id); }

    public List<TeamMember> getPending(Long teamId) {
        return repo.findByTeamIdAndIsActiveFalse(teamId);
    }

    public Map<String, Object> getMyStatus(Long userId) {
        Map<String, Object> status = new HashMap<>();

        Optional<TeamMember> active = repo.findByUserIdAndIsActiveTrue(userId);
        if (active.isPresent()) {
            status.put("status",   "ACCEPTED");
            status.put("teamId",   active.get().getTeamId());
            status.put("teamName", active.get().getTeam().getName());
            return status;
        }

        List<TeamMember> pending = repo.findByUserIdAndIsActiveFalse(userId);
        if (!pending.isEmpty()) {
            status.put("status", "PENDING");
            status.put("count",  pending.size());
            return status;
        }

        status.put("status", "NONE");
        return status;
    }
}