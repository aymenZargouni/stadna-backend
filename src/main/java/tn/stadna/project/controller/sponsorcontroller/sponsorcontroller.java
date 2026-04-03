package tn.stadna.project.controller.sponsorcontroller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.stadna.project.entities.sponsor;
import tn.stadna.project.services.sponsorservice.sponsorserv;

import java.util.List;

@RestController
@RequestMapping("/api/sponsors")
public class sponsorcontroller {

    private final sponsorserv sponsorService;

    public sponsorcontroller(sponsorserv sponsorService) {
        this.sponsorService = sponsorService;
    }

    @GetMapping
    public List<sponsor> getAll() {
        return sponsorService.getAll();
    }

    @GetMapping("/{id}")
    public sponsor getById(@PathVariable Long id) {
        return sponsorService.getById(id);
    }

    @PostMapping
    public ResponseEntity<sponsor> create(@RequestBody sponsor sponsor) {
        sponsor created = sponsorService.create(sponsor);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping("/{id}")
    public sponsor update(@PathVariable Long id, @RequestBody sponsor payload) {
        return sponsorService.update(id, payload);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        sponsorService.delete(id);
        return ResponseEntity.noContent().build();
    }
}