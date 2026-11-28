package com.ts.authservice.validation;

import jakarta.annotation.PostConstruct;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

@Component
public class CommonPasswordValidator implements ConstraintValidator<NotCommonPassword, String> {

    private final Set<String> commonPasswords = new HashSet<>();

    @PostConstruct
    void loadCommonPasswords() {
        ClassPathResource resource = new ClassPathResource("common-passwords.txt");
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String trimmed = line.trim();
                if (!trimmed.isEmpty()) {
                    commonPasswords.add(trimmed.toLowerCase(Locale.ROOT));
                }
            }
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to load common-passwords.txt from classpath", ex);
        }
    }

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        if (value == null || value.isBlank()) {
            return true;
        }
        return !commonPasswords.contains(value.toLowerCase(Locale.ROOT));
    }
}