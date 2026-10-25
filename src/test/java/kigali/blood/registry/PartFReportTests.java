package kigali.blood.registry;

import kigali.blood.registry.models.CollectionOfficer;
import kigali.blood.registry.models.Donation;
import kigali.blood.registry.models.DonationStatus;
import kigali.blood.registry.models.Donor;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static kigali.blood.registry.models.DonationStatus.COLLECTED;
import static kigali.blood.registry.models.DonationStatus.DEFERRED;
import static kigali.blood.registry.models.DonationStatus.PLEDGED;
import static kigali.blood.registry.models.DonationStatus.SCREENED;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// F1-F2: report and bulk update
class PartFReportTests extends ApiTestSupport {

    private static final LocalDate DAY = LocalDate.of(2026, 10, 20);

    @Test
    void f1_countPerStatus_busiestFirst_andMissingStatusesLeftOut() throws Exception {

        Donor donor = donor("Jean Paul", "Ndayisaba", "DN-00917", "O+");
        CollectionOfficer officer = collectionOfficer("Aline", "Mukamana", null);
        donation(LocalDate.of(2026, 11, 3), donor, officer, PLEDGED);
        donation(LocalDate.of(2026, 11, 10), donor, officer, PLEDGED);
        donation(LocalDate.of(2026, 11, 17), donor, officer, PLEDGED);
        donation(LocalDate.of(2026, 10, 5), donor, officer, COLLECTED);
        donation(LocalDate.of(2026, 10, 12), donor, officer, COLLECTED);
        donation(LocalDate.of(2026, 10, 28), donor, officer, SCREENED);

        mockMvc.perform(get("/api/donations/stats/by-status"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0][0]").value("PLEDGED"))
                .andExpect(jsonPath("$[0][1]").value(3))
                .andExpect(jsonPath("$[1][0]").value("COLLECTED"))
                .andExpect(jsonPath("$[1][1]").value(2))
                .andExpect(jsonPath("$[2][0]").value("SCREENED"))
                .andExpect(jsonPath("$[2][1]").value(1));
    }

    @Test
    void f2_defersTheOfficersDay_exceptCollected() throws Exception {

        CollectionOfficer aline = collectionOfficer("Aline", "Mukamana", null);
        CollectionOfficer eric = collectionOfficer("Eric", "Niyonzima", null);
        Donor donor = donor("Jean Paul", "Ndayisaba", "DN-00917", "O+");
        Donation pledged = donation(DAY, donor, aline, PLEDGED);
        Donation screened = donation(DAY, donor, aline, SCREENED);
        Donation collected = donation(DAY, donor, aline, COLLECTED);
        Donation alreadyDeferred = donation(DAY, donor, aline, DEFERRED);
        Donation otherOfficer = donation(DAY, donor, eric, PLEDGED);
        Donation otherDay = donation(DAY.plusDays(1), donor, aline, PLEDGED);

        mockMvc.perform(patch("/api/donations/cancel-day")
                        .param("collectionOfficerId", aline.getId().toString())
                        .param("date", "2026-10-20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("2 donations cancelled"));

        assertThat(statusOf(pledged)).isEqualTo(DEFERRED);
        assertThat(statusOf(screened)).isEqualTo(DEFERRED);
        assertThat(statusOf(collected)).isEqualTo(COLLECTED);
        assertThat(statusOf(alreadyDeferred)).isEqualTo(DEFERRED);
        assertThat(statusOf(otherOfficer)).isEqualTo(PLEDGED);
        assertThat(statusOf(otherDay)).isEqualTo(PLEDGED);

        // nothing is left to cancel the second time
        mockMvc.perform(patch("/api/donations/cancel-day")
                        .param("collectionOfficerId", aline.getId().toString())
                        .param("date", "2026-10-20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("0 donations cancelled"));
    }

    @Test
    void f2_unknownOfficer_returns404_andBadDate_returns400() throws Exception {

        mockMvc.perform(patch("/api/donations/cancel-day")
                        .param("collectionOfficerId", UNKNOWN_ID.toString())
                        .param("date", "2026-10-20"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("The collection officer with that id does not exist"));

        CollectionOfficer aline = collectionOfficer("Aline", "Mukamana", null);

        mockMvc.perform(patch("/api/donations/cancel-day")
                        .param("collectionOfficerId", aline.getId().toString())
                        .param("date", "20/10/2026"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Dates must use the format yyyy-MM-dd"));
    }

    private DonationStatus statusOf(Donation donation) {
        return donationRepo.findById(donation.getId()).orElseThrow().getStatus();
    }
}
