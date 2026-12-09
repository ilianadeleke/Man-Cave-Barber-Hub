package com.mancave.barberhub.analytics.businesslayer.backup;

import com.mancave.barberhub.analytics.dataaccesslayer.backup.BackupRun;
import com.mancave.barberhub.analytics.dataaccesslayer.backup.BackupRunRepository;
import com.mancave.barberhub.analytics.dataaccesslayer.backup.BackupStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.util.ReflectionTestUtils;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BackupServiceTest {

    @Mock
    private BackupRunRepository repository;
    @Mock
    private ObjectProvider<JavaMailSender> mailSenderProvider;
    @Mock
    private JavaMailSender mailSender;

    @TempDir
    Path tempDir;

    private BackupService service;

    @BeforeEach
    void setUp() {
        service = new BackupService(repository, mailSenderProvider);
        ReflectionTestUtils.setField(service, "dbUrl", "jdbc:postgresql://localhost:5432/test");
        ReflectionTestUtils.setField(service, "dbUser", "test");
        ReflectionTestUtils.setField(service, "dbPassword", "test");
        ReflectionTestUtils.setField(service, "backupDir", tempDir.toString());
        ReflectionTestUtils.setField(service, "retentionDays", 8);
        ReflectionTestUtils.setField(service, "schemas", List.of("analytics"));
        ReflectionTestUtils.setField(service, "alertEmail", "team@example.com");
        ReflectionTestUtils.setField(service, "mailFrom", "noreply@example.com");
    }

    @Test
    void deleteOldBackups_deletesOnlyBackupsOlderThanRetention() throws IOException {
        Path old = createDump("old.dump", Duration.ofDays(10));
        Path sevenDaysOld = createDump("seven-days.dump", Duration.ofDays(7).plusMinutes(1));
        Path recent = createDump("recent.dump", Duration.ofDays(1));

        service.deleteOldBackups(tempDir);

        assertFalse(Files.exists(old));
        assertTrue(Files.exists(sevenDaysOld));
        assertTrue(Files.exists(recent));
    }

    @Test
    void runBackup_marksRunFailedAndSendsEmail_whenBackupFails() throws IOException {
        Path notAFolder = Files.createFile(tempDir.resolve("not-a-folder"));
        ReflectionTestUtils.setField(service, "backupDir", notAFolder.toString());
        when(mailSenderProvider.getIfAvailable()).thenReturn(mailSender);
        when(repository.save(any(BackupRun.class))).thenAnswer(inv -> inv.getArgument(0));

        BackupRun run = service.runBackup();

        assertEquals(BackupStatus.FAILED, run.getStatus());
        assertNotNull(run.getErrorMessage());
        verify(mailSender).send(any(SimpleMailMessage.class));
    }

    @Test
    void runBackup_doesNotSendEmail_whenNoAlertEmailConfigured() throws IOException {
        Path notAFolder = Files.createFile(tempDir.resolve("not-a-folder"));
        ReflectionTestUtils.setField(service, "backupDir", notAFolder.toString());
        ReflectionTestUtils.setField(service, "alertEmail", "");
        when(mailSenderProvider.getIfAvailable()).thenReturn(mailSender);
        when(repository.save(any(BackupRun.class))).thenAnswer(inv -> inv.getArgument(0));

        BackupRun run = service.runBackup();

        assertEquals(BackupStatus.FAILED, run.getStatus());
        verify(mailSender, never()).send(any(SimpleMailMessage.class));
    }

    private Path createDump(String name, Duration age) throws IOException {
        Path file = Files.createFile(tempDir.resolve(name));
        Files.setLastModifiedTime(file, FileTime.from(Instant.now().minus(age)));
        return file;
    }
}