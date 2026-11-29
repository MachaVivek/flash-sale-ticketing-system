package com.ts.authservice.validation;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("CommonPasswordValidator")
class CommonPasswordValidatorTest {

    private CommonPasswordValidator validator;

    @BeforeEach
    void setUp() {
        validator = new CommonPasswordValidator();
        validator.loadCommonPasswords();
    }

    @Test
    void isValid_shouldReturnFalse_whenPasswordIsCommon() {
        // Arrange
        String commonPassword = "password";

        // Act
        boolean result = validator.isValid(commonPassword, null);

        // Assert
        assertThat(result).isFalse();
    }

    @Test
    void isValid_shouldReturnFalse_whenCommonPasswordHasDifferentCase() {
        // Arrange
        String upperCaseCommonPassword = "PASSWORD";

        // Act
        boolean result = validator.isValid(upperCaseCommonPassword, null);

        // Assert
        assertThat(result).isFalse();
    }

    @Test
    void isValid_shouldReturnTrue_whenPasswordIsStrong() {
        // Arrange
        String strongPassword = "Str0ng!Pass#2026";

        // Act
        boolean result = validator.isValid(strongPassword, null);

        // Assert
        assertThat(result).isTrue();
    }

    @Test
    void isValid_shouldReturnTrue_whenPasswordIsNull() {
        // Arrange
        String nullPassword = null;

        // Act
        boolean result = validator.isValid(nullPassword, null);

        // Assert
        assertThat(result).isTrue();
    }

    @Test
    void isValid_shouldReturnTrue_whenPasswordIsBlank() {
        // Arrange
        String blankPassword = "   ";

        // Act
        boolean result = validator.isValid(blankPassword, null);

        // Assert
        assertThat(result).isTrue();
    }
}
