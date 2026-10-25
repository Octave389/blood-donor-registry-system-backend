package kigali.blood.registry;

import kigali.blood.registry.models.CollectionOfficer;
import kigali.blood.registry.models.Donor;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static kigali.blood.registry.models.DonationStatus.COLLECTED;
import static kigali.blood.registry.models.DonationStatus.PLEDGED;
import static kigali.blood.registry.models.DonationStatus.SCREENED;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// B1-B3: queries solved by repository method names only
class PartBDerivedQueryTests extends ApiTestSupport {

    @Test
    void b1_donorsByBloodGroup_ignoreCase_sortedByLastName() throws Exception {

        donor("Jean Paul", "Ndayisaba", "DN-00917", "O+");
        donor("Divine", "Ingabire", "DN-00918", "O+");
        donor("Samuel", "Habimana", "DN-00921", "O+");
        donor("Patrick", "Mugisha", "DN-00919", "A+");

        mockMvc.perform(get("/api/donors/by-blood-group").param("bloodGroup", "o+"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].lastName").value("Habimana"))
                .andExpect(jsonPath("$[1].lastName").value("Ingabire"))
                .andExpect(jsonPath("$[2].lastName").value("Ndayisaba"));

        mockMvc.perform(get("/api/donors/by-blood-group").param("bloodGroup", "B-"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void b1_rawPlusInTheUrl_stillMeansPositive() throws Exception {

        donor("Divine", "Ingabire", "DN-00918", "O+");
        donor("Claudine", "Uwera", "DN-00920", "O-");

        // what Tomcat hands over for ?bloodGroup=O+ typed without encoding
        mockMvc.perform(get("/api/donors/by-blood-group").param("bloodGroup", "O "))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].bloodGroup").value("O+"));
    }

    @Test
    void b2_donationsByStatus_earliestFirst() throws Exception {

        Donor donor = donor("Jean Paul", "Ndayisaba", "DN-00917", "O+");
        CollectionOfficer officer = collectionOfficer("Aline", "Mukamana", null);
        donation(LocalDate.of(2026, 11, 17), donor, officer, PLEDGED);
        donation(LocalDate.of(2026, 10, 20), donor, officer, PLEDGED);
        donation(LocalDate.of(2026, 10, 28), donor, officer, SCREENED);
        donation(LocalDate.of(2026, 10, 5), donor, officer, COLLECTED);

        mockMvc.perform(get("/api/donations/by-status").param("status", "PLEDGED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].donationDate").value("2026-10-20"))
                .andExpect(jsonPath("$[1].donationDate").value("2026-11-17"));

        // the status parameter is read without case
        mockMvc.perform(get("/api/donations/by-status").param("status", "collected"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void b2_unknownStatus_returns400() throws Exception {
        mockMvc.perform(get("/api/donations/by-status").param("status", "LOST"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("status must be one of PLEDGED, SCREENED, COLLECTED, DEFERRED"));
    }

    @Test
    void b3_donationsBetween_includesBothEnds_orderedByDate() throws Exception {

        Donor donor = donor("Jean Paul", "Ndayisaba", "DN-00917", "O+");
        CollectionOfficer officer = collectionOfficer("Aline", "Mukamana", null);
        donation(LocalDate.of(2026, 10, 31), donor, officer, PLEDGED);
        donation(LocalDate.of(2026, 10, 1), donor, officer, COLLECTED);
        donation(LocalDate.of(2026, 10, 20), donor, officer, PLEDGED);
        donation(LocalDate.of(2026, 11, 1), donor, officer, PLEDGED);
        donation(LocalDate.of(2026, 9, 30), donor, officer, COLLECTED);

        mockMvc.perform(get("/api/donations/between").param("start", "2026-10-01").param("end", "2026-10-31"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].donationDate").value("2026-10-01"))
                .andExpect(jsonPath("$[1].donationDate").value("2026-10-20"))
                .andExpect(jsonPath("$[2].donationDate").value("2026-10-31"));
    }

    @Test
    void b3_badDates_return400() throws Exception {

        mockMvc.perform(get("/api/donations/between").param("start", "01/10/2026").param("end", "2026-10-31"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Dates must use the format yyyy-MM-dd"));

        mockMvc.perform(get("/api/donations/between").param("start", "2026-10-31").param("end", "2026-10-01"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("End date cannot be before start date"));

        mockMvc.perform(get("/api/donations/between").param("start", "2026-10-01"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("end is required"));
    }
}
