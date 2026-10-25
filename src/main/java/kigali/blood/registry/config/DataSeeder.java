package kigali.blood.registry.config;

import kigali.blood.registry.models.BloodUnit;
import kigali.blood.registry.models.CollectionOfficer;
import kigali.blood.registry.models.CollectionSite;
import kigali.blood.registry.models.Donation;
import kigali.blood.registry.models.DonationStatus;
import kigali.blood.registry.models.DonationType;
import kigali.blood.registry.models.Donor;
import kigali.blood.registry.repositories.BloodUnitRepository;
import kigali.blood.registry.repositories.CollectionOfficerRepository;
import kigali.blood.registry.repositories.CollectionSiteRepository;
import kigali.blood.registry.repositories.DonationRepository;
import kigali.blood.registry.repositories.DonationTypeRepository;
import kigali.blood.registry.repositories.DonorRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static kigali.blood.registry.models.DonationStatus.COLLECTED;
import static kigali.blood.registry.models.DonationStatus.DEFERRED;
import static kigali.blood.registry.models.DonationStatus.PLEDGED;
import static kigali.blood.registry.models.DonationStatus.SCREENED;

// Loads the "Step 0" dataset of the specification into an EMPTY database. It only runs with the
// "seed" profile (mvnw spring-boot:run -Dspring-boot.run.profiles=seed). It writes through the
// repositories on purpose: the dataset holds past donations such as 2026-10-20, which the API
// itself refuses once the D1 rules are in place.
@Slf4j
@Component
@Profile("seed")
@RequiredArgsConstructor
public class DataSeeder implements CommandLineRunner {

    private final DonationTypeRepository donationTypeRepo;

    private final CollectionSiteRepository collectionSiteRepo;

    private final CollectionOfficerRepository collectionOfficerRepo;

    private final DonorRepository donorRepo;

    private final DonationRepository donationRepo;

    private final BloodUnitRepository bloodUnitRepo;

    @Override
    @Transactional
    public void run(String... args) {

        long existingRows = donationTypeRepo.count() + collectionSiteRepo.count() + collectionOfficerRepo.count()
                + donorRepo.count() + donationRepo.count() + bloodUnitRepo.count();

        if (existingRows > 0) {
            log.info("Seed skipped: the database already holds data");
            return;
        }

        DonationType wholeBlood = donationType("Whole Blood");
        DonationType plasma = donationType("Plasma");
        DonationType platelets = donationType("Platelets");
        donationType("Double Red Cells"); // held by no officer (C3)

        CollectionSite site1 = collectionSite(1, "Kigali Central Site");
        CollectionSite site2 = collectionSite(2, "Huye Regional Site");
        CollectionSite site3 = collectionSite(3, "Musanze Regional Site");
        collectionSite(4, "Rubavu Regional Site"); // stays unassigned (C2)

        // one officer with 2 donation types, the others with 1
        CollectionOfficer aline = collectionOfficer("Aline", "Mukamana", "0788123401", site1, wholeBlood, plasma);
        CollectionOfficer eric = collectionOfficer("Eric", "Niyonzima", "0788123402", site2, wholeBlood);
        CollectionOfficer grace = collectionOfficer("Grace", "Uwimana", "0788123403", site3, platelets);

        // three donors share O+; DN-00917 is the donor tracked through the queries
        Donor jeanPaul = donor("Jean Paul", "Ndayisaba", "DN-00917", "O+", "0781000917");
        Donor divine = donor("Divine", "Ingabire", "DN-00918", "O+", "0781000918");
        Donor patrick = donor("Patrick", "Mugisha", "DN-00919", "A+", "0781000919");
        Donor claudine = donor("Claudine", "Uwera", "DN-00920", "B-", "0781000920");
        Donor samuel = donor("Samuel", "Habimana", "DN-00921", "O+", "0781000921");

        // 10 donations over Oct/Nov 2026 with all four statuses; DN-00917 has 3 donations and
        // Aline has 2 donations on 2026-10-20, one of them DEFERRED
        Donation first = donation("2026-10-05", jeanPaul, aline, COLLECTED, "Kigali Central Site");
        Donation second = donation("2026-10-12", divine, eric, COLLECTED, "Huye Regional Site");
        Donation third = donation("2026-10-15", jeanPaul, grace, COLLECTED, "Musanze Regional Site");
        donation("2026-10-20", patrick, aline, DEFERRED, "Kigali Central Site");
        donation("2026-10-20", claudine, aline, PLEDGED, "Kigali Central Site");
        donation("2026-10-28", samuel, eric, SCREENED, "University of Rwanda Huye Campus");
        donation("2026-11-03", divine, grace, PLEDGED, "Musanze Regional Site");
        donation("2026-11-10", samuel, grace, PLEDGED, "Musanze Market Blood Drive");
        donation("2026-11-17", jeanPaul, aline, PLEDGED, "Kigali Convention Centre Blood Drive");
        donation("2026-11-24", patrick, eric, SCREENED, "Huye Regional Site");

        // blood units of the COLLECTED donations, labelled on the day the blood was taken;
        // DN-00917's units come from two different donations (E2)
        bloodUnit(first, "Whole blood", "Stored in fridge B", 450);
        bloodUnit(third, "Plasma", "Frozen at -30C in freezer 2", 250);
        bloodUnit(second, "Platelets", "Kept on the agitator at 22C", 300);

        log.info("Seed loaded: {} donation types, {} collection sites, {} collection officers, {} donors, "
                        + "{} donations, {} blood units",
                donationTypeRepo.count(), collectionSiteRepo.count(), collectionOfficerRepo.count(),
                donorRepo.count(), donationRepo.count(), bloodUnitRepo.count());
    }

