package com.ts.authservice.util;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("TokenHasher")
class TokenHasherTest {

    private final TokenHasher tokenHasher = new TokenHasher();

    @Test
    void hash_shouldReturnSameHash_whenSameTokenProvided() {
        // Arrange
        String rawToken = "sample-raw-token-123";

        // Act
        String firstHash = tokenHasher.hash(rawToken);
        String secondHash = tokenHasher.hash(rawToken);

        // Assert
        assertThat(firstHash)
                .isEqualTo(secondHash)
                .hasSize(64)
                .matches("^[0-9a-f]{64}$")
                .isNotEqualTo(rawToken);
    }

    @Test
    void hash_shouldReturnDifferentHashes_whenDifferentTokensProvided() {
        // Arrange
        String tokenOne = "token-one";
        String tokenTwo = "token-two";

        // Act
        String hashOne = tokenHasher.hash(tokenOne);
        String hashTwo = tokenHasher.hash(tokenTwo);

        // Assert
        assertThat(hashOne).isNotEqualTo(hashTwo);
    }
}
