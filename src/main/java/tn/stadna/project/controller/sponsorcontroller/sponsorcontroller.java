package tn.stadna.project.controller.sponsorcontroller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.stadna.project.entities.sponsor;
import tn.stadna.project.services.sponsorservice.sponsorserv;
import tn.stadna.project.services.sponsorservice.SmsService;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/sponsors")
public class sponsorcontroller {

    private final sponsorserv sponsorService;

    @Autowired
    private SmsService smsService;  // instance injectée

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

    @PostMapping("/{id}/notify")
    public ResponseEntity<String> notifySponsor(
            @PathVariable Long id,
            @RequestBody Map<String, String> body) {

        sponsor s = sponsorService.getById(id);
        String message = body.get("message");

        if (message == null || message.isBlank()) {
            return ResponseEntity.badRequest().body("Message vide");
        }

        smsService.envoyerSms(s.getPhone(), message);  // instance, pas statique
        return ResponseEntity.ok("SMS envoye au sponsor " + s.getName());
    }
}