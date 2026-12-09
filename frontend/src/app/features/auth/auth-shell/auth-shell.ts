import { Component } from '@angular/core';


@Component({
  selector: 'app-auth-shell',
  styleUrl: './auth-shell.css',
  template: `
    <section class="auth-shell">
      <div class="auth-card">
        <ng-content />
      </div>
    </section>
  `,
})
export class AuthShell {}
