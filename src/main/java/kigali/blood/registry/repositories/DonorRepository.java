package kigali.blood.registry.repositories;

import kigali.blood.registry.models.Donor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface DonorRepository extends JpaRepository<Donor, UUID> {

    // B1 (DERIVED): case-insensitive blood group, sorted by last name
    List<Donor> findByBloodGroupIgnoreCaseOrderByLastNameAsc(String bloodGroup);

    boolean existsByDonorNumber(String donorNumber);

    boolean existsByDonorNumberAndIdNot(String donorNumber, UUID id);

    // C4 (JPQL): Donor keeps no list of donations, so the query starts at Donation and walks the
    // single-valued paths; DISTINCT keeps a donor with several donations from appearing twice
    @Query("SELECT DISTINCT d.donor FROM Donation d "
            + "WHERE d.collectionOfficer.id = :collectionOfficerId "
            + "ORDER BY d.donor.lastName ASC, d.donor.firstName ASC")
    List<Donor> findDonorsOfCollectionOfficer(@Param("collectionOfficerId") UUID collectionOfficerId);
}
