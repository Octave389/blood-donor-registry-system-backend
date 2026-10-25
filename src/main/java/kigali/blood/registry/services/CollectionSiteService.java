package kigali.blood.registry.services;

import jakarta.validation.Validator;
import kigali.blood.registry.models.CollectionSite;
import kigali.blood.registry.repositories.CollectionOfficerRepository;
import kigali.blood.registry.repositories.CollectionSiteRepository;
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
public class CollectionSiteService {

    public static final String SAVED = "Collection site saved successfully";
    public static final String UPDATED = "Collection site updated successfully";
    public static final String DELETED = "Collection site deleted successfully";
    public static final String NOT_FOUND = "The collection site with that id does not exist";
    public static final String SITE_NUMBER_TAKEN = "A collection site with that site number already exists";
    public static final String TAKEN_BY_OFFICER = "That collection site is taken by a collection officer, move the officer first";

    private final CollectionSiteRepository collectionSiteRepo;

    private final CollectionOfficerRepository collectionOfficerRepo;

    private final Validator validator;

    @Transactional
    public String saveCollectionSite(CollectionSite collectionSite) {
        String error = normalizeAndValidate(collectionSite, null);

        if (error != null) {
            return error;
        }

        collectionSite.setId(null);
        collectionSiteRepo.save(collectionSite);

        return SAVED;
    }

    @Transactional
    public String updateCollectionSite(UUID id, CollectionSite collectionSite) {
        CollectionSite existing = collectionSiteRepo.findById(id).orElse(null);

        if (existing == null) {
            return NOT_FOUND;
        }

        String error = normalizeAndValidate(collectionSite, id);

        if (error != null) {
            return error;
        }

        existing.setSiteNumber(collectionSite.getSiteNumber());
        existing.setName(collectionSite.getName());
        collectionSiteRepo.save(existing);

        return UPDATED;
    }

    public List<CollectionSite> getAllCollectionSites() {
        return collectionSiteRepo.findAll();
    }

    public Optional<CollectionSite> getCollectionSiteById(UUID id) {
        return collectionSiteRepo.findById(id);
    }

    public List<CollectionSite> getFreeCollectionSites() {
        return collectionSiteRepo.findFreeCollectionSites();
    }

    @Transactional
    public String deleteCollectionSite(UUID id) {
        CollectionSite existing = collectionSiteRepo.findById(id).orElse(null);

        if (existing == null) {
            return NOT_FOUND;
        }

        if (collectionOfficerRepo.existsByCollectionSiteId(id)) {
            return TAKEN_BY_OFFICER;
        }

        collectionSiteRepo.delete(existing);

        return DELETED;
    }

    private String normalizeAndValidate(CollectionSite collectionSite, UUID currentId) {
        collectionSite.setName(normalize(collectionSite.getName()));

        String error = firstViolation(validator, collectionSite);

        if (error != null) {
            return error;
        }

        boolean numberTaken = currentId == null
                ? collectionSiteRepo.existsBySiteNumber(collectionSite.getSiteNumber())
                : collectionSiteRepo.existsBySiteNumberAndIdNot(collectionSite.getSiteNumber(), currentId);

        return numberTaken ? SITE_NUMBER_TAKEN : null;
    }
}
