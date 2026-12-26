import { HttpErrorResponse } from '@angular/common/http';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideTranslateService } from '@ngx-translate/core';
import { of, throwError } from 'rxjs';
import { Reward } from '../../../core/rewards/rewards.models';
import { RewardsService } from '../../../core/rewards/rewards.service';
import { RewardFormDialog } from './reward-form-dialog';

describe('RewardFormDialog', () => {
  let fixture: ComponentFixture<RewardFormDialog>;
  let dialog: RewardFormDialog;
  let api: { addReward: ReturnType<typeof vi.fn>; updateReward: ReturnType<typeof vi.fn> };

  const shave: Reward = {
    rewardId: 'r-1',
    name: 'Free shave',
    description: null,
    pointsCost: 150,
    active: true,
  };

  async function open(reward: Reward | null) {
    api = { addReward: vi.fn(), updateReward: vi.fn() };
    await TestBed.configureTestingModule({
      imports: [RewardFormDialog],
      providers: [provideTranslateService(), { provide: RewardsService, useValue: api }],
    }).compileComponents();

    fixture = TestBed.createComponent(RewardFormDialog);
    fixture.componentRef.setInput('reward', reward);
    dialog = fixture.componentInstance;
    await fixture.whenStable();
  }

  it('adds a reward with trimmed text and no empty description', async () => {
    await open(null);
    api.addReward.mockReturnValue(of(shave));
    const saved = vi.fn();
    dialog.saved.subscribe(saved);

    dialog.form.setValue({
      name: '  Free shave ',
      description: '   ',
      pointsCost: 150,
      active: true,
    });
    dialog.submit();

    expect(api.addReward).toHaveBeenCalledWith({
      name: 'Free shave',
      description: null,
      pointsCost: 150,
      active: true,
    });
    expect(saved).toHaveBeenCalledWith(shave);
  });

  it('fills the form when editing and saves with the reward id', async () => {
    await open(shave);
    expect(dialog.form.getRawValue()).toEqual({
      name: 'Free shave',
      description: '',
      pointsCost: 150,
      active: true,
    });
    api.updateReward.mockReturnValue(of({ ...shave, pointsCost: 200 }));

    dialog.form.controls.pointsCost.setValue(200);
    dialog.submit();

    expect(api.updateReward).toHaveBeenCalledWith(
      'r-1',
      expect.objectContaining({ pointsCost: 200 }),
    );
  });

  it('does not call the API while the form is invalid', async () => {
    await open(null);

    dialog.form.setValue({ name: '', description: '', pointsCost: 0, active: true });
    dialog.submit();

    expect(api.addReward).not.toHaveBeenCalled();
    expect(dialog.form.controls.name.touched).toBe(true);
    expect(dialog.form.controls.pointsCost.hasError('min')).toBe(true);
  });

  it('refuses a points cost that is not a whole number or is too high', async () => {
    await open(null);

    dialog.form.controls.pointsCost.setValue(10.5);
    expect(dialog.form.controls.pointsCost.hasError('wholeNumber')).toBe(true);
    dialog.form.controls.pointsCost.setValue(100001);
    expect(dialog.form.controls.pointsCost.hasError('max')).toBe(true);
  });

  it('keeps the form open and shows an error when the save fails', async () => {
    await open(null);
    api.addReward.mockReturnValue(throwError(() => new HttpErrorResponse({ status: 500 })));
    const saved = vi.fn();
    dialog.saved.subscribe(saved);

    dialog.form.setValue({ name: 'Free shave', description: '', pointsCost: 150, active: true });
    dialog.submit();

    expect(saved).not.toHaveBeenCalled();
    expect(dialog.formError()).toBeTruthy();
    expect(dialog.submitting()).toBe(false);
  });
});
