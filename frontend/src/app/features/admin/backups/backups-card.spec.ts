import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { TranslateService, provideTranslateService } from '@ngx-translate/core';
import { BackupsCard } from './backups-card';

const run = {
  id: 1,
  startedAt: '2026-12-08T02:18:11Z',
  finishedAt: '2026-12-08T02:18:11Z',
  fileName: 'barberhub-test.dump',
  sizeBytes: 100,
};

describe('BackupsCard', () => {
  let fixture: ComponentFixture<BackupsCard>;
  let http: HttpTestingController;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [BackupsCard],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        provideTranslateService({ fallbackLang: 'en' }),
      ],
    }).compileComponents();

    const translate = TestBed.inject(TranslateService);
    translate.setTranslation('en', {
      backups: {
        none: 'No backup yet.',
        runNow: 'Run backup now',
        result: { SUCCESS: 'Success', FAILED: 'Failed' },
      },
    });
    translate.use('en');

    http = TestBed.inject(HttpTestingController);
    fixture = TestBed.createComponent(BackupsCard);
    fixture.detectChanges();
  });

  afterEach(() => http.verify());

  it('shows the latest backup', async () => {
    http
      .expectOne('/api/v1/backups/latest')
      .flush({ ...run, status: 'SUCCESS', errorMessage: null });
    await fixture.whenStable();

    expect(fixture.nativeElement.textContent).toContain('Success');
  });

  it('updates the card after "Run backup now"', async () => {
    http.expectOne('/api/v1/backups/latest').flush(null, { status: 204, statusText: 'No Content' });
    await fixture.whenStable();
    expect(fixture.nativeElement.textContent).toContain('No backup yet.');

    fixture.nativeElement.querySelector('button').click();
    http
      .expectOne({ method: 'POST', url: '/api/v1/backups' })
      .flush({ ...run, status: 'FAILED', errorMessage: 'disk full' });
    await fixture.whenStable();

    const text = fixture.nativeElement.textContent;
    expect(text).toContain('Failed');
    expect(text).toContain('disk full');
  });
});
