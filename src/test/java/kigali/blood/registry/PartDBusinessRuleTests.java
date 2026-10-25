package kigali.blood.registry;

import kigali.blood.registry.models.CollectionOfficer;
import kigali.blood.registry.models.CollectionSite;
import kigali.blood.registry.models.Donation;
import kigali.blood.registry.models.DonationStatus;
import kigali.blood.registry.models.DonationType;
import kigali.blood.registry.models.Donor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.LocalDate;
import java.util.Map;

import static kigali.blood.registry.models.DonationStatus.COLLECTED;
import static kigali.blood.registry.models.DonationStatus.DEFERRED;
import static kigali.blood.registry.models.DonationStatus.PLEDGED;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// D1-D4: business rules and the donation state machine
class PartDBusinessRuleTests extends ApiTestSupport {

    // ---------- D1 ----------

    @Test
    void d1_pastDate_returns400() throws Exception {

        Donor donor = donor("Jean Paul", "Ndayisaba", "DN-00917", "O+");
        CollectionOfficer officer = collectionOfficer("Aline", "Mukamana", null);

        postJson("/api/donations/save", Map.of("donationDate", LocalDate.now().minusDays(1).toString(),
                "donor", ref(donor.getId()), "collectionOfficer", ref(officer.getId())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Donation date cannot be in the past"));

        assertThat(donationRepo.count()).isZero();
    }

    @Test
    void d1_todayIsAllowed_andANewDonationAlwaysStartsPledged() throws Exception {

        Donor donor = donor("Jean Paul", "Ndayisaba", "DN-00917", "O+");
        CollectionOfficer officer = collectionOfficer("Aline", "Mukamana", null);

        postJson("/api/donations/save", Map.of("donationDate", LocalDate.now().toString(), "status", "COLLECTED",
                "donor", ref(donor.getId()), "collectionOfficer", ref(officer.getId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.message").value("Donation saved successfully"));

        assertThat(donationRepo.findAll().get(0).getStatus()).isEqualTo(PLEDGED);
    }

    @Test
    void d1_officerAlreadyBusyThatDay_returns409() throws Exception {

        CollectionOfficer officer = collectionOfficer("Aline", "Mukamana", null);
        Donor first = donor("Patrick", "Mugisha", "DN-00919", "A+");
        Donor second = donor("Claudine", "Uwera", "DN-00920", "B-");
        LocalDate day = LocalDate.now().plusDays(10);
        donation(day, first, officer, COLLECTED);

        postJson("/api/donations/save", Map.of("donationDate", day.toString(),
                "donor", ref(second.getId()), "collectionOfficer", ref(officer.getId())))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Collection officer already has a donation on that date"));
    }

    @Test
    void d1_aDeferredDonationFreesTheDay() throws Exception {

        CollectionOfficer officer = collectionOfficer("Aline", "Mukamana", null);
        Donor first = donor("Patrick", "Mugisha", "DN-00919", "A+");
        Donor second = donor("Claudine", "Uwera", "DN-00920", "B-");
        LocalDate day = LocalDate.now().plusDays(10);
        donation(day, first, officer, DEFERRED);

        postJson("/api/donations/save", Map.of("donationDate", day.toString(),
                "donor", ref(second.getId()), "collectionOfficer", ref(officer.getId())))
                .andExpect(status().isCreated());

        assertThat(donationRepo.count()).isEqualTo(2);
    }

    @Test
    void d1_putNeverChangesTheStatus_andRespectsTheBusyDayRule() throws Exception {

        CollectionOfficer officer = collectionOfficer("Aline", "Mukamana", null);
        Donor donor = donor("Jean Paul", "Ndayisaba", "DN-00917", "O+");
        Donation busy = donation(LocalDate.now().plusDays(4), donor, officer, PLEDGED);
        Donation moving = donation(LocalDate.now().plusDays(3), donor, officer, PLEDGED);

        putJson("/api/donations/update/" + moving.getId(), Map.of("donationDate", future(3), "status", "COLLECTED",
                "location", "Kigali Arena", "donor", ref(donor.getId()), "collectionOfficer", ref(officer.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Donation updated successfully"));

        mockMvc.perform(get("/api/donations/" + moving.getId()))
                .andExpect(jsonPath("$.status").value("PLEDGED"))
                .andExpect(jsonPath("$.location").value("Kigali Arena"));

        putJson("/api/donations/update/" + moving.getId(), Map.of("donationDate", busy.getDonationDate().toString(),
                "donor", ref(donor.getId()), "collectionOfficer", ref(officer.getId())))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Collection officer already has a donation on that date"));
    }

    @Test
    void d1_aPastDonationCanStillBeEditedIfItKeepsItsDate() throws Exception {

        CollectionOfficer officer = collectionOfficer("Aline", "Mukamana", null);
        Donor donor = donor("Jean Paul", "Ndayisaba", "DN-00917", "O+");
        Donation old = donation(LocalDate.now().minusDays(20), donor, officer, COLLECTED);

        putJson("/api/donations/update/" + old.getId(), Map.of("donationDate", old.getDonationDate().toString(),
                "location", "Corrected location", "donor", ref(donor.getId()), "collectionOfficer", ref(officer.getId())))
                .andExpect(status().isOk());

        putJson("/api/donations/update/" + old.getId(), Map.of("donationDate", LocalDate.now().minusDays(2).toString(),
                "donor", ref(donor.getId()), "collectionOfficer", ref(officer.getId())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Donation date cannot be in the past"));
    }

    // ---------- D2 ----------

    @ParameterizedTest(name = "{0} -> {1} answers {2}")
    @CsvSource({
            "PLEDGED,   SCREENED,  200",
            "PLEDGED,   DEFERRED,  200",
            "PLEDGED,   COLLECTED, 400",
            "PLEDGED,   PLEDGED,   400",
            "SCREENED,  COLLECTED, 200",
            "SCREENED,  DEFERRED,  200",
            "SCREENED,  PLEDGED,   400",
            "SCREENED,  SCREENED,  400",
            "COLLECTED, PLEDGED,   400",
            "COLLECTED, SCREENED,  400",
            "COLLECTED, DEFERRED,  400",
            "COLLECTED, COLLECTED, 400",
            "DEFERRED,  PLEDGED,   400",
            "DEFERRED,  SCREENED,  400",
            "DEFERRED,  COLLECTED, 400",
            "DEFERRED,  DEFERRED,  400"
    })
    void d2_transitionMatrix(DonationStatus from, DonationStatus to, int expectedStatus) throws Exception {

        Donation donation = donation(LocalDate.now().plusDays(1), donor("Jean Paul", "Ndayisaba", "DN-00917", "O+"),
                collectionOfficer("Aline", "Mukamana", null), from);

        String expectedMessage = expectedStatus == 200
                ? "Donation status updated successfully"
                : "Cannot change status from " + from + " to " + to;

        mockMvc.perform(patch("/api/donations/" + donation.getId() + "/status").param("status", to.name()))
                .andExpect(status().is(expectedStatus))
                .andExpect(jsonPath("$.message").value(expectedMessage));

        DonationStatus stored = donationRepo.findById(donation.getId()).orElseThrow().getStatus();
        assertThat(stored).isEqualTo(expectedStatus == 200 ? to : from);
    }

    @Test
    void d2_unknownDonation_returns404_andUnknownStatus_returns400() throws Exception {

        mockMvc.perform(patch("/api/donations/" + UNKNOWN_ID + "/status").param("status", "SCREENED"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("The donation with that id does not exist"));

        Donation donation = donation(LocalDate.now().plusDays(1), donor("Jean Paul", "Ndayisaba", "DN-00917", "O+"),
                collectionOfficer("Aline", "Mukamana", null), PLEDGED);

        mockMvc.perform(patch("/api/donations/" + donation.getId() + "/status").param("status", "DONE"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("status must be one of PLEDGED, SCREENED, COLLECTED, DEFERRED"));
    }

    // ---------- D3 ----------

    @Test
    void d3_addsTheTypeAndKeepsTheOthers_thenRefusesADuplicate() throws Exception {

        DonationType wholeBlood = donationType("Whole Blood");
        DonationType plasma = donationType("Plasma");
        CollectionOfficer officer = collectionOfficer("Eric", "Niyonzima", null, wholeBlood);

        mockMvc.perform(put("/api/collection-officers/" + officer.getId() + "/donation-types/" + plasma.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Donation type added to the collection officer"));

        mockMvc.perform(get("/api/collection-officers/" + officer.getId()))
                .andExpect(jsonPath("$.donationTypes.length()").value(2))
                .andExpect(jsonPath("$.donationTypes[0].name").value("Whole Blood"))
                .andExpect(jsonPath("$.donationTypes[1].name").value("Plasma"));

        mockMvc.perform(put("/api/collection-officers/" + officer.getId() + "/donation-types/" + plasma.getId()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("The collection officer already has that donation type"));
    }

    @Test
    void d3_unknownOfficerOrType_returns404() throws Exception {

        DonationType plasma = donationType("Plasma");
        CollectionOfficer officer = collectionOfficer("Eric", "Niyonzima", null);

        mockMvc.perform(put("/api/collection-officers/" + UNKNOWN_ID + "/donation-types/" + plasma.getId()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("The collection officer with that id does not exist"));

        mockMvc.perform(put("/api/collection-officers/" + officer.getId() + "/donation-types/" + UNKNOWN_ID))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("The donation type with that id does not exist"));
    }

    // ---------- D4 ----------

    @Test
    void d4_movesTheOfficer_andTheOldSiteBecomesFree() throws Exception {

        CollectionSite site1 = collectionSite(1, "Kigali Central Site");
        collectionSite(4, "Rubavu Regional Site");
        CollectionOfficer officer = collectionOfficer("Aline", "Mukamana", site1);

        mockMvc.perform(patch("/api/collection-officers/" + officer.getId() + "/collection-site").param("siteNumber", "4"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Collection site changed successfully"));

        mockMvc.perform(get("/api/collection-officers/" + officer.getId()))
                .andExpect(jsonPath("$.collectionSite.siteNumber").value(4));

        mockMvc.perform(get("/api/collection-sites/free"))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].siteNumber").value(1));
    }

    @Test
    void d4_siteTakenByAnotherOfficer_returns409() throws Exception {

        CollectionSite site1 = collectionSite(1, "Kigali Central Site");
        CollectionSite site2 = collectionSite(2, "Huye Regional Site");
        collectionOfficer("Aline", "Mukamana", site1);
        CollectionOfficer eric = collectionOfficer("Eric", "Niyonzima", site2);

        mockMvc.perform(patch("/api/collection-officers/" + eric.getId() + "/collection-site").param("siteNumber", "1"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("That collection site is taken by another collection officer"));

        // asking for the site the officer already has is not a conflict
        mockMvc.perform(patch("/api/collection-officers/" + eric.getId() + "/collection-site").param("siteNumber", "2"))
                .andExpect(status().isOk());
    }

    @Test
    void d4_unknownOfficerOrSiteNumber_returns404() throws Exception {

        collectionSite(4, "Rubavu Regional Site");
        CollectionOfficer officer = collectionOfficer("Aline", "Mukamana", null);

        mockMvc.perform(patch("/api/collection-officers/" + UNKNOWN_ID + "/collection-site").param("siteNumber", "4"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("The collection officer with that id does not exist"));

        mockMvc.perform(patch("/api/collection-officers/" + officer.getId() + "/collection-site").param("siteNumber", "9"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("The collection site with that site number does not exist"));
    }
}
