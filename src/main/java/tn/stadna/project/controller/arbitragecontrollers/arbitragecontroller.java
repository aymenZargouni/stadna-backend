package tn.stadna.project.controller.arbitragecontrollers;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.stadna.project.entities.arbitrage;
import tn.stadna.project.services.arbitrageservices.arbitrageservice;

import java.util.List;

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
}