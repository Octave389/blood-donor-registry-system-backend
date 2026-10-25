package kigali.blood.registry.services;

import jakarta.validation.Validator;
import kigali.blood.registry.models.CollectionOfficer;
import kigali.blood.registry.models.CollectionSite;
import kigali.blood.registry.models.DonationType;
import kigali.blood.registry.repositories.CollectionOfficerRepository;
import kigali.blood.registry.repositories.CollectionSiteRepository;
import kigali.blood.registry.repositories.DonationRepository;
import kigali.blood.registry.repositories.DonationTypeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static kigali.blood.registry.utils.Validations.firstViolation;
import static kigali.blood.registry.utils.Validations.normalize;

@Service
@RequiredArgsConstructor
public class CollectionOfficerService {

    public static final String SAVED = "Collection officer saved successfully";
    public static final String UPDATED = "Collection officer updated successfully";
    public static final String DELETED = "Collection officer deleted successfully";
    public static final String NOT_FOUND = "The collection officer with that id does not exist";
    public static final String SITE_TAKEN = "That collection site is taken by another collection officer";
    public static final String HAS_DONATIONS = "That collection officer has donations, delete them first";
    public static final String TYPE_ADDED = "Donation type added to the collection officer";
    public static final String ALREADY_HAS_TYPE = "The collection officer already has that donation type";
    public static final String SITE_CHANGED = "Collection site changed successfully";
    public static final String SITE_NUMBER_NOT_FOUND = "The collection site with that site number does not exist";

    private final CollectionOfficerRepository collectionOfficerRepo;

    private final CollectionSiteRepository collectionSiteRepo;

    private final DonationTypeRepository donationTypeRepo;

    private final DonationRepository donationRepo;

    private final Validator validator;

    @Transactional
    public String saveCollectionOfficer(CollectionOfficer officer) {

        normalizeFields(officer);

        String error = firstViolation(validator, officer);

        if (error != null) {
            return error;
        }

        error = resolveCollectionSite(officer, null);

        if (error != null) {
            return error;
        }

        error = resolveDonationTypes(officer);

        if (error != null) {
            return error;
        }

        officer.setId(null);
        collectionOfficerRepo.save(officer);

        return SAVED;
    }

    @Transactional
    public String updateCollectionOfficer(UUID id, CollectionOfficer officer) {

        CollectionOfficer existing = collectionOfficerRepo.findById(id).orElse(null);

        if (existing == null) {
            return NOT_FOUND;
        }

        normalizeFields(officer);

        String error = firstViolation(validator, officer);

        if (error != null) {
            return error;
        }

        // the site and the donation types are only replaced when the body sends them
        if (officer.getCollectionSite() != null) {

            error = resolveCollectionSite(officer, id);

            if (error != null) {
                return error;
            }

            existing.setCollectionSite(officer.getCollectionSite());
        }

        if (officer.getDonationTypes() != null) {

            error = resolveDonationTypes(officer);

            if (error != null) {
                return error;
            }

            existing.getDonationTypes().clear();
            existing.getDonationTypes().addAll(officer.getDonationTypes());
        }

        existing.setFirstName(officer.getFirstName());
        existing.setLastName(officer.getLastName());
        existing.setPhone(officer.getPhone());
        collectionOfficerRepo.save(existing);

        return UPDATED;
    }

    public List<CollectionOfficer> getAllCollectionOfficers() {
        return collectionOfficerRepo.findAll();
    }

    public Optional<CollectionOfficer> getCollectionOfficerById(UUID id) {
        return collectionOfficerRepo.findById(id);
    }

    // C1
    public List<CollectionOfficer> getCollectionOfficersByDonationType(String name) {
        return collectionOfficerRepo.findOfficersByDonationType(name.trim());
    }

