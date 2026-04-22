package tn.stadna.project.controller.userManagementController;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import tn.stadna.project.entities.User;
import tn.stadna.project.services.userServices.AuthResponse;
import tn.stadna.project.services.userServices.AuthService;
import tn.stadna.project.services.userServices.BlockUserRequest;
import tn.stadna.project.services.userServices.FaceEnrollRequest;
import tn.stadna.project.services.userServices.FaceLoginRequest;
import tn.stadna.project.services.userServices.LoginRequest;
import tn.stadna.project.services.userServices.RegisterRequest;
import tn.stadna.project.services.userServices.UpdateProfileRequest;
import tn.stadna.project.services.userServices.UserService;

import java.util.List;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;
    private final AuthService authService;

    public UserController(UserService userService, AuthService authService) {
        this.userService = userService;
        this.authService = authService;
    }

    @PostMapping("/register")
    public ResponseEntity<User> register(@RequestBody RegisterRequest request) {
        User created = authService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PostMapping("/login")
    public AuthResponse login(@RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @PostMapping("/login-face")
    public AuthResponse loginFace(@RequestBody FaceLoginRequest request) {
        return authService.loginWithFace(request);
    }

    @PostMapping("/me/face")
    public ResponseEntity<Void> enrollFace(Authentication authentication, @RequestBody FaceEnrollRequest body) {
        if (body == null || body.getDescriptor() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "descriptor is required");
        }
        userService.enrollFaceLogin(authentication.getName(), body.getDescriptor());
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/me/face")
    public ResponseEntity<Void> removeFace(Authentication authentication) {
        userService.removeFaceLogin(authentication.getName());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/me")
    public User me(Authentication authentication) {
        return userService.getByUsername(authentication.getName());
    }

    @PutMapping("/me")
    public User updateMe(Authentication authentication, @RequestBody UpdateProfileRequest request) {
        return userService.updateMyProfile(authentication.getName(), request);
    }

    @GetMapping
    public List<User> getAll() {
        return userService.getAll();
    }

    @GetMapping("/{id}")
    public User getById(@PathVariable Long id) {
        return userService.getById(id);
    }

    @PostMapping
    public ResponseEntity<User> create(@RequestBody User user) {
        User created = userService.create(user);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping("/{id}")
    public User update(@PathVariable Long id, @RequestBody User payload) {
        return userService.update(id, payload);
    }

    @PatchMapping("/{id}/blocked")
    public User setBlocked(
            @PathVariable Long id,
            @RequestBody BlockUserRequest request,
            Authentication authentication) {
        if (request == null || request.blocked() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "blocked is required");
        }
        String adminName = authentication != null ? authentication.getName() : null;
        return userService.setBlocked(id, request.blocked(), adminName);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        userService.delete(id);
        return ResponseEntity.noContent().build();
    }
}

