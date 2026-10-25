package kigali.blood.registry.repositories;

import kigali.blood.registry.models.CollectionOfficer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface CollectionOfficerRepository extends JpaRepository<CollectionOfficer, UUID> {

    boolean existsByCollectionSiteId(UUID collectionSiteId);

    boolean existsByCollectionSiteIdAndIdNot(UUID collectionSiteId, UUID id);

    // C1 (JPQL): donationTypes is a collection, so it needs a real JOIN; LOWER on both sides ignores case
    @Query("SELECT DISTINCT o FROM CollectionOfficer o JOIN o.donationTypes t "
            + "WHERE LOWER(t.name) = LOWER(:name) "
            + "ORDER BY o.lastName ASC, o.firstName ASC")
    List<CollectionOfficer> findOfficersByDonationType(@Param("name") String name);
}