    // D3: CollectionOfficer owns the join table, so adding to its list writes one new row and keeps the others
    @Transactional
    public String addDonationType(UUID collectionOfficerId, UUID donationTypeId) {

        CollectionOfficer officer = collectionOfficerRepo.findById(collectionOfficerId).orElse(null);

        if (officer == null) {
            return NOT_FOUND;
        }

        DonationType donationType = donationTypeRepo.findById(donationTypeId).orElse(null);

        if (donationType == null) {
            return DonationTypeService.NOT_FOUND;
        }

        boolean alreadyHeld = officer.getDonationTypes().stream()
                .anyMatch(held -> held.getId().equals(donationTypeId));

        if (alreadyHeld) {
            return ALREADY_HAS_TYPE;
        }

        officer.getDonationTypes().add(donationType);
        collectionOfficerRepo.save(officer);

        return TYPE_ADDED;
    }

    // D4: the officer holds collection_site_id, so pointing it at the new site frees the old one
    @Transactional
    public String changeCollectionSite(UUID collectionOfficerId, int siteNumber) {

        CollectionOfficer officer = collectionOfficerRepo.findById(collectionOfficerId).orElse(null);

        if (officer == null) {
            return NOT_FOUND;
        }

        CollectionSite site = collectionSiteRepo.findBySiteNumber(siteNumber).orElse(null);

        if (site == null) {
            return SITE_NUMBER_NOT_FOUND;
        }

        if (collectionOfficerRepo.existsByCollectionSiteIdAndIdNot(site.getId(), collectionOfficerId)) {
            return SITE_TAKEN;
        }

        officer.setCollectionSite(site);
        collectionOfficerRepo.save(officer);

        return SITE_CHANGED;
    }

    @Transactional
    public String deleteCollectionOfficer(UUID id) {

        CollectionOfficer existing = collectionOfficerRepo.findById(id).orElse(null);

        if (existing == null) {
            return NOT_FOUND;
        }

        // donations keep the officer who handled them, so that history has to go first
        if (donationRepo.existsByCollectionOfficerId(id)) {
            return HAS_DONATIONS;
        }

        // the officer owns the join table, so Hibernate also removes its donation type rows
        collectionOfficerRepo.delete(existing);

        return DELETED;
    }

    private void normalizeFields(CollectionOfficer officer) {
        officer.setFirstName(normalize(officer.getFirstName()));
        officer.setLastName(normalize(officer.getLastName()));
        officer.setPhone(normalize(officer.getPhone()));
    }

    // currentOfficerId is null on save and the officer's own id on update
    private String resolveCollectionSite(CollectionOfficer officer, UUID currentOfficerId) {

        if (officer.getCollectionSite() == null) {
            return null;
        }

        UUID siteId = officer.getCollectionSite().getId();

        if (siteId == null) {
            return "Collection site id is required";
        }

        CollectionSite site = collectionSiteRepo.findById(siteId).orElse(null);

        if (site == null) {
            return CollectionSiteService.NOT_FOUND;
        }

        boolean taken = currentOfficerId == null
                ? collectionOfficerRepo.existsByCollectionSiteId(siteId)
                : collectionOfficerRepo.existsByCollectionSiteIdAndIdNot(siteId, currentOfficerId);

        if (taken) {
            return SITE_TAKEN;
        }

        officer.setCollectionSite(site);

        return null;
    }

    // swaps the {"id": ...} stubs from the body for the stored types, dropping repeats
    private String resolveDonationTypes(CollectionOfficer officer) {

        List<DonationType> found = new ArrayList<>();

        if (officer.getDonationTypes() != null) {

            for (DonationType item : officer.getDonationTypes()) {

                if (item == null || item.getId() == null) {
                    return "Donation type id is required";
                }

                DonationType donationType = donationTypeRepo.findById(item.getId()).orElse(null);

                if (donationType == null) {
                    return DonationTypeService.NOT_FOUND;
                }

                if (!found.contains(donationType)) {
                    found.add(donationType);
                }
            }
        }

        officer.setDonationTypes(found);

        return null;
    }
}
