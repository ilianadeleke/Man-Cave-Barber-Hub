package com.mancave.barberhub.analytics.businesslayer.backup;

import com.mancave.barberhub.analytics.dataaccesslayer.backup.BackupRun;
import com.mancave.barberhub.analytics.dataaccesslayer.backup.BackupRunRepository;
import com.mancave.barberhub.analytics.dataaccesslayer.backup.BackupStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

@Slf4j
@Service
@RequiredArgsConstructor
public class BackupService {

    private static final DateTimeFormatter FILE_TS =
            DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss").withZone(ZoneOffset.UTC);

    private final BackupRunRepository repository;
    private final ObjectProvider<JavaMailSender> mailSender;

    @Value("${spring.datasource.url}")
    private String dbUrl;
    @Value("${spring.datasource.username}")
    private String dbUser;
    @Value("${spring.datasource.password}")
    private String dbPassword;

    @Value("${app.backup.dir:./backups}")
    private String backupDir;
    @Value("${app.backup.retention-days:8}")
    private int retentionDays;
    @Value("${app.backup.schemas:customers,barbers,catalog,appointments,billing,loyalty,analytics}")
    private List<String> schemas;
    @Value("${app.backup.alert-email:}")
    private String alertEmail;
    @Value("${app.backup.mail-from:noreply@mancave-barberhub.com}")
    private String mailFrom;

    @Scheduled(cron = "${app.backup.cron:0 0 3 * * *}", zone = "${app.backup.zone:America/Toronto}")
    public void scheduledBackup() {
        runBackup();
    }

    public Optional<BackupRun> getLatest() {
        return repository.findFirstByOrderByStartedAtDesc();
    }

    public synchronized BackupRun runBackup() {
        BackupRun run = new BackupRun();
        run.setStartedAt(Instant.now());

        try {
            Path dir = Files.createDirectories(Path.of(backupDir));
            String fileName = "barberhub-" + FILE_TS.format(run.getStartedAt()) + ".dump";
            Path file = dir.resolve(fileName);

            List<String> cmd = new ArrayList<>(List.of(
                    "pg_dump",
                    "--dbname=" + dbUrl.replaceFirst("^jdbc:", ""),
                    "--username=" + dbUser,
                    "--format=custom",
                    "--no-owner",
                    "--no-privileges",
                    "--file=" + file));
            schemas.forEach(s -> cmd.add("--schema=" + s.trim()));

            Process process = startPgDump(cmd);
            String output = new String(process.getInputStream().readAllBytes());
            int exitCode = process.waitFor();
            if (exitCode != 0) {
                throw new IllegalStateException("pg_dump exited with " + exitCode + ": " + output.trim());
            }

            run.setStatus(BackupStatus.SUCCESS);
            run.setFileName(fileName);
            run.setSizeBytes(Files.size(file));
            log.info("Backup OK: {} ({} bytes)", fileName, run.getSizeBytes());

            deleteOldBackups(dir);
        } catch (Exception e) {
            log.error("Backup failed", e);
            run.setStatus(BackupStatus.FAILED);
            String msg = String.valueOf(e.getMessage());
            run.setErrorMessage(msg.length() > 1000 ? msg.substring(0, 1000) : msg);
            sendFailureEmail(run);
        }

        run.setFinishedAt(Instant.now());
        return repository.save(run);
    }

    Process startPgDump(List<String> cmd) throws IOException {
        ProcessBuilder pb = new ProcessBuilder(cmd).redirectErrorStream(true);
        pb.environment().put("PGPASSWORD", dbPassword);
        return pb.start();
    }

    void deleteOldBackups(Path dir) throws IOException {
        Instant cutoff = Instant.now().minus(Duration.ofDays(retentionDays));
        try (Stream<Path> files = Files.list(dir)) {
            for (Path f : files.filter(p -> p.toString().endsWith(".dump")).toList()) {
                if (Files.getLastModifiedTime(f).toInstant().isBefore(cutoff)) {
                    Files.delete(f);
                    log.info("Deleted old backup {}", f.getFileName());
                }
            }
        }
    }

    private void sendFailureEmail(BackupRun run) {
        JavaMailSender sender = mailSender.getIfAvailable();
        if (sender == null || alertEmail.isBlank()) {
            log.warn("Backup failed but mail is not configured; no email sent");
            return;
        }
        try {
            SimpleMailMessage msg = new SimpleMailMessage();
            msg.setFrom(mailFrom);
            msg.setTo(Arrays.stream(alertEmail.split(",")).map(String::trim).toArray(String[]::new));
            msg.setSubject("[Man Cave Barber Hub] Database backup FAILED");
            msg.setText("The database backup started at " + run.getStartedAt() + " (UTC) failed.\n\n"
                    + "Error: " + run.getErrorMessage());
            sender.send(msg);
        } catch (Exception e) {
            log.error("Could not send backup failure email", e);
        }
    }
}