
package com.mancave.barberhub.barbers.dataaccesslayer;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AccessLevel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;

@Embeddable
@Getter
@EqualsAndHashCode
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class BarberIdentifier implements Serializable {

    @Column(name = "barber_id", nullable = false)
    private UUID barberId;

    public BarberIdentifier(UUID barberId) {
        this.barberId = Objects.requireNonNull(barberId);
    }
}
