package kigali.blood.registry.services;

import kigali.blood.registry.models.DonationStatus;
import kigali.blood.registry.repositories.BloodUnitRepository;
import kigali.blood.registry.repositories.CollectionOfficerRepository;
import kigali.blood.registry.repositories.CollectionSiteRepository;
import kigali.blood.registry.repositories.DonationRepository;
import kigali.blood.registry.repositories.DonorRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.LinkedHashMap;

@Service
@RequiredArgsConstructor
public class DashboardService {

    private final DonorRepository donorRepo;

    private final CollectionOfficerRepository collectionOfficerRepo;

    private final CollectionSiteRepository collectionSiteRepo;

    private final DonationRepository donationRepo;

    private final BloodUnitRepository bloodUnitRepo;

    // Bonus: a LinkedHashMap keeps the keys in this order in the JSON
    public LinkedHashMap<String, Long> getSummary() {

        LinkedHashMap<String, Long> summary = new LinkedHashMap<>();

        summary.put("donors", donorRepo.count());
        summary.put("collectionOfficers", collectionOfficerRepo.count());
        summary.put("freeCollectionSites", collectionSiteRepo.countFreeCollectionSites());
        summary.put("donationsToday", donationRepo.countByDonationDate(LocalDate.now()));
        summary.put("pledged", donationRepo.countByStatus(DonationStatus.PLEDGED));
        summary.put("bloodUnits", bloodUnitRepo.count());

        return summary;
    }
}
