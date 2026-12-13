package com.examplatform.user_service.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public class GroupMembersRequest {

    @NotEmpty(message = "At least one user ID is required")
    private List<@NotNull(message = "User ID must not be null") Long> userIds;

    public GroupMembersRequest() {
    }

    public GroupMembersRequest(List<Long> userIds) {
        this.userIds = userIds;
    }

    public List<Long> getUserIds() {
        return userIds;
    }

    public void setUserIds(List<Long> userIds) {
        this.userIds = userIds;
    }
}