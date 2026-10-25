package kigali.blood.registry.repositories;

import kigali.blood.registry.models.Donation;
import kigali.blood.registry.models.DonationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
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
}
