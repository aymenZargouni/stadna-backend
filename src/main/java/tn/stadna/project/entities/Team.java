package tn.stadna.project.entities;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "teams",
        uniqueConstraints = {
                @UniqueConstraint(name = "uq_team_name", columnNames = {"name"})
        }
)
public class Team {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Size(max = 100)
    @Column(nullable = false, length = 100)
    private String name;

    @Column(name = "creation_date", nullable = false)
    private LocalDateTime creationDate;

    @NotNull
    @Column(name = "captain_id", nullable = false)
    private Long captainId;


    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "captain_id",
            referencedColumnName = "id",
            insertable = false,
            updatable = false
    )
    private User captain;

    @PrePersist
    void onCreate() {
        this.creationDate = LocalDateTime.now();
    }

    // getters setters

    public Long getId() { return id; }

    public void setId(Long id) { this.id = id; }

    public String getName() { return name; }

    public void setName(String name) { this.name = name; }

    public LocalDateTime getCreationDate() { return creationDate; }

    public void setCreationDate(LocalDateTime creationDate) { this.creationDate = creationDate; }

    public Long getCaptainId() { return captainId; }

    public void setCaptainId(Long captainId) { this.captainId = captainId; }

    public User getCaptain() { return captain; }

    public void setCaptain(User captain) {
        this.captain = captain;
        if (captain != null) {
            this.captainId = captain.getId();
        }
    }
}