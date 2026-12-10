package com.mancave.barberhub.analytics.businesslayer.backup;

import com.mancave.barberhub.analytics.dataaccesslayer.backup.BackupRun;
import com.mancave.barberhub.analytics.dataaccesslayer.backup.BackupRunRepository;
import com.mancave.barberhub.analytics.dataaccesslayer.backup.BackupStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.util.ReflectionTestUtils;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BackupServiceTest {

    @Mock
    private BackupRunRepository repository;
    @Mock
    private ObjectProvider<JavaMailSender> mailSenderProvider;
    @Mock
    private JavaMailSender mailSender;
    @Mock
    private Process pgDump;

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
        Path old = createFile("old.dump", Duration.ofDays(10));
        Path sevenDaysOld = createFile("seven-days.dump", Duration.ofDays(7).plusMinutes(1));
        Path recent = createFile("recent.dump", Duration.ofDays(1));

        service.deleteOldBackups(tempDir);

        assertFalse(Files.exists(old));
        assertTrue(Files.exists(sevenDaysOld));
        assertTrue(Files.exists(recent));
    }

    @Test
    void deleteOldBackups_leavesOtherFilesAlone() throws IOException {
        Path oldNotes = createFile("notes.txt", Duration.ofDays(30));

        service.deleteOldBackups(tempDir);

        assertTrue(Files.exists(oldNotes));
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

    @Test
    void runBackup_savesSuccessfulRun_andCleansUpOldBackups() throws Exception {
        ReflectionTestUtils.setField(service, "schemas", List.of("customers", " billing "));
        Path oldBackup = createFile("barberhub-old.dump", Duration.ofDays(10));
        List<String> command = new ArrayList<>();
        BackupService spy = spy(service);
        doAnswer(inv -> {
            command.addAll(inv.getArgument(0));
            Files.write(Path.of(argValue(command, "--file=")), new byte[]{1, 2, 3});
            return pgDump;
        }).when(spy).startPgDump(anyList());
        when(pgDump.getInputStream()).thenReturn(stream(""));
        when(pgDump.waitFor()).thenReturn(0);
        when(repository.save(any(BackupRun.class))).thenAnswer(inv -> inv.getArgument(0));

        BackupRun run = spy.runBackup();

        assertEquals(BackupStatus.SUCCESS, run.getStatus());
        assertTrue(run.getFileName().matches("barberhub-\\d{8}-\\d{6}\\.dump"), run.getFileName());
        assertEquals(3L, run.getSizeBytes());
        assertNull(run.getErrorMessage());
        assertNotNull(run.getStartedAt());
        assertNotNull(run.getFinishedAt());
        assertFalse(Files.exists(oldBackup));
        assertTrue(Files.exists(tempDir.resolve(run.getFileName())));

        assertEquals("pg_dump", command.get(0));
        assertTrue(command.contains("--dbname=postgresql://localhost:5432/test"));
        assertTrue(command.contains("--username=test"));
        assertTrue(command.contains("--format=custom"));
        assertTrue(command.contains("--schema=customers"));
        assertTrue(command.contains("--schema=billing"));
        verify(repository).save(run);
        verifyNoInteractions(mailSenderProvider);
    }

    @Test
    void runBackup_recordsPgDumpOutput_andEmailsTheTeam_whenPgDumpExitsWithAnError() throws Exception {
        ReflectionTestUtils.setField(service, "alertEmail", "owner@example.com, manager@example.com");
        BackupService spy = spy(service);
        doReturn(pgDump).when(spy).startPgDump(anyList());
        when(pgDump.getInputStream()).thenReturn(stream("  connection refused\n"));
        when(pgDump.waitFor()).thenReturn(1);
        when(mailSenderProvider.getIfAvailable()).thenReturn(mailSender);
        when(repository.save(any(BackupRun.class))).thenAnswer(inv -> inv.getArgument(0));

        BackupRun run = spy.runBackup();

        assertEquals(BackupStatus.FAILED, run.getStatus());
        assertEquals("pg_dump exited with 1: connection refused", run.getErrorMessage());
        assertNull(run.getFileName());
        assertNull(run.getSizeBytes());
        assertNotNull(run.getFinishedAt());

        ArgumentCaptor<SimpleMailMessage> mail = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(mail.capture());
        assertEquals("noreply@example.com", mail.getValue().getFrom());
        assertArrayEquals(new String[]{"owner@example.com", "manager@example.com"}, mail.getValue().getTo());
        assertEquals("[Man Cave Barber Hub] Database backup FAILED", mail.getValue().getSubject());
        assertTrue(mail.getValue().getText().contains("connection refused"));
    }

    @Test
    void runBackup_cutsVeryLongErrorsTo1000Characters() throws Exception {
        BackupService spy = spy(service);
        doReturn(pgDump).when(spy).startPgDump(anyList());
        when(pgDump.getInputStream()).thenReturn(stream("x".repeat(2000)));
        when(pgDump.waitFor()).thenReturn(1);
        when(mailSenderProvider.getIfAvailable()).thenReturn(mailSender);
        when(repository.save(any(BackupRun.class))).thenAnswer(inv -> inv.getArgument(0));

        BackupRun run = spy.runBackup();

        assertEquals(1000, run.getErrorMessage().length());
    }

    @Test
    void runBackup_stillSavesTheFailedRun_whenMailIsNotConfigured() throws Exception {
        BackupService spy = spy(service);
        doThrow(new IOException("pg_dump not found")).when(spy).startPgDump(anyList());
        when(mailSenderProvider.getIfAvailable()).thenReturn(null);
        when(repository.save(any(BackupRun.class))).thenAnswer(inv -> inv.getArgument(0));

        BackupRun run = spy.runBackup();

        assertEquals(BackupStatus.FAILED, run.getStatus());
        assertEquals("pg_dump not found", run.getErrorMessage());
        verify(repository).save(run);
    }

    @Test
    void runBackup_stillSavesTheFailedRun_whenTheEmailCannotBeSent() throws Exception {
        BackupService spy = spy(service);
        doThrow(new IOException("pg_dump not found")).when(spy).startPgDump(anyList());
        when(mailSenderProvider.getIfAvailable()).thenReturn(mailSender);
        doThrow(new MailSendException("SMTP down")).when(mailSender).send(any(SimpleMailMessage.class));
        when(repository.save(any(BackupRun.class))).thenAnswer(inv -> inv.getArgument(0));

        BackupRun run = spy.runBackup();

        assertEquals(BackupStatus.FAILED, run.getStatus());
        verify(repository).save(run);
    }

    @Test
    void runBackup_launchesPgDump_andRecordsAFailureWhenTheDatabaseCannotBeReached() {
        // Real process: port 1 refuses at once, and a machine without pg_dump fails to start it. Both are a FAILED run.
        ReflectionTestUtils.setField(service, "dbUrl", "jdbc:postgresql://127.0.0.1:1/none");
        when(mailSenderProvider.getIfAvailable()).thenReturn(mailSender);
        when(repository.save(any(BackupRun.class))).thenAnswer(inv -> inv.getArgument(0));

        BackupRun run = service.runBackup();

        assertEquals(BackupStatus.FAILED, run.getStatus());
        assertNotNull(run.getErrorMessage());
        verify(mailSender).send(any(SimpleMailMessage.class));
    }

    @Test
    void scheduledBackup_runsABackup() {
        BackupService spy = spy(service);
        doReturn(new BackupRun()).when(spy).runBackup();

        spy.scheduledBackup();

        verify(spy).runBackup();
    }

    @Test
    void getLatest_returnsTheMostRecentRun() {
        BackupRun latest = new BackupRun();
        when(repository.findFirstByOrderByStartedAtDesc()).thenReturn(Optional.of(latest));

        assertSame(latest, service.getLatest().orElseThrow());
    }

    @Test
    void getLatest_isEmpty_whenNoBackupHasRunYet() {
        when(repository.findFirstByOrderByStartedAtDesc()).thenReturn(Optional.empty());

        assertTrue(service.getLatest().isEmpty());
    }

    private Path createFile(String name, Duration age) throws IOException {
        Path file = Files.createFile(tempDir.resolve(name));
        Files.setLastModifiedTime(file, FileTime.from(Instant.now().minus(age)));
        return file;
    }

    private static ByteArrayInputStream stream(String text) {
        return new ByteArrayInputStream(text.getBytes(StandardCharsets.UTF_8));
    }

    private static String argValue(List<String> command, String prefix) {
        return command.stream().filter(a -> a.startsWith(prefix)).findFirst().orElseThrow().substring(prefix.length());
    }
}
