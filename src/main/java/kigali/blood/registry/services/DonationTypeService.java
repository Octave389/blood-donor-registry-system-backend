package kigali.blood.registry.services;

import jakarta.validation.Validator;
import kigali.blood.registry.models.DonationType;
import kigali.blood.registry.repositories.DonationTypeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static kigali.blood.registry.utils.Validations.firstViolation;
import static kigali.blood.registry.utils.Validations.normalize;

@Service
@RequiredArgsConstructor
public class DonationTypeService {

    public static final String SAVED = "Donation type saved successfully";
    public static final String UPDATED = "Donation type updated successfully";
    public static final String DELETED = "Donation type deleted successfully";
    public static final String NOT_FOUND = "The donation type with that id does not exist";
    public static final String NAME_TAKEN = "A donation type with that name already exists";
    public static final String HELD_BY_OFFICERS = "That donation type is held by collection officers, remove it from them first";

    private final DonationTypeRepository donationTypeRepo;

    private final Validator validator;

    @Transactional
    public String saveDonationType(DonationType donationType) {
        String error = normalizeAndValidate(donationType, null);

        if (error != null) {
            return error;
        }

        donationType.setId(null);
        donationTypeRepo.save(donationType);

        return SAVED;
    }

    @Transactional
    public String updateDonationType(UUID id, DonationType donationType) {
        DonationType existing = donationTypeRepo.findById(id).orElse(null);

        if (existing == null) {
            return NOT_FOUND;
        }

        String error = normalizeAndValidate(donationType, id);

        if (error != null) {
            return error;
        }

        existing.setName(donationType.getName());
        donationTypeRepo.save(existing);

        return UPDATED;
    }

    public List<DonationType> getAllDonationTypes() {
        return donationTypeRepo.findAll();
    }

    public Optional<DonationType> getDonationTypeById(UUID id) {
        return donationTypeRepo.findById(id);
    }

    public List<DonationType> getUnusedDonationTypes() {
        return donationTypeRepo.findUnusedDonationTypes();
    }

    @Transactional
    public String deleteDonationType(UUID id) {
        DonationType existing = donationTypeRepo.findById(id).orElse(null);

        if (existing == null) {
            return NOT_FOUND;
        }

        if (!existing.getOfficers().isEmpty()) {
            return HELD_BY_OFFICERS;
        }

        donationTypeRepo.delete(existing);

        return DELETED;
    }

    private String normalizeAndValidate(DonationType donationType, UUID currentId) {
        donationType.setName(normalize(donationType.getName()));

        String error = firstViolation(validator, donationType);

        if (error != null) {
            return error;
        }

        boolean nameTaken = currentId == null
                ? donationTypeRepo.existsByNameIgnoreCase(donationType.getName())
                : donationTypeRepo.existsByNameIgnoreCaseAndIdNot(donationType.getName(), currentId);

        return nameTaken ? NAME_TAKEN : null;
    }
}
