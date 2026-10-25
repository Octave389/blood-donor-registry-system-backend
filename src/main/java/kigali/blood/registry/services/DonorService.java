package kigali.blood.registry.services;

import jakarta.validation.Validator;
import kigali.blood.registry.models.Donor;
import kigali.blood.registry.repositories.CollectionOfficerRepository;
import kigali.blood.registry.repositories.DonationRepository;
import kigali.blood.registry.repositories.DonorRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static kigali.blood.registry.utils.Validations.firstViolation;
import static kigali.blood.registry.utils.Validations.normalize;
import static kigali.blood.registry.utils.Validations.normalizeUpper;

@Service
@RequiredArgsConstructor
public class DonorService {

    public static final String SAVED = "Donor saved successfully";
    public static final String UPDATED = "Donor updated successfully";
    public static final String DELETED = "Donor deleted successfully";
    public static final String NOT_FOUND = "The donor with that id does not exist";
    public static final String DONOR_NUMBER_TAKEN = "A donor with that donor number already exists";
    public static final String HAS_DONATIONS = "That donor has donations, delete them first";

    private final DonorRepository donorRepo;

    private final DonationRepository donationRepo;

    private final CollectionOfficerRepository collectionOfficerRepo;

    private final Validator validator;

    @Transactional
    public String saveDonor(Donor donor) {

        normalizeFields(donor);

        String error = firstViolation(validator, donor);

        if (error != null) {
            return error;
        }

        if (donorRepo.existsByDonorNumber(donor.getDonorNumber())) {
            return DONOR_NUMBER_TAKEN;
        }

        donor.setId(null);
        donorRepo.save(donor);

        return SAVED;
    }

    @Transactional
    public String updateDonor(UUID id, Donor donor) {

        Donor existing = donorRepo.findById(id).orElse(null);

        if (existing == null) {
            return NOT_FOUND;
        }

        normalizeFields(donor);

        String error = firstViolation(validator, donor);

        if (error != null) {
            return error;
        }

        if (donorRepo.existsByDonorNumberAndIdNot(donor.getDonorNumber(), id)) {
            return DONOR_NUMBER_TAKEN;
        }

        existing.setFirstName(donor.getFirstName());
        existing.setLastName(donor.getLastName());
        existing.setDonorNumber(donor.getDonorNumber());
        existing.setBloodGroup(donor.getBloodGroup());
        existing.setPhone(donor.getPhone());
        donorRepo.save(existing);

        return UPDATED;
    }

    public List<Donor> getAllDonors() {
        return donorRepo.findAll();
    }

    public Optional<Donor> getDonorById(UUID id) {
        return donorRepo.findById(id);
    }

    // B1
    public List<Donor> getDonorsByBloodGroup(String bloodGroup) {
        return donorRepo.findByBloodGroupIgnoreCaseOrderByLastNameAsc(bloodGroup.trim());
    }

    // C4: empty means the officer does not exist; an empty list means the officer has no donations yet
    public Optional<List<Donor>> getDonorsOfCollectionOfficer(UUID collectionOfficerId) {

        if (!collectionOfficerRepo.existsById(collectionOfficerId)) {
            return Optional.empty();
        }

        return Optional.of(donorRepo.findDonorsOfCollectionOfficer(collectionOfficerId));
    }

    @Transactional
    public String deleteDonor(UUID id) {

        Donor existing = donorRepo.findById(id).orElse(null);

        if (existing == null) {
            return NOT_FOUND;
        }

        if (donationRepo.existsByDonorId(id)) {
            return HAS_DONATIONS;
        }

        donorRepo.delete(existing);

        return DELETED;
    }

    private void normalizeFields(Donor donor) {
        donor.setFirstName(normalize(donor.getFirstName()));
        donor.setLastName(normalize(donor.getLastName()));
        donor.setDonorNumber(normalizeUpper(donor.getDonorNumber()));
        donor.setBloodGroup(normalizeUpper(donor.getBloodGroup()));
        donor.setPhone(normalize(donor.getPhone()));
    }
}
