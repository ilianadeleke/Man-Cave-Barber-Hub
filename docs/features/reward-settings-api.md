# REWARD-02 / MCBH-53 — Reward settings

Back to [Documentation guide](../documentation.md)

Owned by **loyalty-service** (7006); clients use the API gateway (8080). Page: `/admin/rewards` (Admin only).

## Endpoints

All of them are **Admin only** at the gateway (`/api/v1/rewards/**`). REWARD-01 will add the customer reads.

| Method | Path | Body | Success |
| --- | --- | --- | --- |
| GET | `/api/v1/rewards/earning-rule` | | 200 `{"method":"VISIT","points":10,"updatedAt":"..."}` |
| PUT | `/api/v1/rewards/earning-rule` | `{"method":"VISIT" or "DOLLAR","points":1-1000}` | 200, the saved rule |
| GET | `/api/v1/rewards/all` | | 200, every reward (turned-off ones too), cheapest first |
| POST | `/api/v1/rewards` | `{"name","description","pointsCost":1-100000,"active"}` | 201, the reward |
| PUT | `/api/v1/rewards/{rewardId}` | same as POST | 200, the reward |
| PATCH | `/api/v1/rewards/{rewardId}/status` | `{"active":true/false}` | 200, the reward |
| DELETE | `/api/v1/rewards/{rewardId}` | | 204 |

Errors: 422 with field errors for invalid values, 404 `error.reward.notFound` for an unknown reward. Messages are
in English and French (`messages.properties`, `messages_fr.properties`).

## Choices

- **One earning rule** (`earning_rule`, a single row with `id = 1`, like `shop_billing_settings`). The migration
  creates the default: 10 points per visit. The admin can only change it, not delete it.
- **Per dollar** uses the service price **before tax** (the price appointments store) and counts whole dollars
  only: $34.99 at 2 points per dollar gives 68 points. Taxes and tips never earn points.
- **Changes apply to new visits only.** The rule is read when a visit is completed. REWARD-01 must call
  `EarningRule.pointsFor(amountSpent)` at that moment and **store the result with the visit**, never recompute
  old visits from the current rule.
- **Turn off vs remove:** turning a reward off keeps it but hides it from customers (REWARD-01 shows only
  `active = true`). Removing deletes the row.
- **For REWARD-03:** once redemptions exist, a reward that was already redeemed must not be deleted (it would break
  the history). Refuse the DELETE with a `ConflictException` and tell the admin to turn it off instead.
- Reward names are text the admin types, so they are shown as typed, in one language.
