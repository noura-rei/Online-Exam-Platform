package com.examplatform.user_service.service;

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
import java.util.Comparator;
import java.util.List;
import java.util.NoSuchElementException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final UserGroupRepository userGroupRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenService jwtTokenService;

    public UserServiceImpl(
            UserRepository userRepository,
            UserGroupRepository userGroupRepository,
            PasswordEncoder passwordEncoder,
            JwtTokenService jwtTokenService) {
        this.userRepository = userRepository;
        this.userGroupRepository = userGroupRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenService = jwtTokenService;
    }

    @Override
    public UserResponse register(UserRequest request) {
        String normalizedEmail = normalizeEmail(request.getEmail());
        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email is already registered");
        }

        User user = new User(
                request.getFirstName().trim(),
                request.getLastName().trim(),
                normalizedEmail,
                passwordEncoder.encode(request.getPassword()),
                request.getRole());

        User saved = userRepository.save(user);
        return toUserResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {
        String normalizedEmail = normalizeEmail(request.getEmail());
        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid credentials"));

        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid credentials");
        }

        Role role = user.getRole() != null ? user.getRole() : Role.STUDENT;
        String token = jwtTokenService.generateToken(user.getId(), user.getEmail(), role.name());

        return new LoginResponse(
                token,
                user.getId(),
                role,
                user.getFirstName(),
                user.getLastName());
    }

    @Override
    public GroupResponse createGroup(GroupRequest request) {
        String normalizedName = request.getName().trim();
        if (userGroupRepository.existsByName(normalizedName)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Group name already exists");
        }

        UserGroup saved = userGroupRepository.save(new UserGroup(normalizedName));
        return toGroupResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<GroupResponse> getAllGroups() {
        return userGroupRepository.findAll().stream()
                .sorted(Comparator.comparing(UserGroup::getId, Comparator.nullsLast(Comparator.naturalOrder())))
                .map(this::toGroupResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public GroupResponse getGroupById(Long groupId) {
        UserGroup group = userGroupRepository.findById(groupId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Group not found: " + groupId));
        return toGroupResponse(group);
    }

    @Override
    public GroupResponse addMembers(Long groupId, GroupMembersRequest request) {
        UserGroup group = userGroupRepository.findById(groupId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Group not found: " + groupId));

        for (Long userId : request.getUserIds()) {
            User member = userRepository.findById(userId)
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND, "User not found: " + userId));
            group.addMember(member);
        }

        UserGroup saved = userGroupRepository.save(group);
        return toGroupResponse(saved);
    }

    private String normalizeEmail(String email) {
        if (email == null) {
            throw new NoSuchElementException("Email must not be null");
        }
        return email.trim().toLowerCase();
    }

    private UserResponse toUserResponse(User user) {
        return new UserResponse(
                user.getId(),
                user.getFirstName(),
                user.getLastName(),
                user.getEmail(),
                user.getRole(),
                user.getCreatedAt());
    }

    private GroupResponse toGroupResponse(UserGroup group) {
        List<UserResponse> members = group.getMembers().stream()
                .sorted(Comparator.comparing(User::getId, Comparator.nullsLast(Comparator.naturalOrder())))
                .map(this::toUserResponse)
                .toList();
        return new GroupResponse(group.getId(), group.getName(), members, group.getCreatedAt());
    }
    @Override
    public UserResponse createUser(UserRequest request) {
        Role targetRole = request.getRole() != null ? request.getRole() : Role.STUDENT;
        if (targetRole != Role.STUDENT && targetRole != Role.TEACHER) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Admin can only create STUDENT or TEACHER accounts");
        }

        UserRequest normalizedRequest = new UserRequest();
        normalizedRequest.setFirstName(request.getFirstName());
        normalizedRequest.setLastName(request.getLastName());
        normalizedRequest.setEmail(request.getEmail());
        normalizedRequest.setPassword(request.getPassword());
        normalizedRequest.setRole(targetRole);
        return register(normalizedRequest);
    }
}