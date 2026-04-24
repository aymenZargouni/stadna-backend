package tn.stadna.project.entities;


import com.fasterxml.jackson.annotation.JsonBackReference;
import jakarta.persistence.*;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(
        name = "team_members",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uq_team_user",
                        columnNames = {"team_id", "user_id"}
                )
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TeamMember {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // ===== FK IDs =====
    @NotNull
    @Column(name = "team_id", nullable = false)
    private Long teamId;

    @NotNull
    @Column(name = "user_id", nullable = false)
    private Long userId;

    // ===== JOINTEURS =====
    @ManyToOne(fetch = FetchType.LAZY )
    @JoinColumn(name = "team_id", insertable = false, updatable = false )
    @JsonBackReference
    private Team team;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "user_id", insertable = false, updatable = false)
    private User user;

    // ===== ENUM POSITION =====
    @NotNull(message = "Position is required")
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Position position;

    // ===== PRICE =====
    @NotNull(message = "Price is required")
    @DecimalMin(value = "0.0", inclusive = true, message = "Price must be >= 0")
    @Column(nullable = false)
    private BigDecimal price;

    // ===== STATUS =====
    @Builder.Default
    @Column(nullable = false)
    private Boolean isActive = true;

    @Column(nullable = false)
    private LocalDateTime joinDate;

    @PrePersist
    void onCreate() {
        this.joinDate = LocalDateTime.now();

        if (this.price == null) {
            this.price = BigDecimal.valueOf(5);
        }

        if (this.isActive == null) {
            this.isActive = true;
        }
    }
}