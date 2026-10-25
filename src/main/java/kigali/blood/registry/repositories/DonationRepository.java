package kigali.blood.registry.repositories;

import kigali.blood.registry.models.Donation;
import kigali.blood.registry.models.DonationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Repository
public interface DonationRepository extends JpaRepository<Donation, UUID> {

    // B2 (DERIVED): enum parameter, earliest donation first
    List<Donation> findByStatusOrderByDonationDateAsc(DonationStatus status);

    // B3 (DERIVED): Between includes both end dates
    List<Donation> findByDonationDateBetweenOrderByDonationDateAsc(LocalDate start, LocalDate end);

    // D1: does the officer already hold that day with a donation that is not DEFERRED?
    boolean existsByCollectionOfficerIdAndDonationDateAndStatusNot(UUID collectionOfficerId, LocalDate donationDate,
                                                                   DonationStatus status);

    boolean existsByDonorId(UUID donorId);

    boolean existsByCollectionOfficerId(UUID collectionOfficerId);

    // dashboard
    long countByDonationDate(LocalDate donationDate);

    long countByStatus(DonationStatus status);

    // F1 (JPQL): one row per status that occurs, e.g. ["PLEDGED", 4]; a status nobody has forms no group
    @Query("SELECT d.status, COUNT(d) FROM Donation d "
            + "GROUP BY d.status "
            + "ORDER BY COUNT(d) DESC, d.status ASC")
    List<Object[]> countDonationsPerStatus();

    // F2 (JPQL): a single bulk UPDATE. COLLECTED donations keep their status, and rows that are already
    // DEFERRED are left out so the count only reports donations that really changed (a second call gives 0).
    @Modifying(clearAutomatically = true)
    @Query("UPDATE Donation d SET d.status = kigali.blood.registry.models.DonationStatus.DEFERRED "
            + "WHERE d.collectionOfficer.id = :collectionOfficerId "
            + "AND d.donationDate = :date "
            + "AND d.status NOT IN (kigali.blood.registry.models.DonationStatus.COLLECTED, "
            + "kigali.blood.registry.models.DonationStatus.DEFERRED)")
    int cancelDay(@Param("collectionOfficerId") UUID collectionOfficerId, @Param("date") LocalDate date);
}
