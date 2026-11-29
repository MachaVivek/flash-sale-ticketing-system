package com.ts.authservice.mapper;

import com.ts.authservice.dto.response.UserResponse;
import com.ts.authservice.entity.User;

public interface UserMapper {
    UserResponse toResponse(User user);
}