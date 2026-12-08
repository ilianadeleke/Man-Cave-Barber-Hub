package com.mancave.barberhub.analytics.presentationlayer.backup;

import com.mancave.barberhub.analytics.businesslayer.backup.BackupService;
import com.mancave.barberhub.analytics.dataaccesslayer.backup.BackupRun;
import com.mancave.barberhub.analytics.dataaccesslayer.backup.BackupStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Optional;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(BackupController.class)
class BackupControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private BackupService backupService;

    @Test
    void latest_returns204_whenNoBackupYet() throws Exception {
        when(backupService.getLatest()).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/v1/backups/latest"))
                .andExpect(status().isNoContent());
    }

    @Test
    void runNow_returnsTheNewBackup() throws Exception {
        BackupRun run = new BackupRun();
        run.setStatus(BackupStatus.SUCCESS);
        run.setFileName("barberhub-test.dump");
        when(backupService.runBackup()).thenReturn(run);

        mockMvc.perform(post("/api/v1/backups"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUCCESS"))
                .andExpect(jsonPath("$.fileName").value("barberhub-test.dump"));
    }
}