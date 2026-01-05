package com.sanam.roombookingsystem.validation;

import com.sanam.roombookingsystem.dto.auth.RegisterRequest;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class PasswordMatchesValidator
        implements ConstraintValidator<PasswordMatches, RegisterRequest> {

    @Override
    public boolean isValid(RegisterRequest request, ConstraintValidatorContext context) {

        if (request.getPassword() == null || request.getConfirmPassword() == null) {
            return false;
        }

        return request.getPassword().equals(request.getConfirmPassword());
    }
}
