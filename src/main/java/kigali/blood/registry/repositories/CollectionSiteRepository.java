package kigali.blood.registry.repositories;

import kigali.blood.registry.models.CollectionSite;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface CollectionSiteRepository extends JpaRepository<CollectionSite, UUID> {

    boolean existsBySiteNumber(int siteNumber);

    boolean existsBySiteNumberAndIdNot(int siteNumber, UUID id);

    Optional<CollectionSite> findBySiteNumber(int siteNumber);

    @Query("SELECT s FROM CollectionSite s "
            + "WHERE NOT EXISTS (SELECT o FROM CollectionOfficer o WHERE o.collectionSite = s) "
            + "ORDER BY s.siteNumber ASC")
    List<CollectionSite> findFreeCollectionSites();

    @Query("SELECT COUNT(s) FROM CollectionSite s "
            + "WHERE NOT EXISTS (SELECT o FROM CollectionOfficer o WHERE o.collectionSite = s)")
    long countFreeCollectionSites();
}
