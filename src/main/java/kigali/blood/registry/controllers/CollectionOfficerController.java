package kigali.blood.registry.controllers;

import kigali.blood.registry.models.CollectionOfficer;
import kigali.blood.registry.services.CollectionOfficerService;
import kigali.blood.registry.services.CollectionSiteService;
import kigali.blood.registry.services.DonationTypeService;
import kigali.blood.registry.utils.ApiResponses;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;
import java.util.UUID;

@RestController
@RequestMapping({"/api/collection-officers", "/api/collection-officer"})
@RequiredArgsConstructor
public class CollectionOfficerController {

    private final CollectionOfficerService collectionOfficerService;

    @PostMapping("/save")
    public ResponseEntity<?> saveCollectionOfficer(@RequestBody CollectionOfficer officer) {

        String message = collectionOfficerService.saveCollectionOfficer(officer);

        if (message.equals(CollectionOfficerService.SAVED)) {
            return ApiResponses.message(message, HttpStatus.CREATED);
        } else if (message.equals(CollectionSiteService.NOT_FOUND) || message.equals(DonationTypeService.NOT_FOUND)) {
            return ApiResponses.message(message, HttpStatus.NOT_FOUND);
        } else if (message.equals(CollectionOfficerService.SITE_TAKEN)) {
            return ApiResponses.message(message, HttpStatus.CONFLICT);
        } else {
            return ApiResponses.message(message, HttpStatus.BAD_REQUEST);
        }
    }

    @GetMapping("/all")
    public ResponseEntity<?> getAllCollectionOfficers() {
        return ResponseEntity.ok(collectionOfficerService.getAllCollectionOfficers());
    }

    // C1
    @GetMapping("/by-donation-type")
    public ResponseEntity<?> getCollectionOfficersByDonationType(@RequestParam String name) {
        return ResponseEntity.ok(collectionOfficerService.getCollectionOfficersByDonationType(name));
    }

    @GetMapping("/{collectionOfficerId}")
    public ResponseEntity<?> getCollectionOfficerById(@PathVariable UUID collectionOfficerId) {

        Optional<CollectionOfficer> officer = collectionOfficerService.getCollectionOfficerById(collectionOfficerId);

        if (officer.isPresent()) {
            return ResponseEntity.ok(officer.get());
        } else {
            return ApiResponses.message(CollectionOfficerService.NOT_FOUND, HttpStatus.NOT_FOUND);
        }
    }

    @PutMapping("/update/{collectionOfficerId}")
    public ResponseEntity<?> updateCollectionOfficer(@PathVariable UUID collectionOfficerId,
                                                     @RequestBody CollectionOfficer officer) {

        String message = collectionOfficerService.updateCollectionOfficer(collectionOfficerId, officer);

        if (message.equals(CollectionOfficerService.UPDATED)) {
            return ApiResponses.message(message, HttpStatus.OK);
        } else if (message.equals(CollectionOfficerService.NOT_FOUND)
                || message.equals(CollectionSiteService.NOT_FOUND)
                || message.equals(DonationTypeService.NOT_FOUND)) {
            return ApiResponses.message(message, HttpStatus.NOT_FOUND);
        } else if (message.equals(CollectionOfficerService.SITE_TAKEN)) {
            return ApiResponses.message(message, HttpStatus.CONFLICT);
        } else {
            return ApiResponses.message(message, HttpStatus.BAD_REQUEST);
        }
    }

    // D3
    @PutMapping("/{collectionOfficerId}/donation-types/{donationTypeId}")
    public ResponseEntity<?> addDonationType(@PathVariable UUID collectionOfficerId, @PathVariable UUID donationTypeId) {

        String message = collectionOfficerService.addDonationType(collectionOfficerId, donationTypeId);

        if (message.equals(CollectionOfficerService.TYPE_ADDED)) {
            return ApiResponses.message(message, HttpStatus.OK);
        } else if (message.equals(CollectionOfficerService.ALREADY_HAS_TYPE)) {
            return ApiResponses.message(message, HttpStatus.CONFLICT);
        } else {
            return ApiResponses.message(message, HttpStatus.NOT_FOUND);
        }
    }

    // D4
    @PatchMapping("/{collectionOfficerId}/collection-site")
    public ResponseEntity<?> changeCollectionSite(@PathVariable UUID collectionOfficerId, @RequestParam int siteNumber) {

        String message = collectionOfficerService.changeCollectionSite(collectionOfficerId, siteNumber);

        if (message.equals(CollectionOfficerService.SITE_CHANGED)) {
            return ApiResponses.message(message, HttpStatus.OK);
        } else if (message.equals(CollectionOfficerService.SITE_TAKEN)) {
            return ApiResponses.message(message, HttpStatus.CONFLICT);
        } else {
            return ApiResponses.message(message, HttpStatus.NOT_FOUND);
        }
    }

    @DeleteMapping("/delete/{collectionOfficerId}")
    public ResponseEntity<?> deleteCollectionOfficer(@PathVariable UUID collectionOfficerId) {

        String message = collectionOfficerService.deleteCollectionOfficer(collectionOfficerId);

        if (message.equals(CollectionOfficerService.DELETED)) {
            return ApiResponses.message(message, HttpStatus.OK);
        } else if (message.equals(CollectionOfficerService.NOT_FOUND)) {
            return ApiResponses.message(message, HttpStatus.NOT_FOUND);
        } else {
            return ApiResponses.message(message, HttpStatus.CONFLICT);
        }
    }
}
