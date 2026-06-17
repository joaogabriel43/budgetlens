import { Component } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterOutlet, Router, NavigationEnd, Event } from '@angular/router';
import { filter, map } from 'rxjs';
import { NavbarComponent } from './shared/components/navbar/navbar.component';
import { AuthService } from './core/auth/auth.service';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [CommonModule, RouterOutlet, NavbarComponent],
  template: `
    @if (showNavbar) {
      <app-navbar></app-navbar>
    }
    <router-outlet></router-outlet>
  `,
  styles: [`
    :host { display: block; min-height: 100vh; background: #f5f5f5; }
  `]
})
export class AppComponent {
  showNavbar = false;
  private authRoutes = ['/login', '/register'];

  constructor(private router: Router, private authService: AuthService) {
    this.router.events.pipe(
      filter((e: Event): e is NavigationEnd => e instanceof NavigationEnd),
      map((e: NavigationEnd) => e.urlAfterRedirects)
    ).subscribe((url: string) => {
      this.showNavbar = !this.authRoutes.some(r => url.startsWith(r));
    });
  }
}
