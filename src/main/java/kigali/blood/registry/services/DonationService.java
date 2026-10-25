package kigali.blood.registry.services;

import jakarta.validation.Validator;
import kigali.blood.registry.models.CollectionOfficer;
import kigali.blood.registry.models.Donation;
import kigali.blood.registry.models.DonationStatus;
import kigali.blood.registry.models.Donor;
import kigali.blood.registry.repositories.BloodUnitRepository;
import kigali.blood.registry.repositories.CollectionOfficerRepository;
import kigali.blood.registry.repositories.DonationRepository;
import kigali.blood.registry.repositories.DonorRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static kigali.blood.registry.models.DonationStatus.DEFERRED;
import static kigali.blood.registry.models.DonationStatus.PLEDGED;
import static kigali.blood.registry.utils.Validations.firstViolation;
import static kigali.blood.registry.utils.Validations.normalize;

@Service
@RequiredArgsConstructor
public class DonationService {

    public static final String SAVED = "Donation saved successfully";
    public static final String UPDATED = "Donation updated successfully";
    public static final String DELETED = "Donation deleted successfully";
    public static final String NOT_FOUND = "The donation with that id does not exist";
    public static final String PAST_DATE = "Donation date cannot be in the past";
    public static final String OFFICER_BUSY = "Collection officer already has a donation on that date";
    public static final String STATUS_UPDATED = "Donation status updated successfully";
    public static final String HAS_BLOOD_UNITS = "That donation has blood units, delete them first";

    private final DonationRepository donationRepo;

    private final BloodUnitRepository bloodUnitRepo;

    private final DonorRepository donorRepo;

    private final CollectionOfficerRepository collectionOfficerRepo;

    private final Validator validator;

    @Transactional
    public String saveDonation(Donation donation) {

        donation.setLocation(normalize(donation.getLocation()));

        String error = firstViolation(validator, donation);

        if (error != null) {
            return error;
        }

        // D1: today is still allowed, only earlier days are refused
        if (donation.getDonationDate().isBefore(LocalDate.now())) {
            return PAST_DATE;
        }

        error = resolveDonor(donation);

        if (error != null) {
            return error;
        }

        error = resolveCollectionOfficer(donation);

        if (error != null) {
            return error;
        }

        // D1: a DEFERRED donation no longer holds the officer's day
        if (isOfficerBusy(donation)) {
            return OFFICER_BUSY;
        }

        // D1: whatever the body says, a new donation starts as PLEDGED
        donation.setId(null);
        donation.setStatus(PLEDGED);
        donationRepo.save(donation);

        return SAVED;
    }

    @Transactional
    public String updateDonation(UUID id, Donation donation) {

        Donation existing = donationRepo.findById(id).orElse(null);

        if (existing == null) {
            return NOT_FOUND;
        }

        donation.setLocation(normalize(donation.getLocation()));

        String error = firstViolation(validator, donation);

        if (error != null) {
            return error;
        }

        boolean dateChanges = !donation.getDonationDate().equals(existing.getDonationDate());

        // a donation that keeps its date can still be edited after that day has passed
        if (dateChanges && donation.getDonationDate().isBefore(LocalDate.now())) {
            return PAST_DATE;
        }

        error = resolveDonor(donation);

        if (error != null) {
            return error;
        }

        error = resolveCollectionOfficer(donation);

        if (error != null) {
            return error;
        }

        boolean officerChanges = !donation.getCollectionOfficer().getId().equals(existing.getCollectionOfficer().getId());

        // moving a live donation to another day or officer must respect the same D1 rule
        if (existing.getStatus() != DEFERRED && (dateChanges || officerChanges) && isOfficerBusy(donation)) {
            return OFFICER_BUSY;
        }

        // D2: PUT leaves the status alone; it only changes through PATCH /{id}/status
        existing.setDonationDate(donation.getDonationDate());
        existing.setLocation(donation.getLocation());
        existing.setDonor(donation.getDonor());
        existing.setCollectionOfficer(donation.getCollectionOfficer());
        donationRepo.save(existing);

        return UPDATED;
    }

    // D2
    @Transactional
    public String changeStatus(UUID id, DonationStatus status) {

        Donation donation = donationRepo.findById(id).orElse(null);

        if (donation == null) {
            return NOT_FOUND;
        }

        if (!donation.getStatus().canMoveTo(status)) {
            return "Cannot change status from " + donation.getStatus() + " to " + status;
        }

        donation.setStatus(status);
        donationRepo.save(donation);

        return STATUS_UPDATED;
    }

    public List<Donation> getAllDonations() {
        return donationRepo.findAll();
    }

    public Optional<Donation> getDonationById(UUID id) {
        return donationRepo.findById(id);
    }

    // B2
    public List<Donation> getDonationsByStatus(DonationStatus status) {
        return donationRepo.findByStatusOrderByDonationDateAsc(status);
    }

    // B3
    public List<Donation> getDonationsBetween(LocalDate start, LocalDate end) {
        return donationRepo.findByDonationDateBetweenOrderByDonationDateAsc(start, end);
    }

    // Bonus
    public Page<Donation> getDonationsPage(Pageable pageable) {
        return donationRepo.findAll(pageable);
    }

    // F1
    public List<Object[]> getDonationCountsByStatus() {
        return donationRepo.countDonationsPerStatus();
    }

    // F2: @Transactional is required around the @Modifying UPDATE
    @Transactional
    public String cancelDay(UUID collectionOfficerId, LocalDate date) {

        if (!collectionOfficerRepo.existsById(collectionOfficerId)) {
            return CollectionOfficerService.NOT_FOUND;
        }

        int cancelled = donationRepo.cancelDay(collectionOfficerId, date);

        return cancelled + " donations cancelled";
    }

    @Transactional
    public String deleteDonation(UUID id) {

        Donation existing = donationRepo.findById(id).orElse(null);

        if (existing == null) {
            return NOT_FOUND;
        }

        // E3
        if (bloodUnitRepo.existsByDonationId(id)) {
            return HAS_BLOOD_UNITS;
        }

        donationRepo.delete(existing);

        return DELETED;
    }

    private boolean isOfficerBusy(Donation donation) {
        return donationRepo.existsByCollectionOfficerIdAndDonationDateAndStatusNot(
                donation.getCollectionOfficer().getId(), donation.getDonationDate(), DEFERRED);
    }

    // swaps the {"id": ...} stub from the body for the stored donor
    private String resolveDonor(Donation donation) {

        UUID donorId = donation.getDonor().getId();

        if (donorId == null) {
            return "Donor id is required";
        }

        Donor donor = donorRepo.findById(donorId).orElse(null);

        if (donor == null) {
            return DonorService.NOT_FOUND;
        }

        donation.setDonor(donor);

        return null;
    }

    private String resolveCollectionOfficer(Donation donation) {

        UUID officerId = donation.getCollectionOfficer().getId();

        if (officerId == null) {
            return "Collection officer id is required";
        }

        CollectionOfficer officer = collectionOfficerRepo.findById(officerId).orElse(null);

        if (officer == null) {
            return CollectionOfficerService.NOT_FOUND;
        }

        donation.setCollectionOfficer(officer);

        return null;
    }
}
