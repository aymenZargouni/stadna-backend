package tn.stadna.project.services.sponsorservice;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import tn.stadna.project.entities.sponsor;
import tn.stadna.project.repository.SponsorRepository;

import java.util.List;

@Service
public class sponsorserv {

    private final SponsorRepository sponsorRepository;

    @Autowired
    private EmailService emailService;

    public sponsorserv(SponsorRepository sponsorRepository) {
        this.sponsorRepository = sponsorRepository;
    }

    public List<sponsor> getAll() {
        return sponsorRepository.findAll();
    }

    public sponsor getById(Long id) {
        return sponsorRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Sponsor not found"));
    }

    public sponsor create(sponsor sponsor) {
        validate(sponsor);

        if (sponsorRepository.findByContactEmail(sponsor.getContactEmail()).isPresent()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Email already exists");
        }
        if (sponsorRepository.findByPhone(sponsor.getPhone()).isPresent()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Phone already exists");
        }

        sponsor saved = sponsorRepository.save(sponsor);

        // Trigger : envoi automatique du contrat par email
        emailService.envoyerContratSponsoring(saved);

        return saved;
    }

    public sponsor update(Long id, sponsor payload) {
        validate(payload);

        sponsor existing = getById(id);

        existing.setName(payload.getName());
        existing.setCompanyName(payload.getCompanyName());
        existing.setContactEmail(payload.getContactEmail());
        existing.setPhone(payload.getPhone());

        sponsorRepository.findByContactEmail(payload.getContactEmail())
                .filter(s -> !s.getId().equals(id))
                .ifPresent(s -> {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Email already exists");
                });

        sponsorRepository.findByPhone(payload.getPhone())
                .filter(s -> !s.getId().equals(id))
                .ifPresent(s -> {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Phone already exists");
                });

        return sponsorRepository.save(existing);
    }

    public void delete(Long id) {
        if (!sponsorRepository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Sponsor not found");
        }
        sponsorRepository.deleteById(id);
    }

    private void validate(sponsor sponsor) {
        if (sponsor == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Request body is required");
        }
        if (sponsor.getName() == null || sponsor.getName().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "name is required");
        }
        if (sponsor.getCompanyName() == null || sponsor.getCompanyName().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "companyName is required");
        }
        if (sponsor.getContactEmail() == null || sponsor.getContactEmail().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "contactEmail is required");
        }
        if (sponsor.getPhone() == null || sponsor.getPhone().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "phone is required");
        }
    }
}