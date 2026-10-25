package kigali.blood.registry.utils;

import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.exc.InvalidFormatException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.mapping.PropertyReferenceException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@RestControllerAdvice
public class ApiExceptionHandler {

    public static final String DATE_FORMAT = "Dates must use the format yyyy-MM-dd";

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Map<String, String>> handleBadParameter(MethodArgumentTypeMismatchException e) {
        Class<?> type = e.getRequiredType();

        if (type == UUID.class) {
            return ApiResponses.message("The " + recordName(e.getName()) + " with that id does not exist",
                    HttpStatus.NOT_FOUND);
        } else if (type != null && type.isEnum()) {
            return ApiResponses.message(e.getName() + " must be one of " + allowedValues(type), HttpStatus.BAD_REQUEST);
        } else if (type == LocalDate.class) {
            return ApiResponses.message(DATE_FORMAT, HttpStatus.BAD_REQUEST);
        } else {
            return ApiResponses.message("Invalid value for " + e.getName(), HttpStatus.BAD_REQUEST);
        }
    }

    @ExceptionHandler(DateTimeParseException.class)
    public ResponseEntity<Map<String, String>> handleBadDate(DateTimeParseException e) {
        return ApiResponses.message(DATE_FORMAT, HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<Map<String, String>> handleMissingParameter(MissingServletRequestParameterException e) {
        return ApiResponses.message(e.getParameterName() + " is required", HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, String>> handleUnreadableBody(HttpMessageNotReadableException e) {
        if (e.getCause() instanceof InvalidFormatException invalid) {
            Class<?> type = invalid.getTargetType();
            String field = lastField(invalid.getPath());

            if (type == LocalDate.class) {
                return ApiResponses.message(DATE_FORMAT, HttpStatus.BAD_REQUEST);
            } else if (type.isEnum()) {
                return ApiResponses.message(field + " must be one of " + allowedValues(type), HttpStatus.BAD_REQUEST);
            } else {
                return ApiResponses.message("Invalid value for " + field, HttpStatus.BAD_REQUEST);
            }
        }

        return ApiResponses.message("Request body is missing or malformed", HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(PropertyReferenceException.class)
    public ResponseEntity<Map<String, String>> handleUnknownSortProperty(PropertyReferenceException e) {
        return ApiResponses.message("Unknown sort property " + e.getPropertyName(), HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, String>> handleIntegrityViolation(DataIntegrityViolationException e) {
        return ApiResponses.message("That change conflicts with data already saved", HttpStatus.CONFLICT);
    }

    private static String recordName(String parameterName) {
        return parameterName.replaceAll("Id$", "")
                .replaceAll("([a-z])([A-Z])", "$1 $2")
                .toLowerCase(Locale.ROOT);
    }

    private static String allowedValues(Class<?> enumType) {
        return Arrays.stream(enumType.getEnumConstants())
                .map(String::valueOf)
                .collect(Collectors.joining(", "));
    }

    private static String lastField(List<JsonMappingException.Reference> path) {
        return path.isEmpty() ? "value" : path.get(path.size() - 1).getFieldName();
    }
}
