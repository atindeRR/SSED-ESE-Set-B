import { Component, OnInit } from '@angular/core';
import { bootstrapApplication } from '@angular/platform-browser';
import { HttpClient, HttpErrorResponse, provideHttpClient } from '@angular/common/http';
import { CommonModule } from '@angular/common';

interface MenuItem {
  id: number;
  name: string;
  price: number;
}

interface OrderResponse {
  message: string;
  orderId: string;
  totalAmount?: number;
  items: Array<{
    id: number;
    name: string;
    price: number;
    quantity: number;
  }>;
}

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [CommonModule],
  template: `
    <main>
      <header>
        <h1>Campus Eats</h1>
        <p>Order freshly prepared dishes from the demo menu</p>
      </header>

      <div *ngIf="loading" class="banner info" role="status">
        Loading menu from backend...
      </div>

      <div *ngIf="errorMessage" class="banner error" role="alert">
        <span>{{ errorMessage }}</span>
        <button *ngIf="!loading && menu.length === 0" type="button" class="retry-btn" (click)="loadMenu()">
          Retry
        </button>
      </div>

      <div *ngIf="successMessage" class="banner success" role="status">
        {{ successMessage }}
      </div>

      <section *ngIf="!loading && menu.length > 0" aria-label="Menu items">
        <article *ngFor="let item of menu">
          <h2>{{ item.name }}</h2>
          <strong class="price">₹{{ item.price }}</strong>
          <button
            type="button"
            [disabled]="submittingItemId !== null"
            (click)="placeDemoOrder(item)">
            {{ submittingItemId === item.id ? 'Placing Order...' : 'Place Demo Order' }}
          </button>
        </article>
      </section>

      <p *ngIf="!loading && !errorMessage && menu.length === 0" class="empty">
        No menu items are currently available.
      </p>
    </main>
  `,
})
class AppComponent implements OnInit {
  menu: MenuItem[] = [];
  loading = true;
  submittingItemId: number | null = null;
  successMessage = '';
  errorMessage = '';

  constructor(private readonly http: HttpClient) {}

  ngOnInit(): void {
    this.loadMenu();
  }

  loadMenu(): void {
    this.loading = true;
    this.errorMessage = '';

    this.http.get<MenuItem[]>('/api/menu').subscribe({
      next: (data) => {
        this.menu = Array.isArray(data) ? data : [];
        this.loading = false;
      },
      error: (err: HttpErrorResponse) => {
        this.menu = [];
        this.loading = false;
        this.errorMessage = this.formatError(err, 'Backend unavailable. Please try again shortly.');
      },
    });
  }

  placeDemoOrder(item: MenuItem): void {
    if (this.submittingItemId !== null) {
      return;
    }

    this.submittingItemId = item.id;
    this.successMessage = '';
    this.errorMessage = '';

    this.http
      .post<OrderResponse>('/api/orders', {
        items: [{ id: item.id, name: item.name, price: item.price, quantity: 1 }],
      })
      .subscribe({
        next: (data) => {
          this.submittingItemId = null;
          const totalText = data.totalAmount !== undefined ? ` (Total: ₹${data.totalAmount})` : '';
          this.successMessage = `${data.message} — Reference: ${data.orderId}${totalText}`;
        },
        error: (err: HttpErrorResponse) => {
          this.submittingItemId = null;
          this.errorMessage = this.formatError(err, 'Could not place order. Please try again.');
        },
      });
  }

  private formatError(err: HttpErrorResponse, fallback: string): string {
    const serverMessage = err.error && typeof err.error === 'object' ? err.error.message : '';
    return typeof serverMessage === 'string' && serverMessage.trim().length > 0
      ? serverMessage
      : fallback;
  }
}

bootstrapApplication(AppComponent, { providers: [provideHttpClient()] }).catch(console.error);
