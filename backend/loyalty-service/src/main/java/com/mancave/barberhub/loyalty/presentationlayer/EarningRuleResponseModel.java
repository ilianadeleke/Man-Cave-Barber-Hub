package com.mancave.barberhub.loyalty.presentationlayer;

import com.mancave.barberhub.loyalty.dataaccesslayer.EarningMethod;
import com.mancave.barberhub.loyalty.dataaccesslayer.EarningRule;

import java.time.Instant;

public record EarningRuleResponseModel(EarningMethod method, int points, Instant updatedAt) {

    public static EarningRuleResponseModel from(EarningRule rule) {
        return new EarningRuleResponseModel(rule.getMethod(), rule.getPoints(), rule.getUpdatedAt());
    }
}
