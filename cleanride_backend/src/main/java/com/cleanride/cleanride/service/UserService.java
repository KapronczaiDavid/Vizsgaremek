package com.cleanride.cleanride.service;

import com.cleanride.cleanride.dto.request.CreateUserRequest;
import com.cleanride.cleanride.dto.request.LoginRequest;
import com.cleanride.cleanride.dto.request.UpdateUserRequest;
import com.cleanride.cleanride.dto.response.UserResponse;
import com.cleanride.cleanride.entity.Users;
import com.cleanride.cleanride.repository.UsersRepository;
import com.cleanride.cleanride.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UsersRepository userRepository;
    private static final int DELETED_USER_GRACE_DAYS = 90;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthTokenService authTokenService;
    private final EmailVerificationService emailVerificationService;
    private final LoginAttemptService loginAttemptService;

    @Transactional
    public UserResponse createUser(CreateUserRequest request) {
        String email = request.getEmail();
        String phone = request.getPhone();

        Optional<Users> foundByEmail = userRepository.getUserByEmail(email);
        Optional<Users> foundByPhone = userRepository.getUserByPhone(phone);

        // 1. lépés: a telefonszámot egy MÁSIK fiók foglalja?
        if (foundByPhone.isPresent()) {
            Users phoneHolder = foundByPhone.get();

            // ha ugyanaz a fiók foglalja az emailt és a telefonszámot is,
            // akkor nincs "másik fiók", a 2. lépés kezeli
            boolean sameAccount = false;
            if (foundByEmail.isPresent()) {
                Users emailHolder = foundByEmail.get();
                if (emailHolder.getId().equals(phoneHolder.getId())) {
                    sameAccount = true;
                }
            }

            if (!sameAccount) {
                freePhoneNumber(phoneHolder, phone);
            }
        }

        // 2. lépés: az email már létezik
        if (foundByEmail.isPresent()) {
            return takeOverUnverifiedAccount(foundByEmail.get(), request);
        }

        // 3. lépés: teljesen új fiók
        String passwordHash = passwordEncoder.encode(request.getPassword());
        Users saved = userRepository.createUser(request.getName(), email, phone, passwordHash);

        emailVerificationService.sendInitialCode(saved);

        return toResponseDto(saved);
    }

    /**
     * Felszabadítja a telefonszámot, ha egy megerősítetlen, soha nem használt fiók foglalja.
     * Minden más esetben 409-et ad.
     */
    private void freePhoneNumber(Users phoneHolder, String phone) {
        boolean canBeReplaced = isUnusedUnverifiedAccount(phoneHolder);
        if (!canBeReplaced) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Ez a telefonszám már foglalt: " + phone);
        }

        userRepository.hardDeleteUser(phoneHolder.getId());
    }

    /**
     * Megerősítetlen, soha nem használt fiók újraregisztrálása:
     * átírja az adatokat és új kódot küld. Minden más esetben 409-et ad.
     */
    private UserResponse takeOverUnverifiedAccount(Users oldUser, CreateUserRequest request) {
        boolean canBeReplaced = isUnusedUnverifiedAccount(oldUser);
        if (!canBeReplaced) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Ez az email cím már foglalt: " + request.getEmail());
        }

        String newPasswordHash = passwordEncoder.encode(request.getPassword());
        userRepository.updateRegistrationData(
                oldUser.getId(),
                request.getName(),
                request.getPhone(),
                newPasswordHash);

        // a resend betartja a várakozási időt és az óránkénti korlátot is
        emailVerificationService.resend(request.getEmail());

        Users updatedUser = findActiveUser(oldUser.getId());
        return toResponseDto(updatedUser);
    }

    /**
     * Igaz, ha a fiók email címe nincs megerősítve, és a felhasználónak
     * még nincs autója és foglalása sem. Csak ilyen fiókot szabad felülírni vagy törölni.
     */
    private boolean isUnusedUnverifiedAccount(Users user) {
        boolean verified = Boolean.TRUE.equals(user.getEmailVerified());
        if (verified) {
            return false;
        }

        int vehicleCount = userRepository.countVehicles(user.getId());
        if (vehicleCount > 0) {
            return false;
        }

        int appointmentCount = userRepository.countAppointments(user.getId());
        if (appointmentCount > 0) {
            return false;
        }

        return true;
    }

    public List<UserResponse> getAll() {
        return userRepository.getAllUsers().stream()
                .map(this::toResponseDto)
                .toList();
    }

    public UserResponse getById(Integer id) {
        return toResponseDto(findActiveUser(id));
    }

    public UserResponse login(LoginRequest request, String clientIp) {
        String attemptKey = "user|" + clientIp + "|" + request.getEmail().toLowerCase(Locale.ROOT);
        loginAttemptService.checkAllowed(attemptKey);

        Users user = userRepository.getUserByEmail(request.getEmail()).orElse(null);
        if (user == null || !passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            loginAttemptService.recordFailure(attemptKey);
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Hibás email vagy jelszó");
        }
        loginAttemptService.reset(attemptKey);
        if (!Boolean.TRUE.equals(user.getEmailVerified())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Az email cím még nincs megerősítve");
        }
        String token = jwtService.generateToken(user.getId(), "CUSTOMER");
        authTokenService.saveSession(token, user.getId(), null);
        return toResponseDto(user, token);
    }
    @Transactional
    public int permanentRemoveDeletedUsers() {
        return userRepository.permanentRemoveDeletedUsers(
                LocalDateTime.now(ZoneOffset.UTC).minusDays(DELETED_USER_GRACE_DAYS));
    }
    @Transactional
    public UserResponse updateUser(Integer id, UpdateUserRequest request) {
        Users user = findActiveUser(id);
        boolean emailChanged = !user.getEmail().equalsIgnoreCase(request.getEmail());

        if (emailChanged
                && userRepository.existsByEmail(request.getEmail())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Ez az email cím már foglalt: " + request.getEmail());
        }
        if (!user.getPhone().equals(request.getPhone())
                && userRepository.existsByPhone(request.getPhone())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Ez a telefonszám már foglalt: " + request.getPhone());
        }

        userRepository.updateUser(id, request.getName(), request.getEmail(), request.getPhone());
        Users updated = findActiveUser(id);
        if (emailChanged) {
            // the DB procedure reset email_verified; the new address must be confirmed again
            emailVerificationService.sendInitialCode(updated);
        }
        return toResponseDto(updated);
    }

    @Transactional
    public void softDelete(Integer id) {
        findActiveUser(id);
        userRepository.deleteUser(id);
    }

    private Users findActiveUser(Integer id) {
        return userRepository.getUserById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Nincs ilyen felhasználó: " + id));
    }

    private UserResponse toResponseDto(Users user) {
        return toResponseDto(user, null);
    }

    private UserResponse toResponseDto(Users user, String token) {
        return UserResponse.builder()
                .id(user.getId())
                .name(user.getName())
                .email(user.getEmail())
                .phone(user.getPhone())
                .emailVerified(user.getEmailVerified())
                .loyaltyLevel(user.getLoyaltyLevel())
                .token(token)
                .build();
    }
}
