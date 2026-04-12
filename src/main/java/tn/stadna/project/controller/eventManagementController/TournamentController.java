package tn.stadna.project.controller.eventManagementController;

import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.stadna.project.entities.Tournament;
import tn.stadna.project.services.eventServices.TournamentService;
import tn.stadna.project.services.eventServices.TournamentGeneratorService;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/tournaments")
@RequiredArgsConstructor
public class TournamentController {

    private final TournamentService tournamentService;
    private final TournamentGeneratorService tournamentGeneratorService;

    // Get all tournaments with optional filters
    @GetMapping
    public ResponseEntity<List<Tournament>> getAll(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Tournament.TournamentStatus status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {

        List<Tournament> tournaments;

        // If any filter is provided, use combined filter method
        if (search != null || status != null || startDate != null || endDate != null) {
            tournaments = tournamentService.findWithFilters(search, status, startDate, endDate);
        } else {
            tournaments = tournamentService.getAll();
        }

        return ResponseEntity.ok(tournaments);
    }

    // Search tournaments by name only
    @GetMapping("/search")
    public ResponseEntity<List<Tournament>> searchByName(@RequestParam String name) {
        return ResponseEntity.ok(tournamentService.searchByName(name));
    }

    // Filter by status
    @GetMapping("/filter/status/{status}")
    public ResponseEntity<List<Tournament>> filterByStatus(@PathVariable Tournament.TournamentStatus status) {
        return ResponseEntity.ok(tournamentService.filterByStatus(status));
    }

    // Filter by date range
    @GetMapping("/filter/dates")
    public ResponseEntity<List<Tournament>> filterByDateRange(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return ResponseEntity.ok(tournamentService.filterByDateRange(startDate, endDate));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Tournament> getById(@PathVariable Long id) {
        return ResponseEntity.ok(tournamentService.getById(id));
    }

    @PostMapping
    public ResponseEntity<Tournament> create(@RequestBody Tournament tournament) {
        return ResponseEntity.status(HttpStatus.CREATED).body(tournamentService.create(tournament));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Tournament> update(@PathVariable Long id, @RequestBody Tournament tournament) {
        return ResponseEntity.ok(tournamentService.update(id, tournament));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        tournamentService.delete(id);
        return ResponseEntity.noContent().build();
    }

    // Smart Tournament Generator endpoint
    @PostMapping("/{id}/generate")
    public ResponseEntity<Tournament> generateTournament(
            @PathVariable Long id,
            @RequestBody Map<String, Object> config) {
        
        String typeStr = (String) config.get("type");
        @SuppressWarnings("unchecked")
        List<Integer> teamIdsInt = (List<Integer>) config.get("teamIds");
        
        if (typeStr == null || teamIdsInt == null || teamIdsInt.isEmpty()) {
            return ResponseEntity.badRequest().body(null);
        }
        
        // Convert Integer list to Long list
        List<Long> teamIds = teamIdsInt.stream()
                .map(Integer::longValue)
                .collect(Collectors.toList());
        
        Tournament.TournamentType type = Tournament.TournamentType.valueOf(typeStr);
        Tournament generatedTournament = tournamentGeneratorService.generateTournament(id, type, teamIds);
        
        return ResponseEntity.ok(generatedTournament);
    }
}
