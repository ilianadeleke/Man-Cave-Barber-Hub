import { Component, OnInit, inject, signal } from '@angular/core';
import { TranslatePipe } from '@ngx-translate/core';
import { LocalDatePipe } from '../../../shared/pipes/local-date.pipe';
import { BackupRun, BackupService } from './backup.service';

@Component({
  selector: 'app-backups-card',
  imports: [TranslatePipe, LocalDatePipe],
  template: `
    <section class="card">
      <h2>{{ 'backups.title' | translate }}</h2>

      @if (latest(); as b) {
        <p>{{ 'backups.date' | translate }}: {{ b.finishedAt | localDate: 'longDate' }}</p>
        <p>{{ 'backups.time' | translate }}: {{ b.finishedAt | localDate: 'shortTime' }}</p>
        <p>
          {{ 'backups.status' | translate }}:
          <strong [class.ok]="b.status === 'SUCCESS'" [class.fail]="b.status === 'FAILED'">
            {{ 'backups.result.' + b.status | translate }}
          </strong>
        </p>
        @if (b.errorMessage) {
          <p class="fail">{{ b.errorMessage }}</p>
        }
      } @else {
        <p>{{ 'backups.none' | translate }}</p>
      }

      <button type="button" (click)="runNow()" [disabled]="running()">
        {{ (running() ? 'backups.running' : 'backups.runNow') | translate }}
      </button>

      @if (error()) {
        <p class="fail" role="alert">{{ error()! | translate }}</p>
      }
    </section>
  `,
  styles: `
    .card {
      border: 1px solid #ccc;
      border-radius: 8px;
      padding: 1rem;
      max-width: 320px;
    }
    .ok {
      color: green;
    }
    .fail {
      color: #b00020;
    }
  `,
})
export class BackupsCard implements OnInit {
  private backupService = inject(BackupService);

  latest = signal<BackupRun | null>(null);
  running = signal(false);
  error = signal<string | null>(null);

  ngOnInit() {
    this.backupService.getLatest().subscribe({
      next: (run) => this.latest.set(run),
      error: () => this.error.set('backups.loadError'),
    });
  }

  runNow() {
    this.running.set(true);
    this.error.set(null);
    this.backupService.runNow().subscribe({
      next: (run) => {
        this.latest.set(run);
        this.running.set(false);
      },
      error: () => {
        this.error.set('backups.runError');
        this.running.set(false);
      },
    });
  }
}
