package com.mancave.barberhub.analytics.presentationlayer.backup;

import com.mancave.barberhub.analytics.businesslayer.backup.BackupService;
import com.mancave.barberhub.analytics.dataaccesslayer.backup.BackupRun;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/backups")
@RequiredArgsConstructor
public class BackupController {

    private final BackupService backupService;

    @GetMapping("/latest")
    public ResponseEntity<BackupRun> getLatest() {
        return backupService.getLatest()
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.noContent().build());
    }

    @PostMapping
    public BackupRun runNow() {
        return backupService.runBackup();
    }
}