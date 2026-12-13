package com.examplatform.user_service.service;

import com.examplatform.user_service.dto.GroupMembersRequest;
import com.examplatform.user_service.dto.GroupRequest;
import com.examplatform.user_service.dto.GroupResponse;
import com.examplatform.user_service.dto.LoginRequest;
import com.examplatform.user_service.dto.LoginResponse;
import com.examplatform.user_service.dto.UserRequest;
import com.examplatform.user_service.dto.UserResponse;
import java.util.List;

public interface UserService {
    UserResponse register(UserRequest request);

    UserResponse createUser(UserRequest request);

    LoginResponse login(LoginRequest request);

    GroupResponse createGroup(GroupRequest request);

    List<GroupResponse> getAllGroups();

    GroupResponse getGroupById(Long groupId);

    GroupResponse addMembers(Long groupId, GroupMembersRequest request);
}