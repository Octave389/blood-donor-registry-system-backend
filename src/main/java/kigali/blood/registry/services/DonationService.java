package kigali.blood.registry.services;

import jakarta.validation.Validator;
import kigali.blood.registry.models.CollectionOfficer;
import kigali.blood.registry.models.Donation;
import kigali.blood.registry.models.DonationStatus;
import kigali.blood.registry.models.Donor;
import kigali.blood.registry.repositories.CollectionOfficerRepository;
import kigali.blood.registry.repositories.DonationRepository;
import kigali.blood.registry.repositories.DonorRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static kigali.blood.registry.utils.Validations.firstViolation;
import static kigali.blood.registry.utils.Validations.normalize;

@Service
@RequiredArgsConstructor
public class DonationService {

    public static final String SAVED = "Donation saved successfully";
    public static final String UPDATED = "Donation updated successfully";
    public static final String DELETED = "Donation deleted successfully";
    public static final String NOT_FOUND = "The donation with that id does not exist";

    private final DonationRepository donationRepo;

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

        error = resolveDonor(donation);

        if (error != null) {
            return error;
        }

        error = resolveCollectionOfficer(donation);

        if (error != null) {
            return error;
        }

        if (donation.getStatus() == null) {
            donation.setStatus(DonationStatus.PLEDGED);
        }

        donation.setId(null);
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

        error = resolveDonor(donation);

        if (error != null) {
            return error;
        }

        error = resolveCollectionOfficer(donation);

        if (error != null) {
            return error;
        }

        existing.setDonationDate(donation.getDonationDate());
        existing.setLocation(donation.getLocation());
        existing.setDonor(donation.getDonor());
        existing.setCollectionOfficer(donation.getCollectionOfficer());

        if (donation.getStatus() != null) {
            existing.setStatus(donation.getStatus());
        }

        donationRepo.save(existing);

        return UPDATED;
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

    @Transactional
    public String deleteDonation(UUID id) {

        Donation existing = donationRepo.findById(id).orElse(null);

        if (existing == null) {
            return NOT_FOUND;
        }

        donationRepo.delete(existing);

        return DELETED;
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
