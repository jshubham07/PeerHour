package com.peerhour.auth.web.dto.request;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RegisterMemberRequestValidationTest {

    private static Validator validator;
    private static jakarta.validation.ValidatorFactory validatorFactory;

    @BeforeAll
    static void createValidator() {
        validatorFactory = Validation.buildDefaultValidatorFactory();
        validator = validatorFactory.getValidator();
    }

    @AfterAll
    static void closeValidator() {
        validatorFactory.close();
    }

    @Test
    void rejectsInvalidEmailShortNameWeakPasswordAndMissingTermsAcceptance() {
        var request = new RegisterMemberRequest("not-an-email", "A", "too-short", false);

        Set<String> invalidFields = validator.validate(request).stream()
                .map(violation -> violation.getPropertyPath().toString())
                .collect(Collectors.toSet());

        assertEquals(Set.of("email", "displayName", "password", "termsAccepted"), invalidFields);
    }

    @Test
    void registrationRequestHasNoClientControlledRoleField() {
        Set<String> fields = java.util.Arrays.stream(RegisterMemberRequest.class.getRecordComponents())
                .map(java.lang.reflect.RecordComponent::getName)
                .collect(Collectors.toSet());

        assertEquals(Set.of("email", "displayName", "password", "termsAccepted"), fields);
        assertTrue(fields.stream().noneMatch(field -> field.equalsIgnoreCase("role") || field.equalsIgnoreCase("roles")));
    }
}
