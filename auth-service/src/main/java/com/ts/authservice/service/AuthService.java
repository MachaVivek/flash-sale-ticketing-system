package com.ts.authservice.service;

import com.ts.authservice.dto.request.RegisterRequest;
import com.ts.authservice.dto.response.MessageResponse;

public interface AuthService {

    MessageResponse register(RegisterRequest request);
}