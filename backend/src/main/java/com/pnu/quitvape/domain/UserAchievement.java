package com.pnu.quitvape.domain;

import jakarta.persistence.*;
import lombok.*;

import java.io.Serializable;
import java.time.OffsetDateTime;
import java.util.Objects;

@Entity
@Table(name = "user_achievement")
@IdClass(UserAchievement.PK.class)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserAchievement {

    @Id
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id")
    private User user;

    @Id
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "achievement_id")
    private Achievement achievement;

    @Column(name = "awarded_at", nullable = false, updatable = false)
    private OffsetDateTime awardedAt;

    @PrePersist
    void onCreate() {
        if (awardedAt == null) awardedAt = OffsetDateTime.now();
    }

    @NoArgsConstructor
    @AllArgsConstructor
    public static class PK implements Serializable {
        private Long user;
        private Long achievement;

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof PK pk)) return false;
            return Objects.equals(user, pk.user) && Objects.equals(achievement, pk.achievement);
        }

        @Override
        public int hashCode() {
            return Objects.hash(user, achievement);
        }
    }
}
