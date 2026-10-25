package kigali.blood.registry.utils;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;

import java.util.Comparator;
import java.util.Locale;

public final class Validations {

    private Validations() {
    }

    public static <T> String firstViolation(Validator validator, T entity) {
        return validator.validate(entity).stream()
                .sorted(Comparator.comparing((ConstraintViolation<T> violation) -> violation.getPropertyPath().toString())
                        .thenComparing(ConstraintViolation::getMessage))
                .map(ConstraintViolation::getMessage)
                .findFirst()
                .orElse(null);
    }

    public static String normalize(String value) {
        if (value == null) {
            return null;
        }

        String cleaned = value.trim().replaceAll("\\s+", " ");

        return cleaned.isEmpty() ? null : cleaned;
    }

    public static String normalizeUpper(String value) {
        String cleaned = normalize(value);

        return cleaned == null ? null : cleaned.toUpperCase(Locale.ROOT);
    }
}
