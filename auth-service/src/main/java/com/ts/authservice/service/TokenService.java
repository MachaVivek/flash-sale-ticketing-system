package com.ts.authservice.service;

import com.ts.authservice.entity.User;

public interface TokenService {
    String createAccessToken(User user);
}