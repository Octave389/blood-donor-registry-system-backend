package kigali.blood.registry.models;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

import java.util.List;
import java.util.UUID;

@Entity
@Getter
@Setter
@Table(name = "collection_officer")
public class CollectionOfficer {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @NotBlank(message = "Collection officer first name is required")
    @Column(name = "first_name", nullable = false)
    private String firstName;

    @NotBlank(message = "Collection officer last name is required")
    @Column(name = "last_name", nullable = false)
    private String lastName;

    @Column(name = "phone")
    private String phone;

    @ManyToOne
    @JoinColumn(name = "collection_site_id", nullable = true)
    private CollectionSite collectionSite;

    // Eager because officers are written to JSON after the transaction has closed.
    // No default value: an update body that leaves the list out keeps the officer's current types.
    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(
            name = "collection_officer_donation_type",
            joinColumns = @JoinColumn(name = "collection_officer_id"),
            inverseJoinColumns = @JoinColumn(name = "donation_type_id")
    )
    private List<DonationType> donationTypes;
}