    private DonationType donationType(String name) {
        DonationType donationType = new DonationType();
        donationType.setName(name);
        return donationTypeRepo.save(donationType);
    }

    private CollectionSite collectionSite(int siteNumber, String name) {
        CollectionSite site = new CollectionSite();
        site.setSiteNumber(siteNumber);
        site.setName(name);
        return collectionSiteRepo.save(site);
    }

    private CollectionOfficer collectionOfficer(String firstName, String lastName, String phone,
                                                CollectionSite site, DonationType... donationTypes) {
        CollectionOfficer officer = new CollectionOfficer();
        officer.setFirstName(firstName);
        officer.setLastName(lastName);
        officer.setPhone(phone);
        officer.setCollectionSite(site);
        officer.setDonationTypes(new ArrayList<>(List.of(donationTypes)));
        return collectionOfficerRepo.save(officer);
    }

    private Donor donor(String firstName, String lastName, String donorNumber, String bloodGroup, String phone) {
        Donor donor = new Donor();
        donor.setFirstName(firstName);
        donor.setLastName(lastName);
        donor.setDonorNumber(donorNumber);
        donor.setBloodGroup(bloodGroup);
        donor.setPhone(phone);
        return donorRepo.save(donor);
    }

    private Donation donation(String date, Donor donor, CollectionOfficer officer, DonationStatus status,
                              String location) {
        Donation donation = new Donation();
        donation.setDonationDate(LocalDate.parse(date));
        donation.setDonor(donor);
        donation.setCollectionOfficer(officer);
        donation.setStatus(status);
        donation.setLocation(location);
        return donationRepo.save(donation);
    }

    private void bloodUnit(Donation donation, String component, String storageNote, int volumeMl) {
        BloodUnit bloodUnit = new BloodUnit();
        bloodUnit.setDonation(donation);
        bloodUnit.setComponent(component);
        bloodUnit.setStorageNote(storageNote);
        bloodUnit.setVolumeMl(volumeMl);
        bloodUnit.setLabelledDate(donation.getDonationDate());
        bloodUnitRepo.save(bloodUnit);
    }
}
