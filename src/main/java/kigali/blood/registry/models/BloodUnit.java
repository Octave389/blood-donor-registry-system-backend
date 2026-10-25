package kigali.blood.registry.models;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.util.UUID;

@Entity
@Getter
@Setter
@Table(name = "blood_unit")
public class BloodUnit {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @NotBlank(message = "Component is required")
    @Column(name = "component", nullable = false)
    private String component;

    @Column(name = "storage_note")
    private String storageNote;

    @Positive(message = "Volume must be greater than 0 ml")
    @Column(name = "volume_ml", nullable = false)
    private int volumeMl;

    // set by the service to the day the unit is saved (E1)
    @Column(name = "labelled_date", nullable = false)
    private LocalDate labelledDate;

    // Donation keeps no List<BloodUnit>: the link lives only on this side, so the JSON has no loop
    @ManyToOne
    @JoinColumn(name = "donation_id", nullable = false)
    private Donation donation;
}
