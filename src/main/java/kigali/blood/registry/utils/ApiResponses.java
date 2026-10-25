package kigali.blood.registry.utils;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.Map;

public final class ApiResponses {

    private ApiResponses() {
    }

    // every service message leaves the API as {"message": "..."} with the status the controller picked
    public static ResponseEntity<Map<String, String>> message(String message, HttpStatus status) {
        return ResponseEntity.status(status).body(Map.of("message", message));
    }
}
