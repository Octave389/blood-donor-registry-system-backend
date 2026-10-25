package kigali.blood.registry.controllers;

import kigali.blood.registry.models.BloodUnit;
import kigali.blood.registry.services.BloodUnitService;
import kigali.blood.registry.services.DonationService;
import kigali.blood.registry.utils.ApiResponses;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@RestController
@RequestMapping({"/api/blood-units", "/api/blood-unit"})
@RequiredArgsConstructor
public class BloodUnitController {

    private final BloodUnitService bloodUnitService;

    // E1
    @PostMapping("/save")
    public ResponseEntity<?> saveBloodUnit(@RequestParam UUID donationId, @RequestBody BloodUnit bloodUnit) {

        String message = bloodUnitService.saveBloodUnit(donationId, bloodUnit);

        if (message.equals(BloodUnitService.SAVED)) {
            return ApiResponses.message(message, HttpStatus.CREATED);
        } else if (message.equals(DonationService.NOT_FOUND)) {
            return ApiResponses.message(message, HttpStatus.NOT_FOUND);
        } else {
            return ApiResponses.message(message, HttpStatus.BAD_REQUEST);
        }
    }

    @GetMapping("/all")
    public ResponseEntity<?> getAllBloodUnits() {
        return ResponseEntity.ok(bloodUnitService.getAllBloodUnits());
    }

    // E2
    @GetMapping("/donor/{donorNumber}")
    public ResponseEntity<?> getBloodUnitsOfDonor(@PathVariable String donorNumber) {

        Optional<List<BloodUnit>> bloodUnits = bloodUnitService.getBloodUnitsOfDonor(donorNumber);

        if (bloodUnits.isPresent()) {
            return ResponseEntity.ok(bloodUnits.get());
        } else {
            return ApiResponses.message(BloodUnitService.DONOR_NUMBER_NOT_FOUND, HttpStatus.NOT_FOUND);
        }
    }

    @GetMapping("/{bloodUnitId}")
    public ResponseEntity<?> getBloodUnitById(@PathVariable UUID bloodUnitId) {

        Optional<BloodUnit> bloodUnit = bloodUnitService.getBloodUnitById(bloodUnitId);

        if (bloodUnit.isPresent()) {
            return ResponseEntity.ok(bloodUnit.get());
        } else {
            return ApiResponses.message(BloodUnitService.NOT_FOUND, HttpStatus.NOT_FOUND);
        }
    }

    @PutMapping("/update/{bloodUnitId}")
    public ResponseEntity<?> updateBloodUnit(@PathVariable UUID bloodUnitId, @RequestBody BloodUnit bloodUnit) {

        String message = bloodUnitService.updateBloodUnit(bloodUnitId, bloodUnit);

        if (message.equals(BloodUnitService.UPDATED)) {
            return ApiResponses.message(message, HttpStatus.OK);
        } else if (message.equals(BloodUnitService.NOT_FOUND)) {
            return ApiResponses.message(message, HttpStatus.NOT_FOUND);
        } else {
            return ApiResponses.message(message, HttpStatus.BAD_REQUEST);
        }
    }

    // E3
    @DeleteMapping("/delete/{bloodUnitId}")
    public ResponseEntity<?> deleteBloodUnit(@PathVariable UUID bloodUnitId) {

        String message = bloodUnitService.deleteBloodUnit(bloodUnitId);

        if (message.equals(BloodUnitService.DELETED)) {
            return ApiResponses.message(message, HttpStatus.OK);
        } else {
            return ApiResponses.message(message, HttpStatus.NOT_FOUND);
        }
    }
}
