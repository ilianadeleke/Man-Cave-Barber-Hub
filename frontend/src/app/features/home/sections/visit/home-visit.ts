import { Component, OnInit, computed, inject, input, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { TranslatePipe } from '@ngx-translate/core';
import { ShopInfoService } from '../../../../core/billing/shop-info.service';
import { LanguageService } from '../../../../core/i18n/language.service';
import {
  ShopDay,
  ShopHoursService,
} from '../../../admin/settings/business-hours/shop-hours.service';
import { HomeMediaService } from '../../home-media.service';
import { groupOpeningHours } from '../../opening-hours';

@Component({
  imports: [RouterLink, TranslatePipe],
  selector: 'app-home-visit',
  styleUrls: ['../home-section.css', './home-visit.css'],
  templateUrl: './home-visit.html',
})
export class HomeVisit implements OnInit {
  private readonly shopHours = inject(ShopHoursService);
  private readonly language = inject(LanguageService);
  readonly media = inject(HomeMediaService);
  readonly shop = inject(ShopInfoService);

  readonly bookLink = input<string | null>(null);

  readonly weeklyHours = signal<ShopDay[]>([]);
  readonly loading = signal(true);
  readonly failed = signal(false);
  readonly rows = computed(() => groupOpeningHours(this.weeklyHours(), this.language.current()));

  ngOnInit(): void {
    this.shopHours.get().subscribe({
      next: (schedule) => {
        this.weeklyHours.set(schedule.weeklyHours);
        this.loading.set(false);
      },
      error: () => {
        this.failed.set(true);
        this.loading.set(false);
      },
    });
  }
}
