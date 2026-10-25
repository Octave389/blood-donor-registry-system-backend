package kigali.blood.registry;

import com.fasterxml.jackson.databind.ObjectMapper;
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
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

// Each test talks to the real controllers over MockMvc; every request commits like it would in
// production, and the tables are emptied before each test.
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public abstract class ApiTestSupport {

    protected static final UUID UNKNOWN_ID = UUID.fromString("00000000-0000-0000-0000-000000000000");

    @Autowired
    protected MockMvc mockMvc;

    @Autowired
    protected ObjectMapper objectMapper;

    @Autowired
    protected DonationTypeRepository donationTypeRepo;

    @Autowired
    protected CollectionSiteRepository collectionSiteRepo;

    @Autowired
    protected CollectionOfficerRepository collectionOfficerRepo;

    @Autowired
    protected DonorRepository donorRepo;

    @Autowired
    protected DonationRepository donationRepo;

    @Autowired
    protected BloodUnitRepository bloodUnitRepo;

    @BeforeEach
    void emptyTables() {
        // children first, so no foreign key points at a row that is already gone
        bloodUnitRepo.deleteAll();
        donationRepo.deleteAll();
        collectionOfficerRepo.deleteAll();
        donorRepo.deleteAll();
        collectionSiteRepo.deleteAll();
        donationTypeRepo.deleteAll();
    }

    protected ResultActions postJson(String url, Object body) throws Exception {
        return mockMvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(body)));
    }

    protected ResultActions putJson(String url, Object body) throws Exception {
        return mockMvc.perform(put(url).contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(body)));
    }

    // the {"id": "..."} shape a client sends to point at another record
    protected static Map<String, Object> ref(UUID id) {
        return Map.of("id", id.toString());
    }

    protected static String future(int days) {
        return LocalDate.now().plusDays(days).toString();
    }

    protected DonationType donationType(String name) {
        DonationType donationType = new DonationType();
        donationType.setName(name);
        return donationTypeRepo.save(donationType);
    }

    protected CollectionSite collectionSite(int siteNumber, String name) {
        CollectionSite site = new CollectionSite();
        site.setSiteNumber(siteNumber);
        site.setName(name);
        return collectionSiteRepo.save(site);
    }

    protected CollectionOfficer collectionOfficer(String firstName, String lastName, CollectionSite site,
                                                  DonationType... donationTypes) {
        CollectionOfficer officer = new CollectionOfficer();
        officer.setFirstName(firstName);
        officer.setLastName(lastName);
        officer.setPhone("0788000000");
        officer.setCollectionSite(site);
        officer.setDonationTypes(new ArrayList<>(List.of(donationTypes)));
        return collectionOfficerRepo.save(officer);
    }

    protected Donor donor(String firstName, String lastName, String donorNumber, String bloodGroup) {
        Donor donor = new Donor();
        donor.setFirstName(firstName);
        donor.setLastName(lastName);
        donor.setDonorNumber(donorNumber);
        donor.setBloodGroup(bloodGroup);
        donor.setPhone("0781000000");
        return donorRepo.save(donor);
    }

    protected Donation donation(LocalDate date, Donor donor, CollectionOfficer officer, DonationStatus status) {
        Donation donation = new Donation();
        donation.setDonationDate(date);
        donation.setDonor(donor);
        donation.setCollectionOfficer(officer);
        donation.setStatus(status);
        donation.setLocation("Kigali Central Site");
        return donationRepo.save(donation);
    }

    protected BloodUnit bloodUnit(Donation donation, String component, LocalDate labelledDate) {
        BloodUnit bloodUnit = new BloodUnit();
        bloodUnit.setDonation(donation);
        bloodUnit.setComponent(component);
        bloodUnit.setStorageNote("Stored in fridge B");
        bloodUnit.setVolumeMl(450);
        bloodUnit.setLabelledDate(labelledDate);
        return bloodUnitRepo.save(bloodUnit);
    }
}
