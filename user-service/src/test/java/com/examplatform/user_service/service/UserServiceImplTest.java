package com.examplatform.user_service.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.examplatform.user_service.dto.GroupMembersRequest;
import com.examplatform.user_service.dto.GroupRequest;
import com.examplatform.user_service.dto.GroupResponse;
import com.examplatform.user_service.dto.LoginRequest;
import com.examplatform.user_service.dto.LoginResponse;
import com.examplatform.user_service.dto.UserRequest;
import com.examplatform.user_service.dto.UserResponse;
import com.examplatform.user_service.entity.Role;
import com.examplatform.user_service.entity.User;
import com.examplatform.user_service.entity.UserGroup;
import com.examplatform.user_service.repository.UserGroupRepository;
import com.examplatform.user_service.repository.UserRepository;
import com.examplatform.user_service.security.JwtTokenService;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class UserServiceImplTest {

    private static final String SECRET = "test-shared-secret-key-at-least-32-bytes-long!!";

    @Mock
    private UserRepository userRepository;

    @Mock
    private UserGroupRepository userGroupRepository;

    private PasswordEncoder passwordEncoder;
    private JwtTokenService jwtTokenService;
    private UserServiceImpl userService;

    @BeforeEach
    void setUp() {
        passwordEncoder = new BCryptPasswordEncoder();
        jwtTokenService = new JwtTokenService(SECRET, 3600);
        userService = new UserServiceImpl(
                userRepository, userGroupRepository, passwordEncoder, jwtTokenService);
    }

    @Test
    void registerHashesPasswordAndSavesUser() {
        UserRequest req = new UserRequest();
        req.setFirstName("Sara");
        req.setLastName("Benali");
        req.setEmail("Sara@Example.com");
        req.setPassword("Secret123!");
        req.setRole(Role.STUDENT);

        when(userRepository.existsByEmail("sara@example.com")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            ReflectionTestUtils.setField(u, "id", 10L);
            return u;
        });

        UserResponse res = userService.register(req);

        assertEquals(10L, res.getId());
        assertEquals("sara@example.com", res.getEmail());
        assertEquals(Role.STUDENT, res.getRole());
        verify(userRepository).save(any(User.class));
    }

    @Test
    void loginReturnsValidSignedJwtWithClaims() {
        User user = new User(
                "Ali",
                "Mansouri",
                "ali@example.com",
                passwordEncoder.encode("Pass1234"),
                Role.TEACHER);
        ReflectionTestUtils.setField(user, "id", 42L);

        when(userRepository.findByEmail("ali@example.com")).thenReturn(Optional.of(user));

        LoginResponse res = userService.login(new LoginRequest("ALI@example.com", "Pass1234"));

        assertNotNull(res.getToken());
        assertEquals(42L, res.getUserId());
        assertEquals(Role.TEACHER, res.getRole());

        Claims claims = Jwts.parserBuilder()
                .setSigningKey(Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8)))
                .build()
                .parseClaimsJws(res.getToken())
                .getBody();

        assertEquals("ali@example.com", claims.getSubject());
        assertEquals(42, claims.get("userId", Integer.class));
        assertEquals("TEACHER", claims.get("role", String.class));
        assertNotNull(claims.getExpiration());
    }

    @Test
    void loginRejectsWrongPasswordWithUnauthorized() {
        User user = new User(
                "Ali",
                "Mansouri",
                "ali@example.com",
                passwordEncoder.encode("Pass1234"),
                Role.STUDENT);
        when(userRepository.findByEmail("ali@example.com")).thenReturn(Optional.of(user));

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> userService.login(new LoginRequest("ali@example.com", "WrongPass")));

        assertEquals(HttpStatus.UNAUTHORIZED, ex.getStatusCode());
    }

    @Test
    void createGroupAndAddMembersPersistsMembers() {
        User student = new User("Yassine", "Tazi", "yassine@example.com", "hash", Role.STUDENT);
        ReflectionTestUtils.setField(student, "id", 1L);
        User teacher = new User("Dr. Karimi", "Idrissi", "karimi@example.com", "hash", Role.TEACHER);
        ReflectionTestUtils.setField(teacher, "id", 2L);

        UserGroup group = new UserGroup("CS-101-A");
        ReflectionTestUtils.setField(group, "id", 5L);

        when(userGroupRepository.existsByName("CS-101-A")).thenReturn(false);
        when(userGroupRepository.save(any(UserGroup.class))).thenReturn(group);
        when(userGroupRepository.findById(5L)).thenReturn(Optional.of(group));
        when(userRepository.findById(1L)).thenReturn(Optional.of(student));
        when(userRepository.findById(2L)).thenReturn(Optional.of(teacher));

        GroupResponse created = userService.createGroup(new GroupRequest("CS-101-A"));
        assertEquals(5L, created.getId());
        assertTrue(created.getMembers().isEmpty());

        GroupResponse updated = userService.addMembers(5L, new GroupMembersRequest(List.of(1L, 2L)));
        assertEquals(2, updated.getMembers().size());
        assertFalse(updated.getMembers().isEmpty());
    }
}