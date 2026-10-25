package kigali.blood.registry.repositories;

import kigali.blood.registry.models.DonationType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface DonationTypeRepository extends JpaRepository<DonationType, UUID> {

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCaseAndIdNot(String name, UUID id);

    // C3 (JPQL): IS EMPTY tests the officers collection itself, nothing is counted
    @Query("SELECT t FROM DonationType t WHERE t.officers IS EMPTY ORDER BY t.name ASC")
    List<DonationType> findUnusedDonationTypes();
}
