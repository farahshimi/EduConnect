import { Component, inject, OnInit, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormBuilder, ReactiveFormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { messageErreur } from '../../core/api-error';
import { AuthService } from '../../core/auth.service';
import { ExamenApiService } from '../../core/examen-api.service';
import { Examen, TypeExamen } from '../../core/models';
import { NotificationService } from '../../core/notification.service';

@Component({
  selector: 'app-examens-list',
  imports: [ReactiveFormsModule, RouterLink, DatePipe],
  templateUrl: './examens-list.html',
  styleUrl: './examens-list.scss'
})
export class ExamensListPage implements OnInit {
  protected readonly auth = inject(AuthService);
  private readonly examenApi = inject(ExamenApiService);
  private readonly notifications = inject(NotificationService);
  private readonly fb = inject(FormBuilder);

  protected readonly examens = signal<Examen[]>([]);
  protected readonly loading = signal(false);
  protected readonly error = signal<string | null>(null);

  protected readonly filters = this.fb.nonNullable.group({
    matiere: [''],
    classe: [''],
    date: [''],
    type: ['' as TypeExamen | ''],
    q: ['']
  });

  ngOnInit(): void {
    this.charger();
  }

  protected charger(): void {
    const value = this.filters.getRawValue();
    this.loading.set(true);
    this.error.set(null);

    this.examenApi
      .lister({
        matiere: value.matiere || undefined,
        classe: value.classe || undefined,
        date: value.date || undefined,
        type: value.type || undefined,
        q: value.q || undefined
      })
      .subscribe({
        next: (examens) => {
          this.examens.set(examens);
          this.loading.set(false);
        },
        error: (error: unknown) => {
          this.loading.set(false);
          this.error.set(messageErreur(error));
        }
      });
  }

  protected reinitialiser(): void {
    this.filters.reset({ matiere: '', classe: '', date: '', type: '', q: '' });
    this.charger();
  }

  protected supprimer(examen: Examen): void {
    const confirme = window.confirm(
      `Supprimer l'examen "${examen.matiere}" du ${examen.dateExamen} ? Ses résultats seront aussi supprimés.`
    );
    if (!confirme) {
      return;
    }

    this.examenApi.supprimer(examen.idExamen).subscribe({
      next: () => {
        this.notifications.success('Examen supprimé.');
        this.charger();
      },
      error: (error: unknown) => this.notifications.error(messageErreur(error))
    });
  }

  protected typeClass(type: TypeExamen): string {
    switch (type) {
      case 'FINAL':
        return 'badge-danger';
      case 'RATTRAPAGE':
        return 'badge-warning';
      default:
        return 'badge-primary';
    }
  }
}
