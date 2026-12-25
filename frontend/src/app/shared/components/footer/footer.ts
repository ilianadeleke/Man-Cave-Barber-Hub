import { Component, computed, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { TranslatePipe } from '@ngx-translate/core';
import { FOOTER_LINKS } from '../../../core/auth/authorization.config';
import { AuthorizationService } from '../../../core/auth/authorization.service';
import { ShopInfoService } from '../../../core/billing/shop-info.service';

@Component({
  imports: [RouterLink, TranslatePipe],
  selector: 'app-footer',
  styleUrl: './footer.css',
  templateUrl: './footer.html',
})
export class Footer {
  readonly year = new Date().getFullYear();
  readonly shop = inject(ShopInfoService);
  private readonly authorization = inject(AuthorizationService);
  readonly links = computed(() =>
    FOOTER_LINKS.filter(
      (link) =>
        this.authorization.allows(link.path) &&
        ((link.path !== '/login' && link.path !== '/signup') ||
          !this.authorization.state().authenticated),
    ),
  );
}
