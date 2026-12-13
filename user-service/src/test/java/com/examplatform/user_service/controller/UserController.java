package com.examplatform.user_service.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.examplatform.user_service.dto.GroupResponse;
import com.examplatform.user_service.dto.LoginResponse;
import com.examplatform.user_service.entity.Role;
import com.examplatform.user_service.service.UserService;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(UserController.class)
class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    @Test
    void loginEndpointReturnsTokenAndRole() throws Exception {
        when(userService.login(any())).thenReturn(
                new LoginResponse("jwt-token-value", 7L, Role.STUDENT, "Omar", "Fassi"));

        mockMvc.perform(post("/api/users/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "omar@example.com",
                                  "password": "Password123"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("jwt-token-value"))
                .andExpect(jsonPath("$.userId").value(7))
                .andExpect(jsonPath("$.role").value("STUDENT"));
    }

    @Test
    void createAndListGroupsEndpointWorks() throws Exception {
        GroupResponse group = new GroupResponse(
                1L, "Section B", List.of(), LocalDateTime.of(2026, 12, 12, 10, 0));
        when(userService.createGroup(any())).thenReturn(group);
        when(userService.getAllGroups()).thenReturn(List.of(group));

        mockMvc.perform(post("/api/users/groups")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "name": "Section B" }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Section B"));

        mockMvc.perform(get("/api/users/groups"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Section B"));
    }
}