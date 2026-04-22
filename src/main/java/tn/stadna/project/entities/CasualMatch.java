package tn.stadna.project.entities;

import com.fasterxml.jackson.annotation.JsonManagedReference;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "casual_matches")
@DiscriminatorValue("CASUAL")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class CasualMatch extends Match {

    @Column(name = "creator_user_id")
    private Long creatorUserId;

    @Enumerated(EnumType.STRING)
    @Column(name = "skill_level")
    private SkillLevel skillLevel;

    @Column(name = "is_private")
    private Boolean isPrivate = false;

    @Column(name = "match_code", length = 20)
    private String matchCode;

    @Column(name = "description", length = 500)
    private String description;

    @OneToOne(mappedBy = "match", cascade = CascadeType.ALL, orphanRemoval = true)
    @JsonManagedReference(value = "match-location")
    private MatchLocation matchLocation;
}

