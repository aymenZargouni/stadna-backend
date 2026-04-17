package tn.stadna.project.entities;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;

import org.springframework.data.domain.Persistable;

@Entity
@Table(name = "user_profiles")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserProfile implements Persistable<Long> {

    @Id
    @Column(name = "user_id")
    private Long userId;

    @OneToOne
    @MapsId
    @JoinColumn(name = "user_id")
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(name = "skill_level")
    private Match.SkillLevel skillLevel;

    @Enumerated(EnumType.STRING)
    @Column(name = "preferred_position")
    private Position preferredPosition;

    @Column(precision = 9, scale = 6)
    private BigDecimal latitude;

    @Column(precision = 9, scale = 6)
    private BigDecimal longitude;

    @Column(length = 100)
    private String city;

    @Column(name = "max_distance_km")
    private Integer maxDistanceKm;

    @Transient
    private boolean isNewProfile = false;

    @Override
    public Long getId() {
        return userId;
    }

    @Override
    public boolean isNew() {
        return isNewProfile || userId == null;
    }
}
