package com.examplatform.user_service.service;

import com.examplatform.user_service.dto.UserRequest;
import com.examplatform.user_service.dto.UserResponse;

public interface UserService {

    UserResponse register(UserRequest request);

    UserResponse login(String email, String password);
}