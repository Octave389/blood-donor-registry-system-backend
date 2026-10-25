package kigali.blood.registry;

import kigali.blood.registry.models.CollectionOfficer;
import kigali.blood.registry.models.CollectionSite;
import kigali.blood.registry.models.DonationType;
import kigali.blood.registry.models.Donor;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static kigali.blood.registry.models.DonationStatus.PLEDGED;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// A1 + A2: entities, relationships and the generic CRUD endpoints of every entity
class PartACrudTests extends ApiTestSupport {

    // ---------- donation types ----------

    @Test
    void a2_donationType_save_get_update_delete() throws Exception {

        postJson("/api/donation-types/save", Map.of("name", "  Plasma "))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.message").value("Donation type saved successfully"));

        DonationType plasma = donationTypeRepo.findAll().get(0);
        assertThat(plasma.getName()).isEqualTo("Plasma");

        mockMvc.perform(get("/api/donation-types/all"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].name").value("Plasma"));

        mockMvc.perform(get("/api/donation-types/" + plasma.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Plasma"))
                .andExpect(jsonPath("$.officers").doesNotExist());

        putJson("/api/donation-types/update/" + plasma.getId(), Map.of("name", "Fresh Plasma"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Donation type updated successfully"));

        mockMvc.perform(delete("/api/donation-types/delete/" + plasma.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Donation type deleted successfully"));

        assertThat(donationTypeRepo.count()).isZero();
    }

    @Test
    void a2_donationType_unknownId_returns404OnGetUpdateDelete() throws Exception {

        String message = "The donation type with that id does not exist";

        mockMvc.perform(get("/api/donation-types/" + UNKNOWN_ID))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value(message));

        putJson("/api/donation-types/update/" + UNKNOWN_ID, Map.of("name", "Plasma"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value(message));

        mockMvc.perform(delete("/api/donation-types/delete/" + UNKNOWN_ID))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value(message));

        // an id that is not even a UUID cannot exist either
        mockMvc.perform(get("/api/donation-types/not-a-uuid"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value(message));
    }

    @Test
    void a2_donationType_rejectsBlankAndDuplicateNames() throws Exception {

        donationType("Plasma");

        postJson("/api/donation-types/save", Map.of("name", " "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Donation type name is required"));

        postJson("/api/donation-types/save", Map.of("name", "PLASMA"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("A donation type with that name already exists"));
    }

    @Test
    void a2_donationType_heldByAnOfficer_cannotBeDeleted() throws Exception {

        DonationType plasma = donationType("Plasma");
        collectionOfficer("Aline", "Mukamana", null, plasma);

        mockMvc.perform(delete("/api/donation-types/delete/" + plasma.getId()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message")
                        .value("That donation type is held by collection officers, remove it from them first"));
    }

    // ---------- collection sites ----------

    @Test
    void a2_collectionSite_save_get_update_delete() throws Exception {

        postJson("/api/collection-sites/save", Map.of("siteNumber", 1, "name", "Kigali Central Site"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.message").value("Collection site saved successfully"));

        CollectionSite site = collectionSiteRepo.findAll().get(0);

        mockMvc.perform(get("/api/collection-sites/" + site.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.siteNumber").value(1))
                .andExpect(jsonPath("$.name").value("Kigali Central Site"));

        putJson("/api/collection-sites/update/" + site.getId(), Map.of("siteNumber", 5, "name", "Kigali Site"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Collection site updated successfully"));

        mockMvc.perform(get("/api/collection-sites/all"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].siteNumber").value(5));

        mockMvc.perform(delete("/api/collection-sites/delete/" + site.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Collection site deleted successfully"));

        mockMvc.perform(get("/api/collection-sites/" + site.getId()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("The collection site with that id does not exist"));
    }

    @Test
    void a2_collectionSite_rejectsBadAndDuplicateNumbers_andProtectsTakenSites() throws Exception {

        CollectionSite site = collectionSite(1, "Kigali Central Site");
        collectionOfficer("Aline", "Mukamana", site);

        postJson("/api/collection-sites/save", Map.of("name", "No number"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Site number must be a positive number"));

        postJson("/api/collection-sites/save", Map.of("siteNumber", 1, "name", "Copy"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("A collection site with that site number already exists"));

        mockMvc.perform(delete("/api/collection-sites/delete/" + site.getId()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message")
                        .value("That collection site is taken by a collection officer, move the officer first"));
    }

    // ---------- collection officers ----------

    @Test
    void a2_collectionOfficer_saveWithSiteAndTypes_andJsonDoesNotLoop() throws Exception {

        CollectionSite site = collectionSite(1, "Kigali Central Site");
        DonationType wholeBlood = donationType("Whole Blood");
        DonationType plasma = donationType("Plasma");

        postJson("/api/collection-officers/save", Map.of(
                "firstName", "Aline",
                "lastName", "Mukamana",
                "phone", "0788123401",
                "collectionSite", ref(site.getId()),
                "donationTypes", List.of(ref(wholeBlood.getId()), ref(plasma.getId()))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.message").value("Collection officer saved successfully"));

        CollectionOfficer officer = collectionOfficerRepo.findAll().get(0);

        mockMvc.perform(get("/api/collection-officers/" + officer.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.firstName").value("Aline"))
                .andExpect(jsonPath("$.collectionSite.siteNumber").value(1))
                .andExpect(jsonPath("$.donationTypes.length()").value(2))
                .andExpect(jsonPath("$.donationTypes[0].officers").doesNotExist());

        mockMvc.perform(get("/api/collection-officers/all"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void a2_collectionOfficer_rejectsUnknownOrTakenReferences() throws Exception {

        CollectionSite site = collectionSite(1, "Kigali Central Site");
        collectionOfficer("Aline", "Mukamana", site);

        postJson("/api/collection-officers/save", Map.of("firstName", "Eric", "lastName", "Niyonzima",
                "collectionSite", ref(site.getId())))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("That collection site is taken by another collection officer"));

        postJson("/api/collection-officers/save", Map.of("firstName", "Eric", "lastName", "Niyonzima",
                "collectionSite", ref(UNKNOWN_ID)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("The collection site with that id does not exist"));

        postJson("/api/collection-officers/save", Map.of("firstName", "Eric", "lastName", "Niyonzima",
                "donationTypes", List.of(ref(UNKNOWN_ID))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("The donation type with that id does not exist"));

        postJson("/api/collection-officers/save", Map.of("lastName", "Niyonzima"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Collection officer first name is required"));
    }

    @Test
    void a2_collectionOfficer_updateKeepsTypesUnlessTheBodySendsThem() throws Exception {

        DonationType wholeBlood = donationType("Whole Blood");
        DonationType plasma = donationType("Plasma");
        CollectionOfficer officer = collectionOfficer("Aline", "Mukamana", null, wholeBlood, plasma);

        putJson("/api/collection-officers/update/" + officer.getId(),
                Map.of("firstName", "Aline", "lastName", "Uwase", "phone", "0788999999"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Collection officer updated successfully"));

        mockMvc.perform(get("/api/collection-officers/" + officer.getId()))
                .andExpect(jsonPath("$.lastName").value("Uwase"))
                .andExpect(jsonPath("$.donationTypes.length()").value(2));

        putJson("/api/collection-officers/update/" + officer.getId(), Map.of("firstName", "Aline",
                "lastName", "Uwase", "donationTypes", List.of(ref(plasma.getId()))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/collection-officers/" + officer.getId()))
                .andExpect(jsonPath("$.donationTypes.length()").value(1))
                .andExpect(jsonPath("$.donationTypes[0].name").value("Plasma"));

        putJson("/api/collection-officers/update/" + UNKNOWN_ID, Map.of("firstName", "A", "lastName", "B"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("The collection officer with that id does not exist"));
    }

    @Test
    void a2_collectionOfficer_deleteIsBlockedWhileDonationsPointAtIt() throws Exception {

        DonationType plasma = donationType("Plasma");
        CollectionOfficer busy = collectionOfficer("Aline", "Mukamana", null, plasma);
        CollectionOfficer free = collectionOfficer("Eric", "Niyonzima", null, plasma);
        donation(LocalDate.now().plusDays(3), donor("Jean", "Ndayisaba", "DN-1", "O+"), busy, PLEDGED);

        mockMvc.perform(delete("/api/collection-officers/delete/" + busy.getId()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("That collection officer has donations, delete them first"));

        mockMvc.perform(delete("/api/collection-officers/delete/" + free.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Collection officer deleted successfully"));

        mockMvc.perform(delete("/api/collection-officers/delete/" + free.getId()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("The collection officer with that id does not exist"));
    }

    // ---------- donors ----------

    @Test
    void a2_donor_save_normalizesCodes_andCrudWorks() throws Exception {

        postJson("/api/donors/save", Map.of("firstName", "Jean Paul", "lastName", "Ndayisaba",
                "donorNumber", " dn-00917 ", "bloodGroup", "o+", "phone", "0781000917"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.message").value("Donor saved successfully"));

        Donor donor = donorRepo.findAll().get(0);
        assertThat(donor.getDonorNumber()).isEqualTo("DN-00917");
        assertThat(donor.getBloodGroup()).isEqualTo("O+");

        mockMvc.perform(get("/api/donors/" + donor.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.donorNumber").value("DN-00917"));

        putJson("/api/donors/update/" + donor.getId(), Map.of("firstName", "Jean Paul", "lastName", "Ndayisaba",
                "donorNumber", "DN-00917", "bloodGroup", "A-", "phone", "0781000917"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Donor updated successfully"));

        mockMvc.perform(get("/api/donors/all"))
                .andExpect(jsonPath("$[0].bloodGroup").value("A-"));

        mockMvc.perform(delete("/api/donors/delete/" + donor.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Donor deleted successfully"));

        mockMvc.perform(get("/api/donors/" + donor.getId()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("The donor with that id does not exist"));
    }

    @Test
    void a2_donor_rejectsDuplicateNumberAndUnknownBloodGroup() throws Exception {

        donor("Jean Paul", "Ndayisaba", "DN-00917", "O+");

        postJson("/api/donors/save", Map.of("firstName", "Divine", "lastName", "Ingabire",
                "donorNumber", "dn-00917", "bloodGroup", "O+"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("A donor with that donor number already exists"));

        postJson("/api/donors/save", Map.of("firstName", "Divine", "lastName", "Ingabire",
                "donorNumber", "DN-00918", "bloodGroup", "C+"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Blood group must be one of A+, A-, B+, B-, AB+, AB-, O+, O-"));
    }

    @Test
    void a2_donor_withDonations_cannotBeDeleted() throws Exception {

        Donor donor = donor("Jean Paul", "Ndayisaba", "DN-00917", "O+");
        donation(LocalDate.now().plusDays(2), donor, collectionOfficer("Aline", "Mukamana", null), PLEDGED);

        mockMvc.perform(delete("/api/donors/delete/" + donor.getId()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("That donor has donations, delete them first"));
    }

    // ---------- donations ----------

    @Test
    void a2_donation_save_get_update_delete() throws Exception {

        Donor donor = donor("Jean Paul", "Ndayisaba", "DN-00917", "O+");
        CollectionOfficer officer = collectionOfficer("Aline", "Mukamana", null);

        postJson("/api/donations/save", Map.of("donationDate", future(5), "location", "Kigali Central Site",
                "donor", ref(donor.getId()), "collectionOfficer", ref(officer.getId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.message").value("Donation saved successfully"));

        String id = donationRepo.findAll().get(0).getId().toString();

        mockMvc.perform(get("/api/donations/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.donationDate").value(future(5)))
                .andExpect(jsonPath("$.status").value("PLEDGED"))
                .andExpect(jsonPath("$.donor.donorNumber").value("DN-00917"))
                .andExpect(jsonPath("$.collectionOfficer.lastName").value("Mukamana"));

        putJson("/api/donations/update/" + id, Map.of("donationDate", future(6), "location", "Kigali Arena",
                "donor", ref(donor.getId()), "collectionOfficer", ref(officer.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Donation updated successfully"));

        mockMvc.perform(get("/api/donations/all"))
                .andExpect(jsonPath("$[0].location").value("Kigali Arena"));

        mockMvc.perform(delete("/api/donations/delete/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Donation deleted successfully"));

        mockMvc.perform(delete("/api/donations/delete/" + id))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("The donation with that id does not exist"));
    }

    @Test
    void a2_donation_rejectsMissingFieldsAndUnknownReferences() throws Exception {

        Donor donor = donor("Jean Paul", "Ndayisaba", "DN-00917", "O+");
        CollectionOfficer officer = collectionOfficer("Aline", "Mukamana", null);

        postJson("/api/donations/save", Map.of("donor", ref(donor.getId()), "collectionOfficer", ref(officer.getId())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Donation date is required"));

        postJson("/api/donations/save", Map.of("donationDate", future(1), "donor", ref(UNKNOWN_ID),
                "collectionOfficer", ref(officer.getId())))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("The donor with that id does not exist"));

        postJson("/api/donations/save", Map.of("donationDate", future(1), "donor", ref(donor.getId()),
                "collectionOfficer", ref(UNKNOWN_ID)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("The collection officer with that id does not exist"));

        postJson("/api/donations/save", Map.of("donationDate", "20-10-2026", "donor", ref(donor.getId()),
                "collectionOfficer", ref(officer.getId())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Dates must use the format yyyy-MM-dd"));

        mockMvc.perform(get("/api/donations/" + UNKNOWN_ID))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("The donation with that id does not exist"));
    }
}
