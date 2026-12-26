import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { silentErrors } from '../errors/error.interceptor';
import { EarningRule, EarningRuleRequest, Reward, RewardRequest } from './rewards.models';

/** Admin calls for the reward system (REWARD-02). The gateway allows them for ADMIN only. */
@Injectable({ providedIn: 'root' })
export class RewardsService {
  private http = inject(HttpClient);
  private baseUrl = `${environment.apiUrl}/rewards`;

  getEarningRule(): Observable<EarningRule> {
    return this.http.get<EarningRule>(`${this.baseUrl}/earning-rule`);
  }

  // Form save: the page shows the error next to the form, so no global toast.
  saveEarningRule(request: EarningRuleRequest): Observable<EarningRule> {
    return this.http.put<EarningRule>(`${this.baseUrl}/earning-rule`, request, {
      context: silentErrors(),
    });
  }

  getAllRewards(): Observable<Reward[]> {
    return this.http.get<Reward[]>(`${this.baseUrl}/all`);
  }

  addReward(request: RewardRequest): Observable<Reward> {
    return this.http.post<Reward>(this.baseUrl, request, { context: silentErrors() });
  }

  updateReward(rewardId: string, request: RewardRequest): Observable<Reward> {
    return this.http.put<Reward>(`${this.baseUrl}/${rewardId}`, request, {
      context: silentErrors(),
    });
  }

  changeRewardStatus(rewardId: string, active: boolean): Observable<Reward> {
    return this.http.patch<Reward>(
      `${this.baseUrl}/${rewardId}/status`,
      { active },
      { context: silentErrors() },
    );
  }

  removeReward(rewardId: string): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/${rewardId}`, { context: silentErrors() });
  }
}
