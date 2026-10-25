package kigali.blood.registry.models;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Entity
@Getter
@Setter
@Table(name = "donor")
public class Donor {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @NotBlank(message = "Donor first name is required")
    @Column(name = "first_name", nullable = false)
    private String firstName;

    @NotBlank(message = "Donor last name is required")
    @Column(name = "last_name", nullable = false)
    private String lastName;

    // business key used in URLs such as /api/blood-units/donor/DN-00917
    @NotBlank(message = "Donor number is required")
    @Column(name = "donor_number", nullable = false, unique = true)
    private String donorNumber;

    // the service upper-cases the value first, so "o+" is stored as "O+"
    @NotBlank(message = "Blood group is required")
    @Pattern(regexp = "(A|B|AB|O)[+-]", message = "Blood group must be one of A+, A-, B+, B-, AB+, AB-, O+, O-")
    @Column(name = "blood_group", nullable = false)
    private String bloodGroup;

    @Column(name = "phone")
    private String phone;
}
