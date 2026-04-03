package tn.stadna.project.services.arbitrageServices;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import tn.stadna.project.entities.arbitrage;
import tn.stadna.project.repository.ArbitrageRepository;

import java.util.List;
@Service
public class arbitrageservice {
    private final ArbitrageRepository arbitrageRepository;

    public arbitrageservice(ArbitrageRepository arbitrageRepository) {
        this.arbitrageRepository = arbitrageRepository;
    }

    public List<arbitrage> getAll() {
        return arbitrageRepository.findAll();
    }

    public arbitrage getById(Long id) {
        return arbitrageRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Arbitrage not found"));
    }

    public arbitrage create(arbitrage arbitrage) {
        validate(arbitrage);
        return arbitrageRepository.save(arbitrage);
    }

    public arbitrage update(Long id, arbitrage payload) {
        validate(payload);

        arbitrage existing = getById(id);

        existing.setName(payload.getName());
        existing.setCertificationLevel(payload.getCertificationLevel());
        existing.setExperienceYears(payload.getExperienceYears());
        existing.setStatus(payload.getStatus());

        return arbitrageRepository.save(existing);
    }

    public void delete(Long id) {
        if (!arbitrageRepository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Arbitrage not found");
        }
        arbitrageRepository.deleteById(id);
    }

    private void validate(arbitrage arbitrage) {
        if (arbitrage == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Request body is required");
        }
        if (arbitrage.getName() == null || arbitrage.getName().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "name is required");
        }
        if (arbitrage.getCertificationLevel() == null || arbitrage.getCertificationLevel().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "certificationLevel is required");
        }
        if (arbitrage.getExperienceYears() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "experienceYears is required");
        }
        if (arbitrage.getExperienceYears() < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "experienceYears must be positive");
        }
        if (arbitrage.getStatus() == null || arbitrage.getStatus().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "status is required");
        }
    }
}
