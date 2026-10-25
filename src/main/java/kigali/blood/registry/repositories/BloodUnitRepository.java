package kigali.blood.registry.repositories;

import kigali.blood.registry.models.BloodUnit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface BloodUnitRepository extends JpaRepository<BloodUnit, UUID> {

    boolean existsByDonationId(UUID donationId);

    @Query("SELECT b FROM BloodUnit b "
            + "WHERE b.donation.donor.donorNumber = :donorNumber "
            + "ORDER BY b.labelledDate DESC")
    List<BloodUnit> findBloodUnitsOfDonor(@Param("donorNumber") String donorNumber);
}
