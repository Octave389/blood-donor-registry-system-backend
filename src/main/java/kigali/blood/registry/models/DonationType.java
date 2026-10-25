package kigali.blood.registry.models;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Getter
@Setter
@Table(name = "donation_type")
public class DonationType {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @NotBlank(message = "Donation type name is required")
    @Column(name = "name", nullable = false, unique = true)
    private String name;

    // CollectionOfficer owns the join table; this side is read-only and hidden from JSON so it cannot loop
    @JsonIgnore
    @ManyToMany(mappedBy = "donationTypes")
    private List<CollectionOfficer> officers = new ArrayList<>();
}
