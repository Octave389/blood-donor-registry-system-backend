package kigali.blood.registry.controllers;

import kigali.blood.registry.models.DonationType;
import kigali.blood.registry.services.DonationTypeService;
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
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;
import java.util.UUID;

@RestController
@RequestMapping({"/api/donation-types", "/api/donation-type"})
@RequiredArgsConstructor
public class DonationTypeController {

    private final DonationTypeService donationTypeService;

    @PostMapping("/save")
    public ResponseEntity<?> saveDonationType(@RequestBody DonationType donationType) {

        String message = donationTypeService.saveDonationType(donationType);

        if (message.equals(DonationTypeService.SAVED)) {
            return ApiResponses.message(message, HttpStatus.CREATED);
        } else if (message.equals(DonationTypeService.NAME_TAKEN)) {
            return ApiResponses.message(message, HttpStatus.CONFLICT);
        } else {
            return ApiResponses.message(message, HttpStatus.BAD_REQUEST);
        }
    }

    @GetMapping("/all")
    public ResponseEntity<?> getAllDonationTypes() {
        return ResponseEntity.ok(donationTypeService.getAllDonationTypes());
    }

    // C3
    @GetMapping("/unused")
    public ResponseEntity<?> getUnusedDonationTypes() {
        return ResponseEntity.ok(donationTypeService.getUnusedDonationTypes());
    }

    @GetMapping("/{donationTypeId}")
    public ResponseEntity<?> getDonationTypeById(@PathVariable UUID donationTypeId) {

        Optional<DonationType> donationType = donationTypeService.getDonationTypeById(donationTypeId);

        if (donationType.isPresent()) {
            return ResponseEntity.ok(donationType.get());
        } else {
            return ApiResponses.message(DonationTypeService.NOT_FOUND, HttpStatus.NOT_FOUND);
        }
    }

    @PutMapping("/update/{donationTypeId}")
    public ResponseEntity<?> updateDonationType(@PathVariable UUID donationTypeId,
                                                @RequestBody DonationType donationType) {

        String message = donationTypeService.updateDonationType(donationTypeId, donationType);

        if (message.equals(DonationTypeService.UPDATED)) {
            return ApiResponses.message(message, HttpStatus.OK);
        } else if (message.equals(DonationTypeService.NOT_FOUND)) {
            return ApiResponses.message(message, HttpStatus.NOT_FOUND);
        } else if (message.equals(DonationTypeService.NAME_TAKEN)) {
            return ApiResponses.message(message, HttpStatus.CONFLICT);
        } else {
            return ApiResponses.message(message, HttpStatus.BAD_REQUEST);
        }
    }

    @DeleteMapping("/delete/{donationTypeId}")
    public ResponseEntity<?> deleteDonationType(@PathVariable UUID donationTypeId) {

        String message = donationTypeService.deleteDonationType(donationTypeId);

        if (message.equals(DonationTypeService.DELETED)) {
            return ApiResponses.message(message, HttpStatus.OK);
        } else if (message.equals(DonationTypeService.NOT_FOUND)) {
            return ApiResponses.message(message, HttpStatus.NOT_FOUND);
        } else {
            return ApiResponses.message(message, HttpStatus.CONFLICT);
        }
    }
}
