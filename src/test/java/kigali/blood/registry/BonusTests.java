package kigali.blood.registry;

import com.fasterxml.jackson.core.type.TypeReference;
import kigali.blood.registry.models.CollectionOfficer;
import kigali.blood.registry.models.CollectionSite;
import kigali.blood.registry.models.Donation;
import kigali.blood.registry.models.Donor;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static kigali.blood.registry.models.DonationStatus.COLLECTED;
import static kigali.blood.registry.models.DonationStatus.PLEDGED;
import static kigali.blood.registry.models.DonationStatus.SCREENED;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Bonus: dashboard summary and paginated donations
class BonusTests extends ApiTestSupport {

    @Test
    void dashboard_countsEverything_inAFixedKeyOrder() throws Exception {

        CollectionSite site1 = collectionSite(1, "Kigali Central Site");
        collectionSite(2, "Huye Regional Site");
        collectionSite(3, "Musanze Regional Site");
        CollectionOfficer officer = collectionOfficer("Aline", "Mukamana", site1);
        collectionOfficer("Eric", "Niyonzima", null);
        Donor donor = donor("Jean Paul", "Ndayisaba", "DN-00917", "O+");
        donor("Divine", "Ingabire", "DN-00918", "O+");
        donation(LocalDate.now(), donor, officer, PLEDGED);
        donation(LocalDate.now().plusDays(3), donor, officer, PLEDGED);
        Donation collected = donation(LocalDate.now().minusDays(5), donor, officer, COLLECTED);
        bloodUnit(collected, "Whole blood", LocalDate.now());

        String body = mockMvc.perform(get("/api/dashboard/summary"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        LinkedHashMap<String, Long> summary = objectMapper.readValue(body, new TypeReference<>() {
        });

        assertThat(summary.keySet()).containsExactly(
                "donors", "collectionOfficers", "freeCollectionSites", "donationsToday", "pledged", "bloodUnits");
        assertThat(summary).isEqualTo(Map.of(
                "donors", 2L, "collectionOfficers", 2L, "freeCollectionSites", 2L,
                "donationsToday", 1L, "pledged", 2L, "bloodUnits", 1L));
    }

    @Test
    void page_sortsAndSlicesTheDonations() throws Exception {

        Donor donor = donor("Jean Paul", "Ndayisaba", "DN-00917", "O+");
        CollectionOfficer officer = collectionOfficer("Aline", "Mukamana", null);
        List.of(5, 12, 15, 20, 28).forEach(day -> donation(LocalDate.of(2026, 10, day), donor, officer, PLEDGED));
        donation(LocalDate.of(2026, 11, 3), donor, officer, SCREENED);
        donation(LocalDate.of(2026, 11, 24), donor, officer, SCREENED);

        mockMvc.perform(get("/api/donations/page")
                        .param("page", "0").param("size", "5").param("sort", "donationDate,desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(5))
                .andExpect(jsonPath("$.content[0].donationDate").value("2026-11-24"))
                .andExpect(jsonPath("$.content[4].donationDate").value("2026-10-15"))
                .andExpect(jsonPath("$.totalElements").value(7))
                .andExpect(jsonPath("$.totalPages").value(2));

        mockMvc.perform(get("/api/donations/page")
                        .param("page", "1").param("size", "5").param("sort", "donationDate,desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.content[1].donationDate").value("2026-10-05"));

        // without parameters: first page of 5, oldest first
        mockMvc.perform(get("/api/donations/page"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(5))
                .andExpect(jsonPath("$.content[0].donationDate").value("2026-10-05"));
    }

    @Test
    void page_unknownSortProperty_returns400() throws Exception {
        mockMvc.perform(get("/api/donations/page").param("sort", "colour,desc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Unknown sort property colour"));
    }
}
