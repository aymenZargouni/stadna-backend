package tn.stadna.project.entities;

import jakarta.persistence.*;

@Entity
@Table(
        name = "sponsors",
        uniqueConstraints = {
                @UniqueConstraint(name = "uq_sponsors_email", columnNames = {"contact_email"}),
                @UniqueConstraint(name = "uq_sponsors_phone", columnNames = {"phone"})
        }
)
public class sponsor {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false, length = 150)
    private String companyName;

    @Column(name = "contact_email", nullable = false, length = 120, unique = true)
    private String contactEmail;

    @Column(nullable = false, length = 20, unique = true)
    private String phone;

    // Getters & Setters

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCompanyName() {
        return companyName;
    }

    public void setCompanyName(String companyName) {
        this.companyName = companyName;
    }

    public String getContactEmail() {
        return contactEmail;
    }

    public void setContactEmail(String contactEmail) {
        this.contactEmail = contactEmail;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public void setId(Long id) {
        this.id = id;
    }
}