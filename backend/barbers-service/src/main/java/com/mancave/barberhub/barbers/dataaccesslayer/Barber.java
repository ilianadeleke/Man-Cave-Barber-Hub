
package com.mancave.barberhub.barbers.dataaccesslayer;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "barbers")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Barber {

    @EmbeddedId
    private BarberIdentifier barberIdentifier;

    @Column(name = "first_name", nullable = false, length = 100)
    private String firstName;

    @Column(name = "last_name", nullable = false, length = 100)
    private String lastName;

    @Embedded
    private BarberContactInfo contactInfo;

    @Embedded
    private CommissionRate commissionRate;

    @Enumerated(EnumType.STRING)
    @Column(name = "barber_status", nullable = false, length = 20)
    private BarberStatusEnum barberStatus;

    @Column(name = "bio", length = 2000)
    private String bio;

    @Column(name = "profile_photo_url", length = 2048)
    private String profilePhotoUrl;

    @ElementCollection
    @CollectionTable(
            name = "barber_services",
            joinColumns = @JoinColumn(name = "barber_id")
    )
    @Column(name = "service_id", nullable = false)
    private Set<UUID> serviceIds = new HashSet<>();

    public Barber(
            String firstName,
            String lastName,
            BarberContactInfo contactInfo,
            CommissionRate commissionRate,
            BarberStatusEnum barberStatus,
            String bio,
            String profilePhotoUrl,
            Set<UUID> serviceIds
    ) {

        if (firstName == null || firstName.isBlank()
                || lastName == null || lastName.isBlank()) {

            throw new IllegalArgumentException(
                    "First name and last name are required."
            );
        }

        this.barberIdentifier = new BarberIdentifier(UUID.randomUUID());
        this.firstName = firstName.trim();
        this.lastName = lastName.trim();

        this.contactInfo = Objects.requireNonNull(contactInfo);
        this.commissionRate = Objects.requireNonNull(commissionRate);
        this.barberStatus = Objects.requireNonNull(barberStatus);

        this.bio = bio;
        this.profilePhotoUrl = profilePhotoUrl;

        this.serviceIds.addAll(
                Objects.requireNonNull(serviceIds)
        );

        if (this.serviceIds.contains(null)) {
            throw new IllegalArgumentException(
                    "Service IDs cannot be null."
            );
        }
    }

    public UUID getBarberId() {
        return barberIdentifier.getBarberId();
    }

    public Set<UUID> getServiceIds() {
        return Set.copyOf(serviceIds);
    }

    public void activate() {
        this.barberStatus = BarberStatusEnum.ACTIVE;
    }

    public void deactivate() {
        this.barberStatus = BarberStatusEnum.INACTIVE;
    }

    public boolean isActive() {
        return barberStatus == BarberStatusEnum.ACTIVE;
    }
    public void changePhoto(String profilePhotoUrl) {
        this.profilePhotoUrl = profilePhotoUrl;
    }

    public void updateProfile(String firstName, String lastName, BarberContactInfo contactInfo,
                              CommissionRate commissionRate, String bio, String profilePhotoUrl,
                              Set<UUID> serviceIds) {
        this.firstName = firstName.trim();
        this.lastName = lastName.trim();
        this.contactInfo = contactInfo;
        this.commissionRate = commissionRate;
        this.bio = bio;
        this.profilePhotoUrl = profilePhotoUrl;
        this.serviceIds.clear();
        this.serviceIds.addAll(serviceIds);
    }
}
