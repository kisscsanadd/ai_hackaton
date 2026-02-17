package kiss.csanad.hackaton.service;

import kiss.csanad.hackaton.dto.UserDto;
import kiss.csanad.hackaton.entity.User;
import kiss.csanad.hackaton.entity.UserProfile;
import kiss.csanad.hackaton.mapper.UserMapper;
import kiss.csanad.hackaton.repository.UserProfileRepository;
import kiss.csanad.hackaton.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final UserProfileRepository userProfileRepository;
    private final UserMapper userMapper;
    private final EmailService emailService;
    private final PasswordEncoder passwordEncoder;

    UserService(UserRepository userRepository, UserProfileRepository userProfileRepository, UserMapper userMapper, EmailService emailService, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.userProfileRepository = userProfileRepository;
        this.userMapper = userMapper;
        this.emailService = emailService;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public List<UserDto> getAllUsers() {
        return userRepository.findAll().stream()
                .map(userMapper::toDto)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public Optional<UserDto> getUserById(Long id) {
        return userRepository.findById(id)
                .map(userMapper::toDto);
    }

    @Transactional(readOnly = true)
    public Optional<UserDto> getUserByEmail(String email) {
        return userRepository.findByEmail(email)
                .map(userMapper::toDto);
    }

    @Transactional
    public UserDto saveUser(UserDto userDto) {
        User user = userMapper.toEntity(userDto);
        User savedUser = userRepository.save(user);
        return userMapper.toDto(savedUser);
    }

    @Transactional
    public void deleteUser(Long id) {
        userRepository.deleteById(id);
    }

    @Transactional
    public void setPassword(String token, String password) {
        User user = userRepository.findAll().stream()
                .filter(u -> token.equals(u.getInvitationToken()))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Invalid token"));

        if (user.getTokenExpiry().isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException("Token expired");
        }

        user.setPassword(passwordEncoder.encode(password));
        user.setStatus("ACTIVE");
        user.setInvitationToken(null);
        user.setTokenExpiry(null);
        userRepository.save(user);
    }

    @Transactional(readOnly = true)
    public boolean hasProfile(String email) {
        return userRepository.findByEmail(email)
                .map(user -> userProfileRepository.existsById(user.getId()))
                .orElse(false);
    }

    @Transactional(readOnly = true)
    public Optional<User> findEntityByEmail(String email) {
        return userRepository.findByEmail(email);
    }

    @Transactional
    public UserDto inviteUser(String email, String baseUrl) {
        String token = UUID.randomUUID().toString();
        LocalDateTime expiry = LocalDateTime.now().plusDays(5);

        User user = userRepository.findByEmail(email).orElseGet(User::new);
        user.setEmail(email);
        if (user.getPassword() == null) {
            user.setPassword("");
        }
        user.setRole("ADMIN".equals(user.getRole()) ? user.getRole() : "USER");
        user.setStatus("PENDING");
        user.setInvitationToken(token);
        user.setTokenExpiry(expiry);

        User saved = userRepository.save(user);

        String invitationLink = baseUrl + "/api/auth/set-password?token=" + token;
        String subject = "Welcome to Vacation System - Finish your registration";
        String content = "Please finish your registration by clicking on the following link: <a href=\"" + invitationLink + "\">" + invitationLink + "</a>";
        emailService.sendEmail(email, subject, content);

        return userMapper.toDto(saved);
    }
}
