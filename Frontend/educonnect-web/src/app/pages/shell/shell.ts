import { Component, computed, inject, signal } from '@angular/core';
import { Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService } from '../../core/auth.service';
import { NotificationService } from '../../core/notification.service';

interface NavItem {
  path: string;
  label: string;
  icon: string;
  exact?: boolean;
}

@Component({
  selector: 'app-shell',
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  templateUrl: './shell.html',
  styleUrl: './shell.scss'
})
export class Shell {
  protected readonly auth = inject(AuthService);
  protected readonly notifications = inject(NotificationService);
  private readonly router = inject(Router);

  protected readonly navOpen = signal(false);

  protected readonly navItems = computed<NavItem[]>(() => {
    const items: NavItem[] = [
      {
        path: '/dashboard',
        label: 'Tableau de bord',
        icon: '◈',
        exact: true
      },
      {
        path: '/examens',
        label: 'Examens',
        icon: '▦'
      },
      {
        path: '/resultats',
        label: 'Résultats',
        icon: '✓'
      },
      {
        path: '/internships',
        label: 'Offres de stage',
        icon: '▣',
        exact: this.auth.isStaff()
      }
    ];

    if (this.auth.isStaff()) {
      items.splice(1, 0, { path: '/etudiants', label: 'Étudiants', icon: '◎' });
      items.push({ path: '/statistiques', label: 'Statistiques', icon: '↗' });
      items.push({
        path: '/internships/candidatures',
        label: 'Candidatures',
        icon: '▤'
      });

      items.push({
        path: '/statistiques',
        label: 'Statistiques',
        icon: '↗'
      });
    }

    return items;
  });

  protected readonly roleLabel = computed(() => {
    const roles = this.auth.roles();
    return roles.length ? roles.join(' · ') : 'Utilisateur';
  });

  protected readonly initials = computed(() => {
    const name = this.auth.username().trim();

    if (!name) {
      return 'EC';
    }

    const parts = name.split(/[\s._-]+/).filter(Boolean);

    return parts
      .slice(0, 2)
      .map((part) => part.charAt(0).toUpperCase())
      .join('');
  });

  protected toggleNav(): void {
    this.navOpen.update((open) => !open);
  }

  protected closeNav(): void {
    this.navOpen.set(false);
  }

  protected logout(): void {
    this.auth.logout();
    void this.router.navigate(['/login']);
  }

  protected dismissToast(id: number): void {
    this.notifications.remove(id);
  }
}