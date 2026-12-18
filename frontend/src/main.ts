import { Component } from '@angular/core';
import { bootstrapApplication } from '@angular/platform-browser';
import { HttpClient, provideHttpClient } from '@angular/common/http';
import { CommonModule } from '@angular/common';

interface MenuItem {
  id: number;
  name: string;
  price: number;
}

interface OrderRecord {
  orderId: string;
  items: MenuItem[];
  totalAmount: number;
  createdAt: string;
}

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [CommonModule],
  template: `
    <main class="shell">
      <header class="hero">
        <div class="brand-badge">SAFFRONBITE KITCHEN</div>
        <h1>SaffronBite</h1>
        <p class="tagline">Classic Plates, Rolls &amp; Coolers</p>
      </header>

      <div class="banner" *ngIf="message" [class.error]="isError">{{ message }}</div>

      <section class="section-block">
        <div class="section-head">
          <h2>Vegetarian Menu</h2>
          <span class="pill">{{ menu.length }} Signature Dishes</span>
        </div>
        <div class="menu-grid">
          <article class="card" *ngFor="let item of menu">
            <div class="card-top">
              <span class="veg-dot" title="Pure Veg">●</span>
              <span class="item-id">#{{ item.id }}</span>
            </div>
            <h3>{{ item.name }}</h3>
            <div class="card-footer">
              <strong class="price">₹{{ item.price }}</strong>
              <button (click)="order(item)" [disabled]="submitting">Place Order</button>
            </div>
          </article>
        </div>
      </section>

      <section class="section-block" *ngIf="orders.length > 0">
        <div class="section-head">
          <h2>Recent Orders</h2>
          <span class="pill">{{ orders.length }} Persisted in MySQL</span>
        </div>
        <div class="orders-list">
          <div class="order-row" *ngFor="let o of orders">
            <div>
              <strong class="order-id">{{ o.orderId }}</strong>
              <span class="order-items"> — {{ formatItems(o.items) }}</span>
            </div>
            <span class="order-total">₹{{ o.totalAmount }}</span>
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
      error: () => {},
    });
  }

  order(item: MenuItem) {
    this.submitting = true;
    this.http.post<any>('/api/orders', { items: [item] }).subscribe({
      next: (data) => {
        this.isError = false;
        this.message = `${data.message} — ${data.orderId} (${item.name}, ₹${item.price})`;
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
    if (!items || items.length === 0) return 'Custom order';
    return items.map((i) => i.name).join(', ');
  }
}

bootstrapApplication(AppComponent, { providers: [provideHttpClient()] }).catch(
  console.error
);
