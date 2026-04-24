package tn.stadna.project.controller.arbitragecontrollers;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.stadna.project.entities.arbitrage;
import tn.stadna.project.services.arbitrageServices.arbitrageservice;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/arbitrage")
public class arbitragecontroller {

    private final arbitrageservice arbitrageservice;


    public arbitragecontroller(arbitrageservice arbitrageservice) {
        this.arbitrageservice = arbitrageservice;
    }


    @GetMapping
    public List<arbitrage> getAll() {
        return arbitrageservice.getAll();
    }

    @GetMapping("/{id}")
    public arbitrage getById(@PathVariable Long id) {
        return arbitrageservice.getById(id);
    }

    @PostMapping
    public ResponseEntity<arbitrage> create(@RequestBody arbitrage arbitrage) {
        arbitrage created = arbitrageservice.create(arbitrage);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping("/{id}")
    public arbitrage update(@PathVariable Long id, @RequestBody arbitrage payload) {
        return arbitrageservice.update(id, payload);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        arbitrageservice.delete(id);
        return ResponseEntity.noContent().build();
    }
    @GetMapping("/stats")
    public Map<String, Object> getStats() {
        return arbitrageservice.getStats();
    }
    @Autowired
    private arbitrageservice.ArbitrageSignatureService signatureService;

    @GetMapping("/{id}/contrat")
    public ResponseEntity<Map<String, Object>> getContrat(@PathVariable Long id) {
        arbitrage a = arbitrageservice.getById(id);
        return ResponseEntity.ok(Map.of(
                "id", a.getId(),
                "name", a.getName(),
                "certificationLevel", a.getCertificationLevel(),
                "experienceYears", a.getExperienceYears(),
                "status", a.getStatus(),
                "signed", a.isSigned()
        ));
    }

    @PostMapping("/{id}/sign")
    public ResponseEntity<String> sign(
            @PathVariable Long id,
            @RequestBody Map<String, String> body) throws Exception {

        String signature = body.get("signature");
        if (signature == null || signature.isBlank()) {
            return ResponseEntity.badRequest().body("Signature vide");
        }

        signatureService.signerContrat(id, signature);
        return ResponseEntity.ok("Contrat signe avec succes !");
    }
}