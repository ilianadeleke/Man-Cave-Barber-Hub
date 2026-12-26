package com.mancave.barberhub.loyalty.presentationlayer;

import com.mancave.barberhub.loyalty.businesslayer.RewardSettingsService;
import com.mancave.barberhub.loyalty.dataaccesslayer.EarningMethod;
import com.mancave.barberhub.loyalty.utils.exceptions.NotFoundException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(RewardSettingsController.class)
class RewardSettingsControllerTest {

    private static final String REWARD_BODY = """
            {"name":"Free shave","description":"Hot towel","pointsCost":150,"active":true}
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private RewardSettingsService rewardSettingsService;

    private final RewardResponseModel shave = new RewardResponseModel(UUID.randomUUID(), "Free shave", "Hot towel",
            150, true);

    @Test
    void getEarningRule_returnsTheRule() throws Exception {
        when(rewardSettingsService.getEarningRule()).thenReturn(
                new EarningRuleResponseModel(EarningMethod.VISIT, 10, Instant.parse("2026-12-25T15:00:00Z")));

        mockMvc.perform(get("/api/v1/rewards/earning-rule"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.method").value("VISIT"))
                .andExpect(jsonPath("$.points").value(10));
    }

    @Test
    void saveEarningRule_passesWhoIsSavingIt() throws Exception {
        when(rewardSettingsService.saveEarningRule(any(), eq("auth0|admin"))).thenReturn(
                new EarningRuleResponseModel(EarningMethod.DOLLAR, 2, Instant.parse("2026-12-25T15:00:00Z")));

        mockMvc.perform(put("/api/v1/rewards/earning-rule")
                        .header("X-User-Sub", "auth0|admin")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"method\":\"DOLLAR\",\"points\":2}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.method").value("DOLLAR"))
                .andExpect(jsonPath("$.points").value(2));

        verify(rewardSettingsService).saveEarningRule(new EarningRuleRequestModel(EarningMethod.DOLLAR, 2),
                "auth0|admin");
    }

    @Test
    void saveEarningRule_withPointsOutOfRange_isUnprocessable() throws Exception {
        mockMvc.perform(put("/api/v1/rewards/earning-rule")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"method\":\"VISIT\",\"points\":0}"))
                .andExpect(status().isUnprocessableEntity());

        verifyNoInteractions(rewardSettingsService);
    }

    @Test
    void getAllRewards_returnsEveryReward() throws Exception {
        when(rewardSettingsService.getAllRewards()).thenReturn(List.of(shave));

        mockMvc.perform(get("/api/v1/rewards/all"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].name").value("Free shave"))
                .andExpect(jsonPath("$[0].pointsCost").value(150));
    }

    @Test
    void addReward_returnsCreated() throws Exception {
        when(rewardSettingsService.addReward(any())).thenReturn(shave);

        mockMvc.perform(post("/api/v1/rewards").contentType(MediaType.APPLICATION_JSON).content(REWARD_BODY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.rewardId").value(shave.rewardId().toString()));
    }

    @Test
    void addReward_withoutName_isUnprocessable() throws Exception {
        mockMvc.perform(post("/api/v1/rewards").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"\",\"pointsCost\":150,\"active\":true}"))
                .andExpect(status().isUnprocessableEntity());

        verifyNoInteractions(rewardSettingsService);
    }

    @Test
    void updateReward_returnsTheReward() throws Exception {
        when(rewardSettingsService.updateReward(eq(shave.rewardId()), any())).thenReturn(shave);

        mockMvc.perform(put("/api/v1/rewards/" + shave.rewardId())
                        .contentType(MediaType.APPLICATION_JSON).content(REWARD_BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Free shave"));
    }

    @Test
    void changeRewardStatus_turnsItOff() throws Exception {
        RewardResponseModel off = new RewardResponseModel(shave.rewardId(), "Free shave", "Hot towel", 150, false);
        when(rewardSettingsService.changeRewardStatus(shave.rewardId(), false)).thenReturn(off);

        mockMvc.perform(patch("/api/v1/rewards/" + shave.rewardId() + "/status")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"active\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));
    }

    @Test
    void removeReward_returnsNoContent() throws Exception {
        mockMvc.perform(delete("/api/v1/rewards/" + shave.rewardId()))
                .andExpect(status().isNoContent());

        verify(rewardSettingsService).removeReward(shave.rewardId());
    }

    @Test
    void removeReward_unknown_isNotFound() throws Exception {
        UUID unknown = UUID.randomUUID();
        doThrow(new NotFoundException("error.reward.notFound")).when(rewardSettingsService).removeReward(unknown);

        mockMvc.perform(delete("/api/v1/rewards/" + unknown))
                .andExpect(status().isNotFound());
    }
}
