package tn.stadna.project.controller.gamificationControllers;



import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.stadna.project.dto.FantasyGameDTO;
import tn.stadna.project.services.gamificationServices.FantasyGameService;

import java.util.List;

@RestController
@RequestMapping("/api/fantasy-game")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class FantasyGameController {

    private final FantasyGameService fantasyGameService;

    @PostMapping
    public ResponseEntity<FantasyGameDTO> createFantasyGame(@RequestBody FantasyGameDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(fantasyGameService.createFantasyGame(dto));
    }

    @GetMapping
    public ResponseEntity<List<FantasyGameDTO>> getAllFantasyGames() {
        return ResponseEntity.ok(fantasyGameService.getAllFantasyGames());
    }

    @GetMapping("/{id}")
    public ResponseEntity<FantasyGameDTO> getFantasyGameById(@PathVariable Long id) {
        return ResponseEntity.ok(fantasyGameService.getFantasyGameById(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<FantasyGameDTO> updateFantasyGame(@PathVariable Long id,
                                                            @RequestBody FantasyGameDTO dto) {
        return ResponseEntity.ok(fantasyGameService.updateFantasyGame(id, dto));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteFantasyGame(@PathVariable Long id) {
        fantasyGameService.deleteFantasyGame(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/notify")
    public ResponseEntity<Void> notifyAllUsers(@PathVariable Long id) {
        fantasyGameService.notifyAllUsers(id);
        return ResponseEntity.noContent().build();
    }
}
