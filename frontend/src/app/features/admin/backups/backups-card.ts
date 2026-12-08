import { DatePipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { BackupRun, BackupService } from './backup.service';

@Component({
  selector: 'app-backups-card',
  imports: [DatePipe],
  template: `
    <section class="card">
      <h2>Backups</h2>

      @if (latest(); as b) {
        <p>Date: {{ b.finishedAt | date: 'longDate' }}</p>
        <p>Time: {{ b.finishedAt | date: 'shortTime' }}</p>
        <p>
          Status:
          <strong [class.ok]="b.status === 'SUCCESS'" [class.fail]="b.status === 'FAILED'">
            {{ b.status }}
          </strong>
        </p>
        @if (b.errorMessage) {
          <p class="fail">{{ b.errorMessage }}</p>
        }
      } @else {
        <p>No backup yet.</p>
      }

      <button type="button" (click)="runNow()" [disabled]="running()">
        {{ running() ? 'Running…' : 'Run backup now' }}
      </button>

      @if (error()) {
        <p class="fail" role="alert">{{ error() }}</p>
      }
    </section>
  `,
  styles: `
    .card { border: 1px solid #ccc; border-radius: 8px; padding: 1rem; max-width: 320px; }
    .ok { color: green; }
    .fail { color: #b00020; }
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
      error: () => this.error.set('Could not load backup status.'),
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
        this.error.set('Backup request failed.');
        this.running.set(false);
      },
    });
  }
}
