package com.pnu.quitvape.domain;

import jakarta.persistence.*;
import lombok.*;

import java.time.OffsetDateTime;

@Entity
@Table(name = "craving")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Craving {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id")
    private User user;

    @Column(name = "occurred_at", nullable = false)
    private OffsetDateTime occurredAt;

    @Column(nullable = false)
    private Short intensity;

    @Enumerated(EnumType.STRING)
    @Column(length = 64)
    private Trigger trigger;

    @Column(columnDefinition = "TEXT")
    private String note;

    @Column(nullable = false)
    private boolean resisted;

    public enum Trigger {
        STRESS, BOREDOM, SOCIAL, AFTER_MEAL, ALCOHOL, COFFEE, NEGATIVE_EMOTIONS, OTHER
    }
}
