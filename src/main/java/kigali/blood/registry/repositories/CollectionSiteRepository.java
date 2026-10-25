package kigali.blood.registry.repositories;

import kigali.blood.registry.models.CollectionSite;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface CollectionSiteRepository extends JpaRepository<CollectionSite, UUID> {

    boolean existsBySiteNumber(int siteNumber);

    boolean existsBySiteNumberAndIdNot(int siteNumber, UUID id);
}
