package com.ts.authservice.service.impl;

import com.nimbusds.jose.jwk.RSAKey;
import com.ts.authservice.config.JwtProperties;
import com.ts.authservice.entity.Role;
import com.ts.authservice.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@DisplayName("TokenServiceImpl")
@ExtendWith(MockitoExtension.class)
class TokenServiceImplTest {

    private static final Instant FIXED_NOW = Instant.parse("2026-11-29T12:00:00Z");

    @Mock
    private JwtEncoder jwtEncoder;

    @Mock
    private RSAKey rsaKey;

    private TokenServiceImpl tokenService;

    @BeforeEach
    void setUp() {
        JwtProperties jwtProperties = new JwtProperties(
                "https://auth.ticketingsystem.local",
                new ByteArrayResource(new byte[0]),
                new ByteArrayResource(new byte[0]),
                Duration.ofMinutes(15),
                Duration.ofDays(7)
        );

        Clock fixedClock = Clock.fixed(FIXED_NOW, ZoneOffset.UTC);
        tokenService = new TokenServiceImpl(jwtEncoder, jwtProperties, rsaKey, fixedClock);
    }

    @Test
    void createAccessToken_shouldSetExpectedClaimsKidAnd15MinExpiry_whenUserProvided() {
        // Arrange
        UUID userId = UUID.randomUUID();
        User user = new User();
        user.setId(userId);
        user.setName("Alice Johnson");
        user.setEmail("alice@example.com");
        user.setRole(Role.ADMIN);

        when(rsaKey.getKeyID()).thenReturn("test-kid");
        Jwt mockedJwt = Jwt.withTokenValue("mocked.jwt.token")
                .header("alg", "RS256")
                .claim("sub", userId.toString())
                .build();
        when(jwtEncoder.encode(any(JwtEncoderParameters.class))).thenReturn(mockedJwt);

        // Act
        String token = tokenService.createAccessToken(user);

        // Assert
        assertThat(token).isEqualTo("mocked.jwt.token");

        ArgumentCaptor<JwtEncoderParameters> paramsCaptor = ArgumentCaptor.forClass(JwtEncoderParameters.class);
        verify(jwtEncoder).encode(paramsCaptor.capture());

        JwtEncoderParameters captured = paramsCaptor.getValue();
        assertThat(captured.getJwsHeader().getAlgorithm()).isEqualTo(SignatureAlgorithm.RS256);
        assertThat(captured.getJwsHeader().getKeyId()).isEqualTo("test-kid");

        JwtClaimsSet claims = captured.getClaims();
        assertThat(claims.getIssuer().toString()).isEqualTo("https://auth.ticketingsystem.local");
        assertThat(claims.getSubject()).isEqualTo(userId.toString());
        assertThat(claims.getId()).isNotBlank();
        assertThat(claims.getIssuedAt()).isEqualTo(FIXED_NOW);
        assertThat(claims.getExpiresAt()).isEqualTo(FIXED_NOW.plus(Duration.ofMinutes(15)));
        assertThat(claims.getClaimAsString("email")).isEqualTo("alice@example.com");
        assertThat(claims.getClaimAsString("name")).isEqualTo("Alice Johnson");
        assertThat(claims.getClaimAsString("role")).isEqualTo("ADMIN");
    }
}
