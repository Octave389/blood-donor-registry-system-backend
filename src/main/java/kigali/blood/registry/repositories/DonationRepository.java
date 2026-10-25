package kigali.blood.registry.repositories;

import kigali.blood.registry.models.Donation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface DonationRepository extends JpaRepository<Donation, UUID> {

    boolean existsByDonorId(UUID donorId);

    boolean existsByCollectionOfficerId(UUID collectionOfficerId);
}
