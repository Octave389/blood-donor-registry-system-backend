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

    // D4
    Optional<CollectionSite> findBySiteNumber(int siteNumber);

    // C2 (JPQL): a site is free when no officer points at it; CollectionSite has no officer list to test
    @Query("SELECT s FROM CollectionSite s "
            + "WHERE NOT EXISTS (SELECT o FROM CollectionOfficer o WHERE o.collectionSite = s) "
            + "ORDER BY s.siteNumber ASC")
    List<CollectionSite> findFreeCollectionSites();

    // dashboard: the same rule as C2, counted in the database instead of loading the sites
    @Query("SELECT COUNT(s) FROM CollectionSite s "
            + "WHERE NOT EXISTS (SELECT o FROM CollectionOfficer o WHERE o.collectionSite = s)")
    long countFreeCollectionSites();
}
