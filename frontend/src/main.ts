import { Component } from '@angular/core';
import { bootstrapApplication } from '@angular/platform-browser';
import { HttpClient, provideHttpClient } from '@angular/common/http';
import { CommonModule } from '@angular/common';

interface MenuItem {
  id: number;
  name: string;
  description?: string;
  price: number;
}

interface OrderRecord {
  orderId: string;
  total: number;
  status: string;
  createdAt?: string;
  items: MenuItem[];
}

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [CommonModule],
  template: `
    <main>
      <header>
        <div class="badge">Kubernetes &bull; Spring Boot &bull; MySQL</div>
        <h1>Campus Eats</h1>
        <p>Online Food Ordering System &mdash; Browse the menu and submit demo orders</p>
      </header>

      <div *ngIf="message" class="banner" [class.error]="isError">
        {{ message }}
      </div>

      <section class="menu-grid">
        <article *ngFor="let item of menu" class="card">
          <div class="card-top">
            <h2>{{ item.name }}</h2>
            <p class="desc" *ngIf="item.description">{{ item.description }}</p>
          </div>
          <div class="card-bottom">
            <strong class="price">&#8377;{{ item.price }}</strong>
            <button type="button" (click)="order(item)" [disabled]="submitting">
              Place demo order
            </button>
          </div>
        </article>
      </section>

      <section class="orders-panel" *ngIf="orders.length > 0">
        <h2>Recent Persisted Orders</h2>
        <div class="order-list">
          <div class="order-row" *ngFor="let o of orders.slice(0, 5)">
            <div>
              <strong>{{ o.orderId }}</strong>
              <span class="order-items" *ngIf="o.items && o.items.length">
                &mdash; {{ formatItems(o.items) }}
              </span>
            </div>
            <div class="order-meta">
              <span class="status-pill">{{ o.status }}</span>
              <strong>&#8377;{{ o.total }}</strong>
            </div>
          </div>
        </div>
      </section>
    </main>
  `,
})
class AppComponent {
  menu: MenuItem[] = [];
  orders: OrderRecord[] = [];
  message = '';
  isError = false;
  submitting = false;

  constructor(private http: HttpClient) {
    this.loadMenu();
    this.loadOrders();
  }

  loadMenu() {
    this.http.get<MenuItem[]>('/api/menu').subscribe({
      next: (data) => {
        this.menu = data;
      },
      error: () => {
        this.isError = true;
        this.message = 'Backend unavailable';
      },
    });
  }

  loadOrders() {
    this.http.get<OrderRecord[]>('/api/orders').subscribe({
      next: (data) => {
        this.orders = data;
      },
      error: () => {
        // Non-blocking if orders table is empty or still warming up
      },
    });
  }

  order(item: MenuItem) {
    this.submitting = true;
    this.http.post<any>('/api/orders', { items: [item] }).subscribe({
      next: (data) => {
        this.isError = false;
        this.message = `${data.message} — ${data.orderId} (₹${data.total})`;
        this.submitting = false;
        this.loadOrders();
      },
      error: () => {
        this.isError = true;
        this.message = 'Could not place order';
        this.submitting = false;
      },
    });
  }

  formatItems(items: MenuItem[]): string {
    return items.map((i) => i.name).join(', ');
  }
}

bootstrapApplication(AppComponent, { providers: [provideHttpClient()] }).catch(console.error);
