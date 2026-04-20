package tn.stadna.project.controller.StadiumManagementController;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.stadna.project.entities.Stadium;

import jakarta.validation.Valid;
import tn.stadna.project.services.StadiumServices.StadiumService;

import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/stadiums")
@CrossOrigin(origins = "*")
public class StadiumController {

    @Autowired
    private StadiumService stadiumService;

    @PostMapping
    public ResponseEntity<?> createStadium(@Valid @RequestBody Stadium stadium) {
        try {
            Stadium createdStadium = stadiumService.createStadium(stadium);
            return ResponseEntity.status(HttpStatus.CREATED).body(createdStadium);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(createErrorResponse("Validation error", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(createErrorResponse("Internal server error", "Failed to create stadium"));
        }
    }

    @GetMapping
    public ResponseEntity<List<Stadium>> getAllStadiums() {
        List<Stadium> stadiums = stadiumService.getAllStadiums();
        return ResponseEntity.ok(stadiums);
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getStadiumById(@PathVariable Long id) {
        Optional<Stadium> stadium = stadiumService.getStadiumById(id);
        if (stadium.isPresent()) {
            return ResponseEntity.ok(stadium.get());
        } else {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(createErrorResponse("Not found", "Stadium not found with id: " + id));
        }
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> updateStadium(@PathVariable Long id, @Valid @RequestBody Stadium stadiumDetails) {
        try {
            Stadium updatedStadium = stadiumService.updateStadium(id, stadiumDetails);
            return ResponseEntity.ok(updatedStadium);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(createErrorResponse("Validation error", e.getMessage()));
        } catch (RuntimeException e) {
            if (e.getMessage().contains("not found")) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(createErrorResponse("Not found", e.getMessage()));
            }
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(createErrorResponse("Internal server error", "Failed to update stadium"));
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteStadium(@PathVariable Long id) {
        try {
            stadiumService.deleteStadium(id);
            return ResponseEntity.ok(createSuccessResponse("Stadium deleted successfully"));
        } catch (RuntimeException e) {
            if (e.getMessage().contains("not found")) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(createErrorResponse("Not found", e.getMessage()));
            }
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(createErrorResponse("Internal server error", "Failed to delete stadium"));
        }
    }

    @GetMapping("/search")
    public ResponseEntity<List<Stadium>> searchStadiums(
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String location) {
        
        List<Stadium> stadiums;
        if (name != null && location != null) {
            stadiums = stadiumService.searchStadiumsByName(name);
            stadiums = stadiums.stream()
                    .filter(s -> s.getLocation().toLowerCase().contains(location.toLowerCase()))
                    .toList();
        } else if (name != null) {
            stadiums = stadiumService.searchStadiumsByName(name);
        } else if (location != null) {
            stadiums = stadiumService.searchStadiumsByLocation(location);
        } else {
            stadiums = stadiumService.getAllStadiums();
        }
        
        return ResponseEntity.ok(stadiums);
    }

    @DeleteMapping("/{id}/hard")
    public ResponseEntity<?> hardDeleteStadium(@PathVariable Long id) {
        try {
            stadiumService.hardDeleteStadium(id);
            return ResponseEntity.ok(createSuccessResponse("Stadium permanently deleted successfully"));
        } catch (RuntimeException e) {
            if (e.getMessage().contains("not found")) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(createErrorResponse("Not found", e.getMessage()));
            }
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(createErrorResponse("Internal server error", "Failed to delete stadium"));
        }
    }

    @PostMapping("/{id}/restore")
    public ResponseEntity<?> restoreStadium(@PathVariable Long id) {
        try {
            Stadium restoredStadium = stadiumService.restoreStadium(id);
            return ResponseEntity.ok(restoredStadium);
        } catch (RuntimeException e) {
            if (e.getMessage().contains("not found")) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(createErrorResponse("Not found", e.getMessage()));
            }
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(createErrorResponse("Internal server error", "Failed to restore stadium"));
        }
    }

    @GetMapping("/all")
    public ResponseEntity<List<Stadium>> getAllStadiumsWithInactive() {
        List<Stadium> stadiums = stadiumService.getAllStadiumsWithInactive();
        return ResponseEntity.ok(stadiums);
    }

    @GetMapping("/inactive")
    public ResponseEntity<List<Stadium>> getInactiveStadiums() {
        List<Stadium> stadiums = stadiumService.getInactiveStadiums();
        return ResponseEntity.ok(stadiums);
    }

    private ErrorResponse createErrorResponse(String error, String message) {
        return new ErrorResponse(error, message);
    }

    private SuccessResponse createSuccessResponse(String message) {
        return new SuccessResponse(message);
    }

    public static class ErrorResponse {
        private String error;
        private String message;

        public ErrorResponse(String error, String message) {
            this.error = error;
            this.message = message;
        }

        public String getError() {
            return error;
        }

        public void setError(String error) {
            this.error = error;
        }

        public String getMessage() {
            return message;
        }

        public void setMessage(String message) {
            this.message = message;
        }
    }

    public static class SuccessResponse {
        private String message;

        public SuccessResponse(String message) {
            this.message = message;
        }

        public String getMessage() {
            return message;
        }

        public void setMessage(String message) {
            this.message = message;
        }
    }
}
