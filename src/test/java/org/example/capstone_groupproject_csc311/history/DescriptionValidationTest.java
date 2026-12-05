package org.example.capstone_groupproject_csc311.history;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DescriptionValidationTest {

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void rejectsBlankAndOverlongPayloadFields() {
        DescriptionApiController.NewDescription blank =
                new DescriptionApiController.NewDescription(" ", " ");
        assertFalse(validator.validate(blank).isEmpty());

        DescriptionApiController.NewDescription overlong =
                new DescriptionApiController.NewDescription("x".repeat(256), "d".repeat(4001));
        assertFalse(validator.validate(overlong).isEmpty());
    }

    @Test
    void acceptsMaximumLengthPayloadFields() {
        DescriptionApiController.NewDescription valid =
                new DescriptionApiController.NewDescription("x".repeat(255), "d".repeat(4000));
        assertTrue(validator.validate(valid).isEmpty());
    }
}
