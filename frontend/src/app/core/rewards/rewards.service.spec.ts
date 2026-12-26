import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { firstValueFrom } from 'rxjs';
import { SILENT_ERRORS } from '../errors/error.interceptor';
import { Reward, RewardRequest } from './rewards.models';
import { RewardsService } from './rewards.service';

describe('RewardsService', () => {
  let service: RewardsService;
  let http: HttpTestingController;

  const shave: Reward = {
    rewardId: 'r-1',
    name: 'Free shave',
    description: 'Hot towel',
    pointsCost: 150,
    active: true,
  };
  const request: RewardRequest = {
    name: 'Free shave',
    description: 'Hot towel',
    pointsCost: 150,
    active: true,
  };

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(RewardsService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('gets the earning rule', async () => {
    const result = firstValueFrom(service.getEarningRule());
    const req = http.expectOne('/api/v1/rewards/earning-rule');
    expect(req.request.method).toBe('GET');
    expect(req.request.context.get(SILENT_ERRORS)).toBe(true);
    req.flush({ method: 'VISIT', points: 10, updatedAt: '2026-12-25T15:00:00Z' });
    expect((await result).points).toBe(10);
  });

  it('saves the earning rule without a global error toast', async () => {
    const result = firstValueFrom(service.saveEarningRule({ method: 'DOLLAR', points: 2 }));
    const req = http.expectOne('/api/v1/rewards/earning-rule');
    expect(req.request.method).toBe('PUT');
    expect(req.request.body).toEqual({ method: 'DOLLAR', points: 2 });
    expect(req.request.context.get(SILENT_ERRORS)).toBe(true);
    req.flush({ method: 'DOLLAR', points: 2, updatedAt: '2026-12-25T15:00:00Z' });
    expect((await result).method).toBe('DOLLAR');
  });

  it('gets every reward, turned-off ones included', async () => {
    const result = firstValueFrom(service.getAllRewards());
    const req = http.expectOne('/api/v1/rewards/all');
    expect(req.request.method).toBe('GET');
    expect(req.request.context.get(SILENT_ERRORS)).toBe(true);
    req.flush([shave]);
    expect(await result).toEqual([shave]);
  });

  it('adds, updates, turns off and removes a reward', async () => {
    const added = firstValueFrom(service.addReward(request));
    const post = http.expectOne('/api/v1/rewards');
    expect(post.request.method).toBe('POST');
    expect(post.request.body).toEqual(request);
    post.flush(shave);
    expect(await added).toEqual(shave);

    const updated = firstValueFrom(service.updateReward('r-1', request));
    const put = http.expectOne('/api/v1/rewards/r-1');
    expect(put.request.method).toBe('PUT');
    put.flush(shave);
    await updated;

    const changed = firstValueFrom(service.changeRewardStatus('r-1', false));
    const patch = http.expectOne('/api/v1/rewards/r-1/status');
    expect(patch.request.method).toBe('PATCH');
    expect(patch.request.body).toEqual({ active: false });
    patch.flush({ ...shave, active: false });
    expect((await changed).active).toBe(false);

    const removed = firstValueFrom(service.removeReward('r-1'));
    const del = http.expectOne('/api/v1/rewards/r-1');
    expect(del.request.method).toBe('DELETE');
    expect(del.request.context.get(SILENT_ERRORS)).toBe(true);
    del.flush(null);
    await removed;
  });
});
