package kigali.blood.registry;

import kigali.blood.registry.models.BloodUnit;
import kigali.blood.registry.models.CollectionOfficer;
import kigali.blood.registry.models.Donation;
import kigali.blood.registry.models.DonationStatus;
import kigali.blood.registry.models.Donor;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Map;

import static kigali.blood.registry.models.DonationStatus.COLLECTED;
import static kigali.blood.registry.models.DonationStatus.PLEDGED;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// E1-E3: blood units and the protection they give their donation
class PartEBloodUnitTests extends ApiTestSupport {

    private static final Map<String, Object> UNIT_BODY =
            Map.of("component", "Whole blood", "storageNote", "Stored in fridge B", "volumeMl", 450);

    private Donation donationWithStatus(DonationStatus status) {
        return donation(LocalDate.of(2026, 10, 5), donor("Jean Paul", "Ndayisaba", "DN-00917", "O+"),
                collectionOfficer("Aline", "Mukamana", null), status);
    }

    @Test
    void e1_savesAUnitForACollectedDonation_labelledToday() throws Exception {

        Donation donation = donationWithStatus(COLLECTED);

        postJson("/api/blood-units/save?donationId=" + donation.getId(), UNIT_BODY)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.message").value("Blood unit saved successfully"));

        BloodUnit saved = bloodUnitRepo.findAll().get(0);
        assertThat(saved.getLabelledDate()).isEqualTo(LocalDate.now());
        assertThat(saved.getDonation().getId()).isEqualTo(donation.getId());

        mockMvc.perform(get("/api/blood-units/" + saved.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.component").value("Whole blood"))
                .andExpect(jsonPath("$.volumeMl").value(450))
                .andExpect(jsonPath("$.labelledDate").value(LocalDate.now().toString()))
                .andExpect(jsonPath("$.donation.donor.donorNumber").value("DN-00917"));

        // Donation has no list of blood units, so its JSON stays the same
        mockMvc.perform(get("/api/donations/" + donation.getId()))
                .andExpect(jsonPath("$.bloodUnits").doesNotExist());
    }

    @Test
    void e1_refusesDonationsThatAreNotCollected() throws Exception {

        Donation pledged = donationWithStatus(PLEDGED);

        postJson("/api/blood-units/save?donationId=" + pledged.getId(), UNIT_BODY)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Blood units are only for COLLECTED donations"));

        assertThat(bloodUnitRepo.count()).isZero();
    }

    @Test
    void e1_unknownDonation_returns404_andBadBodies_return400() throws Exception {

        postJson("/api/blood-units/save?donationId=" + UNKNOWN_ID, UNIT_BODY)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("The donation with that id does not exist"));

        Donation donation = donationWithStatus(COLLECTED);

        postJson("/api/blood-units/save?donationId=" + donation.getId(), Map.of("component", "Plasma", "volumeMl", 0))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Volume must be greater than 0 ml"));

        postJson("/api/blood-units/save?donationId=" + donation.getId(), Map.of("volumeMl", 250))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Component is required"));

        postJson("/api/blood-units/save", UNIT_BODY)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("donationId is required"));
    }

    @Test
    void e2_unitsOfADonor_acrossDonations_newestLabelFirst() throws Exception {

        Donor jeanPaul = donor("Jean Paul", "Ndayisaba", "DN-00917", "O+");
        Donor divine = donor("Divine", "Ingabire", "DN-00918", "O+");
        CollectionOfficer officer = collectionOfficer("Aline", "Mukamana", null);
        Donation october5 = donation(LocalDate.of(2026, 10, 5), jeanPaul, officer, COLLECTED);
        Donation october15 = donation(LocalDate.of(2026, 10, 15), jeanPaul, officer, COLLECTED);
        Donation october12 = donation(LocalDate.of(2026, 10, 12), divine, officer, COLLECTED);
        bloodUnit(october5, "Whole blood", LocalDate.of(2026, 10, 5));
        bloodUnit(october15, "Plasma", LocalDate.of(2026, 10, 15));
        bloodUnit(october12, "Platelets", LocalDate.of(2026, 10, 12));

        mockMvc.perform(get("/api/blood-units/donor/DN-00917"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].component").value("Plasma"))
                .andExpect(jsonPath("$[1].component").value("Whole blood"));

        // donor numbers are stored upper-case, so the lookup ignores case too
        mockMvc.perform(get("/api/blood-units/donor/dn-00918"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void e2_donorWithoutUnits_givesEmptyList_unknownDonorGives404() throws Exception {

        donor("Claudine", "Uwera", "DN-00920", "B-");

        mockMvc.perform(get("/api/blood-units/donor/DN-00920"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        mockMvc.perform(get("/api/blood-units/donor/DN-99999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("The donor with that donor number does not exist"));
    }

    @Test
    void e3_deleteUnit_thenItsDonationCanGo() throws Exception {

        Donation donation = donationWithStatus(COLLECTED);
        BloodUnit unit = bloodUnit(donation, "Whole blood", LocalDate.of(2026, 10, 5));

        mockMvc.perform(delete("/api/donations/delete/" + donation.getId()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("That donation has blood units, delete them first"));

        mockMvc.perform(delete("/api/blood-units/delete/" + unit.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Blood unit deleted successfully"));

        mockMvc.perform(delete("/api/blood-units/delete/" + unit.getId()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("The blood unit with that id does not exist"));

        mockMvc.perform(delete("/api/donations/delete/" + donation.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Donation deleted successfully"));
    }

    @Test
    void bloodUnit_updateKeepsDonationAndLabelDate_andListsAll() throws Exception {

        Donation donation = donationWithStatus(COLLECTED);
        BloodUnit unit = bloodUnit(donation, "Whole blood", LocalDate.of(2026, 10, 5));

        putJson("/api/blood-units/update/" + unit.getId(),
                Map.of("component", "Red cells", "storageNote", "Fridge A", "volumeMl", 280))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Blood unit updated successfully"));

        mockMvc.perform(get("/api/blood-units/all"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].component").value("Red cells"))
                .andExpect(jsonPath("$[0].labelledDate").value("2026-10-05"))
                .andExpect(jsonPath("$[0].donation.id").value(donation.getId().toString()));
    }
}
