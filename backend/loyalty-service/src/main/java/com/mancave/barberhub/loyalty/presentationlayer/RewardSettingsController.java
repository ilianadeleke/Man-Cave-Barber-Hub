package com.mancave.barberhub.loyalty.presentationlayer;

import com.mancave.barberhub.loyalty.businesslayer.RewardSettingsService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/** Admin only (REWARD-02): the gateway checks the ADMIN role for /api/v1/rewards/**. */
@RestController
@RequestMapping("/api/v1/rewards")
@RequiredArgsConstructor
public class RewardSettingsController {

    private final RewardSettingsService rewardSettingsService;

    @GetMapping("/earning-rule")
    public EarningRuleResponseModel getEarningRule() {
        return rewardSettingsService.getEarningRule();
    }

    @PutMapping("/earning-rule")
    public EarningRuleResponseModel saveEarningRule(
            @Valid @RequestBody EarningRuleRequestModel request,
            @RequestHeader(value = "X-User-Sub", required = false) String userSub) {
        return rewardSettingsService.saveEarningRule(request, userSub);
    }

    @GetMapping("/all")
    public List<RewardResponseModel> getAllRewards() {
        return rewardSettingsService.getAllRewards();
    }

    @PostMapping
    public ResponseEntity<RewardResponseModel> addReward(@Valid @RequestBody RewardRequestModel request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(rewardSettingsService.addReward(request));
    }

    @PutMapping("/{rewardId}")
    public RewardResponseModel updateReward(@PathVariable UUID rewardId,
                                            @Valid @RequestBody RewardRequestModel request) {
        return rewardSettingsService.updateReward(rewardId, request);
    }

    @PatchMapping("/{rewardId}/status")
    public RewardResponseModel changeRewardStatus(@PathVariable UUID rewardId,
                                                  @Valid @RequestBody RewardStatusRequestModel request) {
        return rewardSettingsService.changeRewardStatus(rewardId, request.active());
    }

    @DeleteMapping("/{rewardId}")
    public ResponseEntity<Void> removeReward(@PathVariable UUID rewardId) {
        rewardSettingsService.removeReward(rewardId);
        return ResponseEntity.noContent().build();
    }
}
