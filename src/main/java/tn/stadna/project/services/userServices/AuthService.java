package tn.stadna.project.services.userServices;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import tn.stadna.project.entities.User;
import tn.stadna.project.util.PasswordStrength;

import java.util.List;

@Service
public class AuthService {

    private final UserService userService;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final FaceRecognitionService faceRecognitionService;

    public AuthService(
            UserService userService,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            FaceRecognitionService faceRecognitionService) {
        this.userService = userService;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.faceRecognitionService = faceRecognitionService;
    }

    /**
     * Public registration: always creates {@link User.Role#USER}. Role escalation is not allowed here.
     */
    public User register(RegisterRequest request) {
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Request body is required");
        }
        if (request.getPassword() == null || request.getPassword().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "password is required");
        }
        if (PasswordStrength.levelOf(request.getPassword()) == PasswordStrength.Level.WEAK) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Password is too weak. Use upper and lower case, numbers, and symbols.");
        }
        User user = new User();
        user.setUsername(request.getUsername());
        user.setEmail(request.getEmail());
        user.setPassword(request.getPassword());
        user.setRole(User.Role.USER);
        return userService.create(user);
    }

    public AuthResponse login(LoginRequest request) {
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Request body is required");
        }
        if (request.getUsername() == null || request.getUsername().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "username or email is required");
        }
        if (request.getPassword() == null || request.getPassword().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "password is required");
        }

        User user = userService.findForLocalLogin(request.getUsername())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid credentials"));

        if (user.isBlocked()) {
            String msg = user.getBlockReason() == User.BlockReason.PASSWORD_ATTEMPTS
                    ? "This account is locked after too many failed login attempts. Contact an administrator."
                    : "This account has been disabled.";
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, msg);
        }

        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            User afterFail = userService.incrementFailedPasswordAttempts(user.getId());
            if (afterFail.isBlocked() && afterFail.getBlockReason() == User.BlockReason.PASSWORD_ATTEMPTS) {
                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "This account has been locked after repeated incorrect passwords. Contact an administrator.");
            }
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid credentials");
        }

        userService.resetFailedPasswordAttempts(user.getId());

        String token = jwtService.generateToken(user);
        return new AuthResponse(
                token,
                jwtService.getExpirationMs() / 1000,
                user.getId(),
                user.getUsername(),
                user.getRole()
        );
    }

    /**
     * Login with username/email + face descriptor (must have enrolled via profile first).
     */
    public AuthResponse loginWithFace(FaceLoginRequest request) {
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Request body is required");
        }
        if (request.getUsername() == null || request.getUsername().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "username or email is required");
        }
        List<Double> descriptor = request.getDescriptor();
        faceRecognitionService.validateDescriptor(descriptor);

        User user = userService.findForLocalLogin(request.getUsername())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid credentials"));

        if (user.isBlocked()) {
            String msg = user.getBlockReason() == User.BlockReason.PASSWORD_ATTEMPTS
                    ? "This account is locked after too many failed login attempts. Contact an administrator."
                    : "This account has been disabled.";
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, msg);
        }

        if (user.getFaceDescriptorJson() == null || user.getFaceDescriptorJson().isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Face ID is not set up for this account. Sign in with password and enroll under Profile.");
        }

        double[] candidate = faceRecognitionService.toPrimitiveArray(descriptor);
        if (!faceRecognitionService.matchesCandidate(candidate, user.getFaceDescriptorJson())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Face does not match");
        }

        String token = jwtService.generateToken(user);
        return new AuthResponse(
                token,
                jwtService.getExpirationMs() / 1000,
                user.getId(),
                user.getUsername(),
                user.getRole()
        );
    }
}
