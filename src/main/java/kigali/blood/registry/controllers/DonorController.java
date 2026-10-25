package kigali.blood.registry.controllers;

import kigali.blood.registry.models.Donor;
import kigali.blood.registry.services.CollectionOfficerService;
import kigali.blood.registry.services.DonorService;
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
@RequestMapping({"/api/donors", "/api/donor"})
@RequiredArgsConstructor
public class DonorController {

    private final DonorService donorService;

    @PostMapping("/save")
    public ResponseEntity<?> saveDonor(@RequestBody Donor donor) {

        String message = donorService.saveDonor(donor);

        if (message.equals(DonorService.SAVED)) {
            return ApiResponses.message(message, HttpStatus.CREATED);
        } else if (message.equals(DonorService.DONOR_NUMBER_TAKEN)) {
            return ApiResponses.message(message, HttpStatus.CONFLICT);
        } else {
            return ApiResponses.message(message, HttpStatus.BAD_REQUEST);
        }
    }

    @GetMapping("/all")
    public ResponseEntity<?> getAllDonors() {
        return ResponseEntity.ok(donorService.getAllDonors());
    }

    // B1: a raw "+" in a query string reaches the server as a space (?bloodGroup=O+ arrives as "O "),
    // and no blood group contains a space, so spaces are turned back into "+"
    @GetMapping("/by-blood-group")
    public ResponseEntity<?> getDonorsByBloodGroup(@RequestParam String bloodGroup) {
        return ResponseEntity.ok(donorService.getDonorsByBloodGroup(bloodGroup.replace(' ', '+')));
    }

    // C4
    @GetMapping("/of-collection-officer/{collectionOfficerId}")
    public ResponseEntity<?> getDonorsOfCollectionOfficer(@PathVariable UUID collectionOfficerId) {

        Optional<List<Donor>> donors = donorService.getDonorsOfCollectionOfficer(collectionOfficerId);

        if (donors.isPresent()) {
            return ResponseEntity.ok(donors.get());
        } else {
            return ApiResponses.message(CollectionOfficerService.NOT_FOUND, HttpStatus.NOT_FOUND);
        }
    }

    @GetMapping("/{donorId}")
    public ResponseEntity<?> getDonorById(@PathVariable UUID donorId) {

        Optional<Donor> donor = donorService.getDonorById(donorId);

        if (donor.isPresent()) {
            return ResponseEntity.ok(donor.get());
        } else {
            return ApiResponses.message(DonorService.NOT_FOUND, HttpStatus.NOT_FOUND);
        }
    }

    @PutMapping("/update/{donorId}")
    public ResponseEntity<?> updateDonor(@PathVariable UUID donorId, @RequestBody Donor donor) {

        String message = donorService.updateDonor(donorId, donor);

        if (message.equals(DonorService.UPDATED)) {
            return ApiResponses.message(message, HttpStatus.OK);
        } else if (message.equals(DonorService.NOT_FOUND)) {
            return ApiResponses.message(message, HttpStatus.NOT_FOUND);
        } else if (message.equals(DonorService.DONOR_NUMBER_TAKEN)) {
            return ApiResponses.message(message, HttpStatus.CONFLICT);
        } else {
            return ApiResponses.message(message, HttpStatus.BAD_REQUEST);
        }
    }

    @DeleteMapping("/delete/{donorId}")
    public ResponseEntity<?> deleteDonor(@PathVariable UUID donorId) {

        String message = donorService.deleteDonor(donorId);

        if (message.equals(DonorService.DELETED)) {
            return ApiResponses.message(message, HttpStatus.OK);
        } else if (message.equals(DonorService.NOT_FOUND)) {
            return ApiResponses.message(message, HttpStatus.NOT_FOUND);
        } else {
            return ApiResponses.message(message, HttpStatus.CONFLICT);
        }
    }
}
