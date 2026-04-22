package tn.stadna.project.services.stadiumServices;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.stadna.project.entities.Stadium;
import tn.stadna.project.repository.StadiumRepository;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Transactional
public class StadiumService {

    @Autowired
    private StadiumRepository stadiumRepository;

    private final Validator validator;

    public StadiumService() {
        ValidatorFactory factory = Validation.buildDefaultValidatorFactory();
        this.validator = factory.getValidator();
    }

    public Stadium createStadium(Stadium stadium) {
        validateStadium(stadium);
        validateTimeLogic(stadium);
        return stadiumRepository.save(stadium);
    }

    @Transactional(readOnly = true)
    public List<Stadium> getAllStadiums() {
        return stadiumRepository.findByIsActiveTrue();
    }

    @Transactional(readOnly = true)
    public Optional<Stadium> getStadiumById(Long id) {
        return stadiumRepository.findByIdAndIsActiveTrue(id);
    }

    public Stadium updateStadium(Long id, Stadium stadiumDetails) {
        Optional<Stadium> optionalStadium = stadiumRepository.findByIdAndIsActiveTrue(id);
        if (optionalStadium.isEmpty()) {
            throw new RuntimeException("Stadium not found with id: " + id);
        }

        Stadium existingStadium = optionalStadium.get();
        
        existingStadium.setName(stadiumDetails.getName());
        existingStadium.setLocation(stadiumDetails.getLocation());
        existingStadium.setCapacity(stadiumDetails.getCapacity());
        existingStadium.setPricePerHour(stadiumDetails.getPricePerHour());
        existingStadium.setOpeningTime(stadiumDetails.getOpeningTime());
        existingStadium.setClosingTime(stadiumDetails.getClosingTime());
        existingStadium.setSurfaceType(stadiumDetails.getSurfaceType());
        existingStadium.setImageUrl(stadiumDetails.getImageUrl());
        existingStadium.setLatitude(stadiumDetails.getLatitude());
        existingStadium.setLongitude(stadiumDetails.getLongitude());

        validateStadium(existingStadium);
        validateTimeLogic(existingStadium);

        return stadiumRepository.save(existingStadium);
    }

    public void deleteStadium(Long id) {
        Optional<Stadium> optionalStadium = stadiumRepository.findByIdAndIsActiveTrue(id);
        if (optionalStadium.isEmpty()) {
            throw new RuntimeException("Stadium not found with id: " + id);
        }

        Stadium stadium = optionalStadium.get();
        stadium.setIsActive(false);
        stadiumRepository.save(stadium);
    }

    @Transactional(readOnly = true)
    public List<Stadium> searchStadiumsByName(String name) {
        return stadiumRepository.findByNameContainingIgnoreCase(name);
    }

    @Transactional(readOnly = true)
    public List<Stadium> searchStadiumsByLocation(String location) {
        return stadiumRepository.findByLocationContainingIgnoreCase(location);
    }

    public void hardDeleteStadium(Long id) {
        if (!stadiumRepository.existsById(id)) {
            throw new RuntimeException("Stadium not found with id: " + id);
        }
        stadiumRepository.deleteById(id);
    }

    public Stadium restoreStadium(Long id) {
        Optional<Stadium> optionalStadium = stadiumRepository.findByIdAndIsActiveFalse(id);
        if (optionalStadium.isEmpty()) {
            throw new RuntimeException("Inactive stadium not found with id: " + id);
        }

        Stadium stadium = optionalStadium.get();
        stadium.setIsActive(true);
        return stadiumRepository.save(stadium);
    }

    @Transactional(readOnly = true)
    public List<Stadium> getAllStadiumsWithInactive() {
        return stadiumRepository.findAll();
    }

    @Transactional(readOnly = true)
    public List<Stadium> getInactiveStadiums() {
        return stadiumRepository.findByIsActiveFalse();
    }

    private void validateStadium(Stadium stadium) {
        Set<ConstraintViolation<Stadium>> violations = validator.validate(stadium);
        if (!violations.isEmpty()) {
            String errorMessage = violations.stream()
                    .map(ConstraintViolation::getMessage)
                    .collect(Collectors.joining(", "));
            throw new IllegalArgumentException("Validation failed: " + errorMessage);
        }
    }

    private void validateTimeLogic(Stadium stadium) {
        if (stadium.getOpeningTime() != null && stadium.getClosingTime() != null) {
            if (!stadium.getOpeningTime().isBefore(stadium.getClosingTime())) {
                throw new IllegalArgumentException("Opening time must be before closing time");
            }
        }
    }
}
