package kigali.blood.registry.repositories;

import kigali.blood.registry.models.Donor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface DonorRepository extends JpaRepository<Donor, UUID> {

    // B1 (DERIVED): case-insensitive blood group, sorted by last name
    List<Donor> findByBloodGroupIgnoreCaseOrderByLastNameAsc(String bloodGroup);

    boolean existsByDonorNumber(String donorNumber);

    boolean existsByDonorNumberAndIdNot(String donorNumber, UUID id);
}
