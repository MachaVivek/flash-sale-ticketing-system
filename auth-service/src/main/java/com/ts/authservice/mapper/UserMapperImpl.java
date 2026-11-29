package com.ts.authservice.mapper;

import com.ts.authservice.dto.response.UserResponse;
import com.ts.authservice.entity.User;
import org.springframework.stereotype.Component;

@Component
public class UserMapperImpl implements UserMapper {

    @Override
    public UserResponse toResponse(User user) {
        if (user == null) return null;
        return new UserResponse(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getRole(),
                user.getStatus(),
                user.getEmailVerifiedAt(),
                user.getCreatedAt()
        );
    }
}