package kigali.blood.registry.utils;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;

import java.util.Comparator;
import java.util.Locale;

public final class Validations {

    private Validations() {
    }

    // Runs the Bean Validation rules declared on the entity. Null means valid; otherwise the first
    // message, sorted by field so the same bad body always gets the same answer.
    public static <T> String firstViolation(Validator validator, T entity) {
        return validator.validate(entity).stream()
                .sorted(Comparator.comparing((ConstraintViolation<T> violation) -> violation.getPropertyPath().toString())
                        .thenComparing(ConstraintViolation::getMessage))
                .map(ConstraintViolation::getMessage)
                .findFirst()
                .orElse(null);
    }

    // trims and squeezes inner spaces; blank text becomes null so "required" rules catch it
    public static String normalize(String value) {

        if (value == null) {
            return null;
        }

        String cleaned = value.trim().replaceAll("\\s+", " ");

        return cleaned.isEmpty() ? null : cleaned;
    }

    // for codes compared without case: donor numbers (dn-00917 -> DN-00917) and blood groups (o+ -> O+)
    public static String normalizeUpper(String value) {

        String cleaned = normalize(value);

        return cleaned == null ? null : cleaned.toUpperCase(Locale.ROOT);
    }
}
