import { CommonModule } from '@angular/common';
import { AfterViewInit, Component, ElementRef, OnDestroy, OnInit, ViewChild, inject } from '@angular/core';
import { FormsModule, FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ApiService, RsvpEntry, RsvpStats, Wish } from './api.service';
import { WEDDING_CONFIG } from './wedding-config';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [CommonModule, FormsModule, ReactiveFormsModule],
  templateUrl: './app.component.html',
  styleUrl: './app.component.css'
})
export class AppComponent implements OnInit, AfterViewInit, OnDestroy {
  readonly wedding = WEDDING_CONFIG;
  readonly rsvpForm = inject(FormBuilder).nonNullable.group({
    name: ['', [Validators.required, Validators.maxLength(120)]],
    phone: ['', [Validators.required, Validators.maxLength(30)]],
    attending: [true, Validators.required],
    pax: [1, [Validators.required, Validators.min(1), Validators.max(10)]],
    message: ['', Validators.maxLength(500)]
  });
  submitted = false;
  submitting = false;
  submitError = '';
  countdown = '';
  adminOpen = false;
  adminToken = '';
  adminError = '';
  adminLoading = false;
  adminEntries: RsvpEntry[] = [];
  adminStats: RsvpStats | null = null;
  wishes: Wish[] = [];
  coverVisible = true;
  coverOpen = false;
  musicPlaying = false;
  @ViewChild('openButton') private openButton?: ElementRef<HTMLButtonElement>;
  @ViewChild('bgMusic') private bgMusic?: ElementRef<HTMLAudioElement>;
  @ViewChild('successMessage') private successMessage?: ElementRef<HTMLElement>;
  private timer?: ReturnType<typeof setInterval>;
  private coverTimer?: ReturnType<typeof setTimeout>;
  private readonly api = inject(ApiService);

  get coverDate(): string {
    return this.wedding.dateLabel.replaceAll('/', ' · ');
  }

  get googleCalendarUrl(): string {
    const params = new URLSearchParams({
      action: 'TEMPLATE',
      text: this.wedding.eventTitle,
      dates: `${this.toUtcStamp(this.wedding.dateIso)}/${this.toUtcStamp(this.wedding.dateEndIso)}`,
      details: `Dengan penuh kesyukuran, kami menjemput anda ke majlis perkahwinan kami.\n\nLokasi: ${this.wedding.mapsUrl}`,
      location: `${this.wedding.venue} ${this.wedding.address}`
    });
    return `https://calendar.google.com/calendar/render?${params.toString()}`;
  }

  private toUtcStamp(iso: string): string {
    const date = new Date(iso);
    const pad = (value: number) => String(value).padStart(2, '0');
    return `${date.getUTCFullYear()}${pad(date.getUTCMonth() + 1)}${pad(date.getUTCDate())}T${pad(date.getUTCHours())}${pad(date.getUTCMinutes())}00Z`;
  }

  ngOnInit(): void {
    this.updateCountdown();
    this.timer = setInterval(() => this.updateCountdown(), 1000);
    this.loadWishes();
    const params = new URLSearchParams(window.location.search);
    this.adminOpen = params.has('admin');
    let alreadyOpened = false;
    try {
      alreadyOpened = sessionStorage.getItem('invitation-opened') === '1';
    } catch {
      // storage may be unavailable in private mode
    }
    if (this.adminOpen || alreadyOpened) {
      this.coverVisible = false;
      this.coverOpen = true;
    } else {
      document.body.style.overflow = 'hidden';
    }
  }

  ngAfterViewInit(): void {
    if (this.coverVisible) this.openButton?.nativeElement.focus();
  }

  ngOnDestroy(): void {
    if (this.timer) clearInterval(this.timer);
    if (this.coverTimer) clearTimeout(this.coverTimer);
    document.body.style.overflow = '';
  }

  openInvitation(): void {
    if (this.coverOpen) return;
    this.coverOpen = true;
    try {
      sessionStorage.setItem('invitation-opened', '1');
    } catch {
      // storage may be unavailable in private mode
    }
    document.body.style.overflow = '';
    if (this.wedding.musicUrl) {
      this.startMusic();
    }
    this.coverTimer = setTimeout(() => { this.coverVisible = false; }, 1000);
  }

  toggleMusic(): void {
    const audio = this.bgMusic?.nativeElement;
    if (!audio) return;
    if (audio.paused) {
      audio.play().catch(() => { this.musicPlaying = false; });
    } else {
      audio.pause();
    }
  }

  private startMusic(): void {
    const audio = this.bgMusic?.nativeElement;
    if (!audio) return;
    audio.volume = 0.55;
    audio.play().catch(() => { this.musicPlaying = false; });
  }

  submitRsvp(): void {
    this.submitError = '';
    if (this.rsvpForm.invalid) {
      this.rsvpForm.markAllAsTouched();
      return;
    }

    this.submitting = true;
    this.api.submitRsvp(this.rsvpForm.getRawValue()).subscribe({
      next: () => {
        this.submitted = true;
        this.submitting = false;
        this.loadWishes();
        setTimeout(() => {
          const el = this.successMessage?.nativeElement;
          if (!el) return;
          el.scrollIntoView({
            behavior: matchMedia('(prefers-reduced-motion: reduce)').matches ? 'auto' : 'smooth',
            block: 'center'
          });
          el.focus({ preventScroll: true });
        });
      },
      error: () => {
        this.submitting = false;
        this.submitError = 'RSVP tidak berjaya dihantar. Sila cuba lagi.';
      }
    });
  }

  private loadWishes(): void {
    this.api.getWishes().subscribe({
      next: wishes => { this.wishes = wishes; },
      error: () => { this.wishes = []; }
    });
  }

  loadAdmin(): void {
    this.adminError = '';
    this.adminLoading = true;
    this.api.getAdminStats(this.adminToken).subscribe({
      next: stats => {
        this.adminStats = stats;
        this.api.getAdminRsvps(this.adminToken).subscribe({
          next: entries => {
            this.adminEntries = entries;
            this.adminLoading = false;
          },
          error: () => this.adminRequestFailed()
        });
      },
      error: () => this.adminRequestFailed()
    });
  }

  downloadCsv(): void {
    this.api.exportCsv(this.adminToken).subscribe({
      next: blob => {
        const url = URL.createObjectURL(blob);
        const link = document.createElement('a');
        link.href = url;
        link.download = 'rsvp.csv';
        link.click();
        URL.revokeObjectURL(url);
      },
      error: () => this.adminRequestFailed()
    });
  }

  private adminRequestFailed(): void {
    this.adminLoading = false;
    this.adminError = 'Token tidak sah atau server tidak dapat dicapai.';
  }

  private updateCountdown(): void {
    if (!this.wedding.dateIso) {
      this.countdown = 'Tarikh akan dikemaskini';
      return;
    }
    const targetTime = new Date(this.wedding.dateIso).getTime();
    if (Number.isNaN(targetTime)) {
      this.countdown = 'Format tarikh tidak sah';
      return;
    }

    const distance = targetTime - Date.now();
    if (distance <= 0) {
      this.countdown = 'Hari bahagia telah tiba';
      return;
    }
    const days = Math.floor(distance / 86400000);
    const hours = Math.floor(distance / 3600000) % 24;
    const minutes = Math.floor(distance / 60000) % 60;
    const seconds = Math.floor(distance / 1000) % 60;
    this.countdown = `${days} hari ${hours} jam ${minutes} minit ${seconds} saat`;
  }
}
