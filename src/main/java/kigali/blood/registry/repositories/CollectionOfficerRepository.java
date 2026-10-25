package kigali.blood.registry.repositories;

import kigali.blood.registry.models.CollectionOfficer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface CollectionOfficerRepository extends JpaRepository<CollectionOfficer, UUID> {

    boolean existsByCollectionSiteId(UUID collectionSiteId);

    boolean existsByCollectionSiteIdAndIdNot(UUID collectionSiteId, UUID id);
}
