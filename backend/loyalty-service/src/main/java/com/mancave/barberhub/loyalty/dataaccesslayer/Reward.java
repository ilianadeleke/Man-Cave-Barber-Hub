package com.mancave.barberhub.loyalty.dataaccesslayer;

import com.mancave.barberhub.loyalty.utils.exceptions.InvalidInputException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "rewards")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Reward {

    public static final int MAX_NAME_LENGTH = 80;
    public static final int MAX_DESCRIPTION_LENGTH = 255;
    public static final int MIN_POINTS_COST = 1;
    public static final int MAX_POINTS_COST = 100_000;

    @Id
    @Column(name = "reward_id", nullable = false, updatable = false)
    private UUID rewardId;

    @Column(name = "name", nullable = false, length = MAX_NAME_LENGTH)
    private String name;

    @Column(name = "description", length = MAX_DESCRIPTION_LENGTH)
    private String description;

    @Column(name = "points_cost", nullable = false)
    private int pointsCost;

    @Column(name = "is_active", nullable = false)
    private boolean active;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public static Reward create(String name, String description, Integer pointsCost, boolean active, Instant now) {
        Reward reward = new Reward();
        reward.rewardId = UUID.randomUUID();
        reward.createdAt = now;
        reward.update(name, description, pointsCost, active, now);
        return reward;
    }

    public void update(String name, String description, Integer pointsCost, boolean active, Instant now) {
        this.name = requireName(name);
        this.description = optionalDescription(description);
        this.pointsCost = requirePointsCost(pointsCost);
        this.active = active;
        this.updatedAt = now;
    }

    public void changeActive(boolean active, Instant now) {
        this.active = active;
        this.updatedAt = now;
    }

    private static String requireName(String name) {
        if (name == null || name.isBlank()) {
            throw new InvalidInputException("validation.name.required");
        }
        String trimmed = name.trim();
        if (trimmed.length() > MAX_NAME_LENGTH) {
            throw new InvalidInputException("validation.name.size");
        }
        return trimmed;
    }

    private static String optionalDescription(String description) {
        if (description == null || description.isBlank()) {
            return null;
        }
        String trimmed = description.trim();
        if (trimmed.length() > MAX_DESCRIPTION_LENGTH) {
            throw new InvalidInputException("validation.description.size");
        }
        return trimmed;
    }

    private static int requirePointsCost(Integer pointsCost) {
        if (pointsCost == null) {
            throw new InvalidInputException("validation.pointsCost.required");
        }
        if (pointsCost < MIN_POINTS_COST || pointsCost > MAX_POINTS_COST) {
            throw new InvalidInputException("validation.pointsCost.range");
        }
        return pointsCost;
    }
}
