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

    List<Donation> findByStatusOrderByDonationDateAsc(DonationStatus status);

    List<Donation> findByDonationDateBetweenOrderByDonationDateAsc(LocalDate start, LocalDate end);

    boolean existsByCollectionOfficerIdAndDonationDateAndStatusNot(UUID collectionOfficerId, LocalDate donationDate,
                                                                   DonationStatus status);

    boolean existsByDonorId(UUID donorId);

    boolean existsByCollectionOfficerId(UUID collectionOfficerId);

    long countByDonationDate(LocalDate donationDate);

    long countByStatus(DonationStatus status);

    @Query("SELECT d.status, COUNT(d) FROM Donation d "
            + "GROUP BY d.status "
            + "ORDER BY COUNT(d) DESC, d.status ASC")
    List<Object[]> countDonationsPerStatus();

    @Modifying(clearAutomatically = true)
    @Query("UPDATE Donation d SET d.status = kigali.blood.registry.models.DonationStatus.DEFERRED "
            + "WHERE d.collectionOfficer.id = :collectionOfficerId "
            + "AND d.donationDate = :date "
            + "AND d.status <> kigali.blood.registry.models.DonationStatus.COLLECTED")
    int cancelDay(@Param("collectionOfficerId") UUID collectionOfficerId, @Param("date") LocalDate date);
}
