package com.elearning.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.elearning.auth.common.exception.AppException;
import com.elearning.auth.common.exception.ErrorCode;
import com.elearning.auth.dto.AdminCreateUserRequest;
import com.elearning.auth.dto.UpdateProfileRequest;
import com.elearning.auth.dto.UserResponse;
import com.elearning.auth.entity.Role;
import com.elearning.auth.entity.User;
import com.elearning.auth.entity.enums.UserStatus;
import com.elearning.auth.repository.RoleRepository;
import com.elearning.auth.repository.UserRepository;
import com.elearning.auth.security.AdminAccess;
import com.elearning.auth.service.AdminManagementService;
import com.elearning.auth.service.impl.UserServiceImpl;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;

class AuthGuardsAndDtoTests {

    @Test
    void exceptionAndDtoConvenienceConstructorsPreserveDefaults() {
        var cause = new IllegalStateException("root cause");
        var exception = new AppException(ErrorCode.BAD_REQUEST, cause);
        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.BAD_REQUEST);
        assertThat(exception.getCause()).isSameAs(cause);

        var minimalUser = new UserResponse(1L, "Learner", "learner@example.com", List.of("USER"));
        assertThat(minimalUser.status()).isEqualTo("ACTIVE");
        assertThat(minimalUser.permissions()).isEmpty();
        assertThat(minimalUser.avatarUrl()).isNull();

        var profileRequest = new UpdateProfileRequest("Updated Name");
        assertThat(profileRequest.fullName()).isEqualTo("Updated Name");
        assertThat(profileRequest.avatarUrl()).isNull();
        assertThat(profileRequest.phone()).isNull();
    }

    @Test
    void adminAccessRejectsNullAndNonNumericPrincipals() {
        var access = new AdminAccess(mock(UserRepository.class));
        var nonNumeric = new UsernamePasswordAuthenticationToken("anonymousUser", null, List.of());

        assertThat(access.allowed(null, "USER_VIEW")).isFalse();
        assertThat(access.allowed(nonNumeric, "USER_VIEW")).isFalse();
    }

    @Test
    void userServiceRejectsUnsafeAvatarUrlsAndDemotingLastActiveAdmin() {
        var userRepository = mock(UserRepository.class);
        var roleRepository = mock(RoleRepository.class);
        var passwordEncoder = mock(PasswordEncoder.class);
        var adminService = mock(AdminManagementService.class);
        var jdbc = mock(JdbcTemplate.class);
        var service = new UserServiceImpl(userRepository, roleRepository, passwordEncoder, adminService, jdbc);

        var userRole = new Role("USER", "Học viên", "Default role", Set.of());
        var adminRole = new Role("ADMIN", "Quản trị viên", "System admin", Set.of());
        var activeUser = new User("learner@example.com", "hash", "Learner", userRole);
        var lastAdmin = new User("admin@example.com", "hash", "Admin", adminRole);

        when(userRepository.findById(10L)).thenReturn(Optional.of(activeUser));
        when(userRepository.findById(20L)).thenReturn(Optional.of(lastAdmin));
        when(roleRepository.findByName("USER")).thenReturn(Optional.of(userRole));
        when(jdbc.queryForObject(anyString(), eq(Long.class))).thenReturn(1L);

        var unsafeAvatar = new UpdateProfileRequest(
            "Learner",
            "https://user:secret@example.com/avatar.png",
            null,
            null,
            null
        );
        assertThatThrownBy(() -> service.updateProfile(10L, unsafeAvatar))
            .isInstanceOf(AppException.class)
            .extracting("errorCode")
            .isEqualTo(ErrorCode.BAD_REQUEST);

        assertThatThrownBy(() -> service.updateUserRoles(20L, 99L, List.of("USER")))
            .isInstanceOf(AppException.class)
            .extracting("errorCode")
            .isEqualTo(ErrorCode.CONFLICT);
    }

    @Test
    void adminManagementMapsDuplicateEmailConstraintAndRethrowsOtherIntegrityErrors() {
        var roleRepository = mock(RoleRepository.class);
        var userRepository = mock(UserRepository.class);
        var jdbc = mock(JdbcTemplate.class);
        var encoder = mock(PasswordEncoder.class);
        var service = new AdminManagementService(roleRepository, userRepository, jdbc, encoder);

        var userRole = new Role("USER", "Học viên", "Default role", Set.of());
        when(roleRepository.findByName("USER")).thenReturn(Optional.of(userRole));
        when(encoder.encode(anyString())).thenReturn("encoded");
        var request = new AdminCreateUserRequest(
            "New User",
            "dup@example.com",
            "Abcdef12",
            List.of("USER"),
            UserStatus.ACTIVE
        );

        var emailConstraint = new ConstraintViolationException("dup", new SQLException(), "uk_users_email");
        when(userRepository.saveAndFlush(any(User.class))).thenThrow(
            new DataIntegrityViolationException("duplicate", emailConstraint)
        );
        assertThatThrownBy(() -> service.createUser(request, 1L, true, true))
            .isInstanceOf(AppException.class)
            .extracting("errorCode")
            .isEqualTo(ErrorCode.EMAIL_ALREADY_EXISTS);

        var otherFailure = new DataIntegrityViolationException("other integrity error");
        when(userRepository.saveAndFlush(any(User.class))).thenThrow(otherFailure);
        assertThatThrownBy(() -> service.createUser(request, 1L, true, true)).isSameAs(otherFailure);
    }
}
