
package edu.platform.platform.users.service;

import edu.platform.platform.users.dto.LoginRequest;
import edu.platform.platform.users.dto.UserRegistrationRequest;
import edu.platform.platform.users.User;
import edu.platform.platform.users.repository.UserRepository;
import edu.platform.platform.users.security.JwtService;
import edu.platform.platform.media.service.NotificationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private static final Logger log =
            LoggerFactory.getLogger(AuthService.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final NotificationService notificationService;

    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            NotificationService notificationService) {

        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.notificationService = notificationService;
    }

    @Transactional
    public User register(UserRegistrationRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new RuntimeException("Email already registered");
        }

        User user = new User();
        user.setEmail(request.getEmail());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setFullName(request.getFullName());

        if (request.getRole() == null || request.getRole().isBlank()) {
            user.setRole("STUDENT");
        } else {
            user.setRole(request.getRole());
        }

        User savedUser = userRepository.save(user);

        log.info("User registered: {}", savedUser.getEmail());

        notificationService.sendEmail(
                savedUser.getEmail(),
                "Добро пожаловать на образовательную платформу!"
        );

        return savedUser;
    }

    @Transactional(readOnly = true)
    public String login(LoginRequest request) {
        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() ->
                        new RuntimeException("Invalid email or password"));

        if (!passwordEncoder.matches(
                request.getPassword(),
                user.getPassword())) {
            throw new RuntimeException("Invalid email or password");
        }

        log.info("User logged in: {}", user.getEmail());

        return jwtService.generateToken(
                user.getEmail(),
                user.getRole()
        );
    }
}