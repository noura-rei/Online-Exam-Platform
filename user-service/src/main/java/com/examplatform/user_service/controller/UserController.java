package com.examplatform.user_service.controller;

import com.examplatform.user_service.dto.GroupMembersRequest;
import com.examplatform.user_service.dto.GroupRequest;
import com.examplatform.user_service.dto.GroupResponse;
import com.examplatform.user_service.dto.LoginRequest;
import com.examplatform.user_service.dto.LoginResponse;
import com.examplatform.user_service.dto.UserRequest;
import com.examplatform.user_service.dto.UserResponse;
import com.examplatform.user_service.service.UserService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @PostMapping("/register")
    public ResponseEntity<UserResponse> register(@Valid @RequestBody UserRequest request) {
        UserResponse response = userService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/auth/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(userService.login(request));
    }

    @PostMapping("/groups")
    public ResponseEntity<GroupResponse> createGroup(@Valid @RequestBody GroupRequest request) {
        GroupResponse response = userService.createGroup(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/groups")
    public ResponseEntity<List<GroupResponse>> getAllGroups() {
        return ResponseEntity.ok(userService.getAllGroups());
    }

    @GetMapping("/groups/{groupId}")
    public ResponseEntity<GroupResponse> getGroupById(@PathVariable Long groupId) {
        return ResponseEntity.ok(userService.getGroupById(groupId));
    }

    @PostMapping("/groups/{groupId}/members")
    public ResponseEntity<GroupResponse> addMembers(
            @PathVariable Long groupId,
            @Valid @RequestBody GroupMembersRequest request) {
        return ResponseEntity.ok(userService.addMembers(groupId, request));
    }
    @PostMapping
    public ResponseEntity<UserResponse> createUser(@Valid @RequestBody UserRequest request) {
        UserResponse created = userService.createUser(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }
}