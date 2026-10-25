package kigali.blood.registry.services;

import jakarta.validation.Validator;
import kigali.blood.registry.models.BloodUnit;
import kigali.blood.registry.models.Donation;
import kigali.blood.registry.repositories.BloodUnitRepository;
import kigali.blood.registry.repositories.DonationRepository;
import kigali.blood.registry.repositories.DonorRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static kigali.blood.registry.models.DonationStatus.COLLECTED;
import static kigali.blood.registry.utils.Validations.firstViolation;
import static kigali.blood.registry.utils.Validations.normalize;
import static kigali.blood.registry.utils.Validations.normalizeUpper;

@Service
@RequiredArgsConstructor
public class BloodUnitService {

    public static final String SAVED = "Blood unit saved successfully";
    public static final String UPDATED = "Blood unit updated successfully";
    public static final String DELETED = "Blood unit deleted successfully";
    public static final String NOT_FOUND = "The blood unit with that id does not exist";
    public static final String ONLY_COLLECTED = "Blood units are only for COLLECTED donations";
    public static final String DONOR_NUMBER_NOT_FOUND = "The donor with that donor number does not exist";

    private final BloodUnitRepository bloodUnitRepo;

    private final DonationRepository donationRepo;

    private final DonorRepository donorRepo;

    private final Validator validator;

    // E1
    @Transactional
    public String saveBloodUnit(UUID donationId, BloodUnit bloodUnit) {

        Donation donation = donationRepo.findById(donationId).orElse(null);

        if (donation == null) {
            return DonationService.NOT_FOUND;
        }

        if (donation.getStatus() != COLLECTED) {
            return ONLY_COLLECTED;
        }

        normalizeFields(bloodUnit);

        String error = firstViolation(validator, bloodUnit);

        if (error != null) {
            return error;
        }

        bloodUnit.setId(null);
        bloodUnit.setDonation(donation);
        bloodUnit.setLabelledDate(LocalDate.now());
        bloodUnitRepo.save(bloodUnit);

        return SAVED;
    }

    @Transactional
    public String updateBloodUnit(UUID id, BloodUnit bloodUnit) {

        BloodUnit existing = bloodUnitRepo.findById(id).orElse(null);

        if (existing == null) {
            return NOT_FOUND;
        }

        normalizeFields(bloodUnit);

        String error = firstViolation(validator, bloodUnit);

        if (error != null) {
            return error;
        }

        // the donation it came from and the day it was labelled do not change
        existing.setComponent(bloodUnit.getComponent());
        existing.setStorageNote(bloodUnit.getStorageNote());
        existing.setVolumeMl(bloodUnit.getVolumeMl());
        bloodUnitRepo.save(existing);

        return UPDATED;
    }

    public List<BloodUnit> getAllBloodUnits() {
        return bloodUnitRepo.findAll();
    }

    public Optional<BloodUnit> getBloodUnitById(UUID id) {
        return bloodUnitRepo.findById(id);
    }

    // E2: empty means no donor has that number; an empty list means the donor has no units yet
    public Optional<List<BloodUnit>> getBloodUnitsOfDonor(String donorNumber) {

        String number = normalizeUpper(donorNumber);

        if (number == null || !donorRepo.existsByDonorNumber(number)) {
            return Optional.empty();
        }

        return Optional.of(bloodUnitRepo.findBloodUnitsOfDonor(number));
    }

    // E3
    @Transactional
    public String deleteBloodUnit(UUID id) {

        if (!bloodUnitRepo.existsById(id)) {
            return NOT_FOUND;
        }

        bloodUnitRepo.deleteById(id);

        return DELETED;
    }

    private void normalizeFields(BloodUnit bloodUnit) {
        bloodUnit.setComponent(normalize(bloodUnit.getComponent()));
        bloodUnit.setStorageNote(normalize(bloodUnit.getStorageNote()));
    }
}
