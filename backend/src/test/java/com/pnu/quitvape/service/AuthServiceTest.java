package com.pnu.quitvape.service;

import com.pnu.quitvape.domain.User;
import com.pnu.quitvape.repository.UserRepository;
import com.pnu.quitvape.security.JwtService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock UserRepository userRepository;
    @Mock PasswordEncoder passwordEncoder;
    @Mock JwtService jwtService;
    @InjectMocks AuthService authService;

    @Test
    void registerRejectsDuplicateEmail() {
        when(userRepository.existsByEmail("me@example.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(
                "me@example.com", "pw12345678", "Name", null, null, null))
                .isInstanceOf(ResponseStatusException.class)
                .extracting(e -> ((ResponseStatusException) e).getStatusCode())
                .isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void registerNormalizesEmailAndEncodesPassword() {
        when(userRepository.existsByEmail("me@example.com")).thenReturn(false);
        when(passwordEncoder.encode("pw12345678")).thenReturn("HASHED");
        when(userRepository.save(any(User.class))).thenAnswer(i -> i.getArgument(0));
        when(jwtService.issueToken(any())).thenReturn("token");

        var result = authService.register("  Me@Example.com  ", "pw12345678",
                "Name", null, null, null);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        org.mockito.Mockito.verify(userRepository).save(captor.capture());
        assertThat(captor.getValue().getEmail()).isEqualTo("me@example.com");
        assertThat(captor.getValue().getPasswordHash()).isEqualTo("HASHED");
        assertThat(captor.getValue().getRole()).isEqualTo(User.Role.USER);
        assertThat(result.token()).isEqualTo("token");
    }

    @Test
    void loginRejectsUnknownEmail() {
        when(userRepository.findByEmail("none@x")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login("none@x", "pw"))
                .isInstanceOf(ResponseStatusException.class)
                .extracting(e -> ((ResponseStatusException) e).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void loginRejectsWrongPassword() {
        User u = User.builder().id(1L).email("me@example.com").passwordHash("HASHED").build();
        when(userRepository.findByEmail("me@example.com")).thenReturn(Optional.of(u));
        when(passwordEncoder.matches("bad", "HASHED")).thenReturn(false);

        assertThatThrownBy(() -> authService.login("me@example.com", "bad"))
                .isInstanceOf(ResponseStatusException.class)
                .extracting(e -> ((ResponseStatusException) e).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void loginIssuesTokenOnSuccess() {
        User u = User.builder().id(1L).email("me@example.com").passwordHash("HASHED").build();
        when(userRepository.findByEmail("me@example.com")).thenReturn(Optional.of(u));
        when(passwordEncoder.matches("pw", "HASHED")).thenReturn(true);
        when(jwtService.issueToken(eq(u))).thenReturn("tok");

        var result = authService.login("me@example.com", "pw");

        assertThat(result.token()).isEqualTo("tok");
        assertThat(result.user()).isSameAs(u);
    }
}
