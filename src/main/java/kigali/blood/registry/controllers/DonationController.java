package kigali.blood.registry.controllers;

import kigali.blood.registry.models.Donation;
import kigali.blood.registry.models.DonationStatus;
import kigali.blood.registry.services.CollectionOfficerService;
import kigali.blood.registry.services.DonationService;
import kigali.blood.registry.services.DonorService;
import kigali.blood.registry.utils.ApiResponses;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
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

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

@RestController
@RequestMapping({"/api/donations", "/api/donation"})
@RequiredArgsConstructor
public class DonationController {

    private final DonationService donationService;

    @PostMapping("/save")
    public ResponseEntity<?> saveDonation(@RequestBody Donation donation) {

        String message = donationService.saveDonation(donation);

        if (message.equals(DonationService.SAVED)) {
            return ApiResponses.message(message, HttpStatus.CREATED);
        } else if (message.equals(DonorService.NOT_FOUND) || message.equals(CollectionOfficerService.NOT_FOUND)) {
            return ApiResponses.message(message, HttpStatus.NOT_FOUND);
        } else if (message.equals(DonationService.OFFICER_BUSY)) {
            return ApiResponses.message(message, HttpStatus.CONFLICT);
        } else {
            return ApiResponses.message(message, HttpStatus.BAD_REQUEST);
        }
    }

    @GetMapping("/all")
    public ResponseEntity<?> getAllDonations() {
        return ResponseEntity.ok(donationService.getAllDonations());
    }

    // B2
    @GetMapping("/by-status")
    public ResponseEntity<?> getDonationsByStatus(@RequestParam DonationStatus status) {
        return ResponseEntity.ok(donationService.getDonationsByStatus(status));
    }

    // B3: the dates arrive as ISO text and are parsed here; a bad date is answered by ApiExceptionHandler
    @GetMapping("/between")
    public ResponseEntity<?> getDonationsBetween(@RequestParam String start, @RequestParam String end) {

        LocalDate startDate = LocalDate.parse(start.trim());
        LocalDate endDate = LocalDate.parse(end.trim());

        if (endDate.isBefore(startDate)) {
            return ApiResponses.message("End date cannot be before start date", HttpStatus.BAD_REQUEST);
        } else {
            return ResponseEntity.ok(donationService.getDonationsBetween(startDate, endDate));
        }
    }

    // Bonus: Spring Data reads page, size and sort=property,direction (e.g. sort=donationDate,desc)
    @GetMapping("/page")
    public ResponseEntity<?> getDonationsPage(@PageableDefault(size = 5, sort = "donationDate") Pageable pageable) {
        return ResponseEntity.ok(donationService.getDonationsPage(pageable));
    }

    // F1
    @GetMapping("/stats/by-status")
    public ResponseEntity<?> getDonationCountsByStatus() {
        return ResponseEntity.ok(donationService.getDonationCountsByStatus());
    }

    // F2
    @PatchMapping("/cancel-day")
    public ResponseEntity<?> cancelDay(@RequestParam UUID collectionOfficerId,
                                       @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {

        String message = donationService.cancelDay(collectionOfficerId, date);

        if (message.equals(CollectionOfficerService.NOT_FOUND)) {
            return ApiResponses.message(message, HttpStatus.NOT_FOUND);
        } else {
            return ApiResponses.message(message, HttpStatus.OK);
        }
    }

    @GetMapping("/{donationId}")
    public ResponseEntity<?> getDonationById(@PathVariable UUID donationId) {

        Optional<Donation> donation = donationService.getDonationById(donationId);

        if (donation.isPresent()) {
            return ResponseEntity.ok(donation.get());
        } else {
            return ApiResponses.message(DonationService.NOT_FOUND, HttpStatus.NOT_FOUND);
        }
    }

    @PutMapping("/update/{donationId}")
    public ResponseEntity<?> updateDonation(@PathVariable UUID donationId, @RequestBody Donation donation) {

        String message = donationService.updateDonation(donationId, donation);

        if (message.equals(DonationService.UPDATED)) {
            return ApiResponses.message(message, HttpStatus.OK);
        } else if (message.equals(DonationService.NOT_FOUND)
                || message.equals(DonorService.NOT_FOUND)
                || message.equals(CollectionOfficerService.NOT_FOUND)) {
            return ApiResponses.message(message, HttpStatus.NOT_FOUND);
        } else if (message.equals(DonationService.OFFICER_BUSY)) {
            return ApiResponses.message(message, HttpStatus.CONFLICT);
        } else {
            return ApiResponses.message(message, HttpStatus.BAD_REQUEST);
        }
    }

    // D2
    @PatchMapping("/{donationId}/status")
    public ResponseEntity<?> changeStatus(@PathVariable UUID donationId, @RequestParam DonationStatus status) {

        String message = donationService.changeStatus(donationId, status);

        if (message.equals(DonationService.STATUS_UPDATED)) {
            return ApiResponses.message(message, HttpStatus.OK);
        } else if (message.equals(DonationService.NOT_FOUND)) {
            return ApiResponses.message(message, HttpStatus.NOT_FOUND);
        } else {
            return ApiResponses.message(message, HttpStatus.BAD_REQUEST);
        }
    }

    @DeleteMapping("/delete/{donationId}")
    public ResponseEntity<?> deleteDonation(@PathVariable UUID donationId) {

        String message = donationService.deleteDonation(donationId);

        if (message.equals(DonationService.DELETED)) {
            return ApiResponses.message(message, HttpStatus.OK);
        } else if (message.equals(DonationService.HAS_BLOOD_UNITS)) {
            return ApiResponses.message(message, HttpStatus.CONFLICT);
        } else {
            return ApiResponses.message(message, HttpStatus.NOT_FOUND);
        }
    }
}
