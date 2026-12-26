import { HttpErrorResponse } from '@angular/common/http';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideTranslateService } from '@ngx-translate/core';
import { Observable, of, throwError } from 'rxjs';
import { EarningRule, Reward } from '../../../core/rewards/rewards.models';
import { RewardsService } from '../../../core/rewards/rewards.service';
import { RewardsPage } from './rewards-page';

describe('RewardsPage', () => {
  let fixture: ComponentFixture<RewardsPage>;
  let component: RewardsPage;
  let page: HTMLElement;
  let api: {
    getEarningRule: ReturnType<typeof vi.fn>;
    saveEarningRule: ReturnType<typeof vi.fn>;
    getAllRewards: ReturnType<typeof vi.fn>;
    changeRewardStatus: ReturnType<typeof vi.fn>;
    removeReward: ReturnType<typeof vi.fn>;
  };

  const rule: EarningRule = { method: 'VISIT', points: 10, updatedAt: '2026-12-25T15:00:00Z' };
  const haircut: Reward = {
    rewardId: 'r-2',
    name: 'Free haircut',
    description: null,
    pointsCost: 300,
    active: true,
  };
  const shave: Reward = {
    rewardId: 'r-1',
    name: 'Free shave',
    description: 'Hot towel',
    pointsCost: 150,
    active: false,
  };

  async function load(
    rewards: Observable<Reward[]> = of([haircut, shave]),
    earningRule: Observable<EarningRule> = of(rule),
  ) {
    api = {
      getEarningRule: vi.fn(() => earningRule),
      saveEarningRule: vi.fn(),
      getAllRewards: vi.fn(() => rewards),
      changeRewardStatus: vi.fn(),
      removeReward: vi.fn(),
    };
    await TestBed.configureTestingModule({
      imports: [RewardsPage],
      providers: [provideTranslateService(), { provide: RewardsService, useValue: api }],
    }).compileComponents();

    fixture = TestBed.createComponent(RewardsPage);
    component = fixture.componentInstance;
    page = fixture.nativeElement;
    await fixture.whenStable();
  }

  const rows = () => Array.from(page.querySelectorAll('tbody tr'));

  it('shows the current points rule and every reward, cheapest first', async () => {
    await load();

    expect(component.ruleForm.getRawValue()).toEqual({ method: 'VISIT', points: 10 });
    expect(rows().length).toBe(2);
    expect(rows()[0].textContent).toContain('Free shave');
    expect(rows()[0].textContent).toContain('admin.rewards.status.off');
    expect(rows()[1].textContent).toContain('Free haircut');
    expect(rows()[1].textContent).toContain('admin.rewards.status.on');
  });

  it('shows the empty state when there are no rewards', async () => {
    await load(of([]));

    expect(rows().length).toBe(0);
    expect(page.textContent).toContain('admin.rewards.empty');
  });

  it('shows an error when the rewards or the rule cannot be loaded', async () => {
    const failure = throwError(() => new HttpErrorResponse({ status: 500 }));
    await load(failure, failure);

    expect(component.loadError()).toBeTruthy();
    expect(component.ruleLoadError()).toBeTruthy();
  });

  it('saves a new points rule and says it applies to new visits', async () => {
    await load();
    api.saveEarningRule.mockReturnValue(of({ ...rule, method: 'DOLLAR', points: 2 }));

    component.ruleForm.setValue({ method: 'DOLLAR', points: 2 });
    component.saveRule();
    fixture.detectChanges();

    expect(api.saveEarningRule).toHaveBeenCalledWith({ method: 'DOLLAR', points: 2 });
    expect(component.ruleSaved()).toBe(true);
    expect(page.textContent).toContain('admin.rewards.earning.saved');
  });

  it('does not save an invalid points rule', async () => {
    await load();

    component.ruleForm.setValue({ method: 'VISIT', points: 1001 });
    component.saveRule();

    expect(api.saveEarningRule).not.toHaveBeenCalled();
    expect(component.ruleForm.controls.points.hasError('max')).toBe(true);
  });

  it('keeps the values and shows an error when saving the rule fails', async () => {
    await load();
    api.saveEarningRule.mockReturnValue(throwError(() => new HttpErrorResponse({ status: 500 })));

    component.ruleForm.setValue({ method: 'DOLLAR', points: 2 });
    component.saveRule();

    expect(component.ruleError()).toBeTruthy();
    expect(component.ruleSaved()).toBe(false);
    expect(component.ruleForm.getRawValue()).toEqual({ method: 'DOLLAR', points: 2 });
  });

  it('turns a reward on without removing it', async () => {
    await load();
    api.changeRewardStatus.mockReturnValue(of({ ...shave, active: true }));

    component.toggle(shave);

    expect(api.changeRewardStatus).toHaveBeenCalledWith('r-1', true);
    expect(component.rewards().find((r) => r.rewardId === 'r-1')?.active).toBe(true);
    expect(component.rewards().length).toBe(2);
  });

  it('shows the error on the row when turning a reward on or off fails', async () => {
    await load();
    api.changeRewardStatus.mockReturnValue(
      throwError(() => new HttpErrorResponse({ status: 500 })),
    );

    component.toggle(haircut);

    expect(component.rowError()?.rewardId).toBe('r-2');
    expect(component.togglingId()).toBeNull();
  });

  it('adds or edits a reward from the dialog and keeps the list sorted', async () => {
    await load();

    component.openAdd();
    expect(component.formDialog()).toEqual({ reward: null });
    component.onSaved({
      rewardId: 'r-3',
      name: 'Beard trim',
      description: null,
      pointsCost: 50,
      active: true,
    });

    expect(component.formDialog()).toBeNull();
    expect(component.rewards().map((r) => r.name)).toEqual([
      'Beard trim',
      'Free shave',
      'Free haircut',
    ]);

    component.openEdit(haircut);
    expect(component.formDialog()).toEqual({ reward: haircut });
    component.closeForm();
    expect(component.formDialog()).toBeNull();
  });

  it('removes a reward only after confirming', async () => {
    await load();
    api.removeReward.mockReturnValue(of(undefined));

    component.askRemove(haircut);
    fixture.detectChanges();
    expect(page.querySelector('[role="alertdialog"]')).not.toBeNull();

    component.confirmRemove();
    expect(api.removeReward).toHaveBeenCalledWith('r-2');
    expect(component.rewards().map((r) => r.rewardId)).toEqual(['r-1']);
    expect(component.toRemove()).toBeNull();
  });

  it('keeps the reward when the removal is cancelled or fails', async () => {
    await load();

    component.askRemove(haircut);
    component.cancelRemove();
    expect(component.toRemove()).toBeNull();

    api.removeReward.mockReturnValue(throwError(() => new HttpErrorResponse({ status: 500 })));
    component.askRemove(haircut);
    component.confirmRemove();
    expect(component.removeError()).toBeTruthy();
    expect(component.rewards().length).toBe(2);

    component.toRemove.set(null);
    component.confirmRemove();
    expect(api.removeReward).toHaveBeenCalledTimes(1);
  });
});
