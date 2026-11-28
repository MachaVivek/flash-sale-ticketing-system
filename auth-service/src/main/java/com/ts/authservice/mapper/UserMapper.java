package com.ts.authservice.mapper;

import com.ts.authservice.dto.response.UserResponse;
import com.ts.authservice.entity.User;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface UserMapper {

    UserResponse toResponse(User user);
}