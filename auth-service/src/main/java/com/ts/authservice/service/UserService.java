package com.ts.authservice.service;

import com.ts.authservice.dto.request.ChangePasswordRequest;
import com.ts.authservice.dto.request.UpdateProfileRequest;
import com.ts.authservice.dto.response.UserResponse;

import java.util.UUID;

public interface UserService {

    UserResponse getProfile(UUID userId);

    UserResponse updateProfile(UUID userId, UpdateProfileRequest request);

    void changePassword(UUID userId, ChangePasswordRequest request);
}