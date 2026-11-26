package tn.iit.glow.planner.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import tn.iit.glow.planner.model.Occasion;
import tn.iit.glow.planner.model.PlanStatus;

import java.math.BigDecimal;
import java.time.Instant;

/** Plan genere (look + routine), sauvegarde dans planner_db. */
@Entity
@Table(name = "plans")
public class Plan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long profileId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Occasion occasion;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal budget;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PlanStatus status;

    @Column(nullable = false)
    private Instant createdAt;

    /** Looks, routines et warnings serialises en JSON. */
    @Column(nullable = false, length = 100000)
    private String resultJson;

    protected Plan() {
    }

    public Plan(Long profileId, Occasion occasion, BigDecimal budget, PlanStatus status, String resultJson) {
        this.profileId = profileId;
        this.occasion = occasion;
        this.budget = budget;
        this.status = status;
        this.resultJson = resultJson;
    }

    @PrePersist
    void onCreate() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }

    public Long getId() { return id; }
    public Long getProfileId() { return profileId; }
    public Occasion getOccasion() { return occasion; }
    public BigDecimal getBudget() { return budget; }
    public PlanStatus getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
    public String getResultJson() { return resultJson; }
}
