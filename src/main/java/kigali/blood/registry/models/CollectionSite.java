package kigali.blood.registry.models;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

// a site keeps no list of its officers; CollectionOfficer holds the collection_site_id column
@Entity
@Getter
@Setter
@Table(name = "collection_site")
public class CollectionSite {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    // officers are moved to a site by its number (D4), so the number must point at one site only
    @Positive(message = "Site number must be a positive number")
    @Column(name = "site_number", nullable = false, unique = true)
    private int siteNumber;

    @Column(name = "name")
    private String name;
}
