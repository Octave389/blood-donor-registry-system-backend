package kigali.blood.registry.controllers;

import kigali.blood.registry.models.CollectionSite;
import kigali.blood.registry.services.CollectionSiteService;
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
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;
import java.util.UUID;

@RestController
@RequestMapping({"/api/collection-sites", "/api/collection-site"})
@RequiredArgsConstructor
public class CollectionSiteController {

    private final CollectionSiteService collectionSiteService;

    @PostMapping("/save")
    public ResponseEntity<?> saveCollectionSite(@RequestBody CollectionSite collectionSite) {

        String message = collectionSiteService.saveCollectionSite(collectionSite);

        if (message.equals(CollectionSiteService.SAVED)) {
            return ApiResponses.message(message, HttpStatus.CREATED);
        } else if (message.equals(CollectionSiteService.SITE_NUMBER_TAKEN)) {
            return ApiResponses.message(message, HttpStatus.CONFLICT);
        } else {
            return ApiResponses.message(message, HttpStatus.BAD_REQUEST);
        }
    }

    @GetMapping("/all")
    public ResponseEntity<?> getAllCollectionSites() {
        return ResponseEntity.ok(collectionSiteService.getAllCollectionSites());
    }

    // C2
    @GetMapping("/free")
    public ResponseEntity<?> getFreeCollectionSites() {
        return ResponseEntity.ok(collectionSiteService.getFreeCollectionSites());
    }

    @GetMapping("/{collectionSiteId}")
    public ResponseEntity<?> getCollectionSiteById(@PathVariable UUID collectionSiteId) {

        Optional<CollectionSite> collectionSite = collectionSiteService.getCollectionSiteById(collectionSiteId);

        if (collectionSite.isPresent()) {
            return ResponseEntity.ok(collectionSite.get());
        } else {
            return ApiResponses.message(CollectionSiteService.NOT_FOUND, HttpStatus.NOT_FOUND);
        }
    }

    @PutMapping("/update/{collectionSiteId}")
    public ResponseEntity<?> updateCollectionSite(@PathVariable UUID collectionSiteId,
                                                  @RequestBody CollectionSite collectionSite) {

        String message = collectionSiteService.updateCollectionSite(collectionSiteId, collectionSite);

        if (message.equals(CollectionSiteService.UPDATED)) {
            return ApiResponses.message(message, HttpStatus.OK);
        } else if (message.equals(CollectionSiteService.NOT_FOUND)) {
            return ApiResponses.message(message, HttpStatus.NOT_FOUND);
        } else if (message.equals(CollectionSiteService.SITE_NUMBER_TAKEN)) {
            return ApiResponses.message(message, HttpStatus.CONFLICT);
        } else {
            return ApiResponses.message(message, HttpStatus.BAD_REQUEST);
        }
    }

    @DeleteMapping("/delete/{collectionSiteId}")
    public ResponseEntity<?> deleteCollectionSite(@PathVariable UUID collectionSiteId) {

        String message = collectionSiteService.deleteCollectionSite(collectionSiteId);

        if (message.equals(CollectionSiteService.DELETED)) {
            return ApiResponses.message(message, HttpStatus.OK);
        } else if (message.equals(CollectionSiteService.NOT_FOUND)) {
            return ApiResponses.message(message, HttpStatus.NOT_FOUND);
        } else {
            return ApiResponses.message(message, HttpStatus.CONFLICT);
        }
    }
}
