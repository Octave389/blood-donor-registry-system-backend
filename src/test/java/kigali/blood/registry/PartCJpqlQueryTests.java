package kigali.blood.registry;

import kigali.blood.registry.models.CollectionOfficer;
import kigali.blood.registry.models.CollectionSite;
import kigali.blood.registry.models.DonationType;
import kigali.blood.registry.models.Donor;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static kigali.blood.registry.models.DonationStatus.COLLECTED;
import static kigali.blood.registry.models.DonationStatus.DEFERRED;
import static kigali.blood.registry.models.DonationStatus.PLEDGED;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// C1-C4: JPQL queries with joins
class PartCJpqlQueryTests extends ApiTestSupport {

    @Test
    void c1_officersByDonationType_ignoreCase_eachOfficerOnce() throws Exception {

        DonationType wholeBlood = donationType("Whole Blood");
        DonationType plasma = donationType("Plasma");
        DonationType platelets = donationType("Platelets");
        collectionOfficer("Aline", "Mukamana", null, wholeBlood, plasma);
        collectionOfficer("Eric", "Niyonzima", null, wholeBlood);
        collectionOfficer("Grace", "Uwimana", null, platelets, plasma);

        mockMvc.perform(get("/api/collection-officers/by-donation-type").param("name", "plasma"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].lastName").value("Mukamana"))
                .andExpect(jsonPath("$[1].lastName").value("Uwimana"))
                // the officer still shows all of their types, not only the one searched for
                .andExpect(jsonPath("$[0].donationTypes.length()").value(2));

        mockMvc.perform(get("/api/collection-officers/by-donation-type").param("name", "WHOLE BLOOD"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));

        mockMvc.perform(get("/api/collection-officers/by-donation-type").param("name", "Double Red Cells"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void c2_freeSites_areTheOnesNoOfficerPointsAt_sortedByNumber() throws Exception {

        CollectionSite site1 = collectionSite(1, "Kigali Central Site");
        collectionSite(4, "Rubavu Regional Site");
        CollectionSite site3 = collectionSite(3, "Musanze Regional Site");
        collectionSite(2, "Huye Regional Site");
        collectionOfficer("Aline", "Mukamana", site1);
        collectionOfficer("Grace", "Uwimana", site3);

        mockMvc.perform(get("/api/collection-sites/free"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].siteNumber").value(2))
                .andExpect(jsonPath("$[1].siteNumber").value(4));
    }

    @Test
    void c3_unusedDonationTypes_haveNoOfficers() throws Exception {

        DonationType wholeBlood = donationType("Whole Blood");
        DonationType plasma = donationType("Plasma");
        donationType("Platelets");
        donationType("Double Red Cells");
        collectionOfficer("Aline", "Mukamana", null, wholeBlood, plasma);

        mockMvc.perform(get("/api/donation-types/unused"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].name").value("Double Red Cells"))
                .andExpect(jsonPath("$[1].name").value("Platelets"));
    }

    @Test
    void c4_donorsOfOfficer_distinct_sortedByLastName() throws Exception {

        CollectionOfficer aline = collectionOfficer("Aline", "Mukamana", null);
        CollectionOfficer eric = collectionOfficer("Eric", "Niyonzima", null);
        Donor jeanPaul = donor("Jean Paul", "Ndayisaba", "DN-00917", "O+");
        Donor patrick = donor("Patrick", "Mugisha", "DN-00919", "A+");
        Donor claudine = donor("Claudine", "Uwera", "DN-00920", "B-");
        Donor divine = donor("Divine", "Ingabire", "DN-00918", "O+");
        donation(LocalDate.of(2026, 10, 5), jeanPaul, aline, COLLECTED);
        donation(LocalDate.of(2026, 11, 17), jeanPaul, aline, PLEDGED);
        donation(LocalDate.of(2026, 10, 20), patrick, aline, DEFERRED);
        donation(LocalDate.of(2026, 10, 20), claudine, aline, PLEDGED);
        donation(LocalDate.of(2026, 10, 12), divine, eric, COLLECTED);

        mockMvc.perform(get("/api/donors/of-collection-officer/" + aline.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].lastName").value("Mugisha"))
                .andExpect(jsonPath("$[1].lastName").value("Ndayisaba"))
                .andExpect(jsonPath("$[2].lastName").value("Uwera"));
    }

    @Test
    void c4_officerWithoutDonations_givesEmptyList_unknownOfficerGives404() throws Exception {

        CollectionOfficer grace = collectionOfficer("Grace", "Uwimana", null);

        mockMvc.perform(get("/api/donors/of-collection-officer/" + grace.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        mockMvc.perform(get("/api/donors/of-collection-officer/" + UNKNOWN_ID))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("The collection officer with that id does not exist"));

        mockMvc.perform(get("/api/donors/of-collection-officer/123"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("The collection officer with that id does not exist"));
    }
}
