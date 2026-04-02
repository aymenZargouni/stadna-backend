package tn.stadna.project.services.userServices;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import tn.stadna.project.entities.User;
import tn.stadna.project.repository.UserRepository;

import java.util.List;
import java.util.Objects;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public List<User> getAll() {
        return userRepository.findAll();
    }

    public User getById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
    }

    public User getByUsername(String username) {
        if (username == null || username.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "username is required");
        }
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
    }

    public User create(User user) {
        validateForCreateOrUpdate(user, true);

        if (userRepository.findByUsername(user.getUsername()).isPresent()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Username already exists");
        }
        if (userRepository.findByEmail(user.getEmail()).isPresent()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Email already exists");
        }

        user.setPassword(passwordEncoder.encode(user.getPassword()));
        return userRepository.save(user);
    }

    /**
     * Update the currently authenticated user's profile.
     * - role is NOT updatable here
     * - username/email are optional (if null/blank -> keep existing)
     * - password is optional (if null/blank -> keep existing)
     */
    public User updateMyProfile(String currentUsername, UpdateProfileRequest request) {
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Request body is required");
        }

        User existing = getByUsername(currentUsername);

        String newUsername = (request.getUsername() != null && !request.getUsername().isBlank())
                ? request.getUsername().trim()
                : existing.getUsername();
        String newEmail = (request.getEmail() != null && !request.getEmail().isBlank())
                ? request.getEmail().trim()
                : existing.getEmail();
        String newPassword = (request.getPassword() != null && !request.getPassword().isBlank())
                ? request.getPassword()
                : null;

        userRepository.findByUsername(newUsername)
                .filter(u -> !Objects.equals(u.getId(), existing.getId()))
                .ifPresent(u -> {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Username already exists");
                });

        userRepository.findByEmail(newEmail)
                .filter(u -> !Objects.equals(u.getId(), existing.getId()))
                .ifPresent(u -> {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Email already exists");
                });

        existing.setUsername(newUsername);
        existing.setEmail(newEmail);
        if (newPassword != null) {
            existing.setPassword(passwordEncoder.encode(newPassword));
        }

        return userRepository.save(existing);
    }

    public User update(Long id, User payload) {
        validateForCreateOrUpdate(payload, false);

        User existing = getById(id);

        existing.setUsername(payload.getUsername());
        existing.setEmail(payload.getEmail());
        existing.setPassword(passwordEncoder.encode(payload.getPassword()));
        existing.setRole(payload.getRole() != null ? payload.getRole() : User.Role.USER);

        // Optional uniqueness checks (to return clean 400s instead of a DB exception).
        userRepository.findByUsername(payload.getUsername())
                .filter(u -> !u.getId().equals(id))
                .ifPresent(u -> {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Username already exists");
                });

        userRepository.findByEmail(payload.getEmail())
                .filter(u -> !u.getId().equals(id))
                .ifPresent(u -> {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Email already exists");
                });

        return userRepository.save(existing);
    }

    public void delete(Long id) {
        if (!userRepository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found");
        }
        userRepository.deleteById(id);
    }

    private void validateForCreateOrUpdate(User user, boolean isCreate) {
        if (user == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Request body is required");
        }
        if (user.getUsername() == null || user.getUsername().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "username is required");
        }
        if (user.getEmail() == null || user.getEmail().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "email is required");
        }
        if (isCreate) {
            if (user.getPassword() == null || user.getPassword().isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "password is required");
            }
        } else {
            // For PUT we expect full replacement.
            if (user.getPassword() == null || user.getPassword().isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "password is required");
            }
        }
        if (user.getRole() == null) {
            user.setRole(User.Role.USER);
        }
    }
}

