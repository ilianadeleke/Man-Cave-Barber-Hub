package com.mancave.barberhub.analytics.dataaccesslayer.backup;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "backup_runs")
@Getter
@Setter
@NoArgsConstructor
public class BackupRun {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Instant startedAt;
    private Instant finishedAt;

    @Enumerated(EnumType.STRING)
    private BackupStatus status;

    private String fileName;
    private Long sizeBytes;
    private String errorMessage;
}