import { CommonModule } from '@angular/common';
import { HttpClient, provideHttpClient } from '@angular/common/http';
import { Component, OnInit } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { bootstrapApplication } from '@angular/platform-browser';

interface MenuItem {
  id: number;
  name: string;
  price: number;
  category?: string;
}

interface OrderRecord {
  orderId: string;
  customerName: string;
  totalAmount: number;
  status: string;
  createdAt: string;
  items: Array<{ id: number; name: string; price: number; quantity?: number }>;
}

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <main>
      <header>
        <div class="header-top">
          <div>
            <h1>Campus Eats</h1>
            <p>Online Food Ordering System — Kubernetes &amp; Observability Demo</p>
          </div>
          <span class="badge" [class.badge-ok]="healthStatus === 'ok'">
            API: {{ healthStatus === 'ok' ? 'Healthy' : 'Checking...' }}
          </span>
        </div>
      </header>

      <div class="notice" *ngIf="message" [class.notice-err]="isError">
        {{ message }}
      </div>

      <div class="toolbar">
        <label>
          Customer Name:
          <input type="text" [(ngModel)]="customerName" placeholder="Campus Customer" />
        </label>
        <button class="secondary" (click)="refreshAll()">Refresh Menu &amp; Orders</button>
      </div>

      <section class="menu-grid">
        <article *ngFor="let item of menu">
          <span class="tag">{{ item.category || 'Special' }}</span>
          <h2>{{ item.name }}</h2>
          <strong>&#8377;{{ item.price }}</strong>
          <div class="actions">
            <button (click)="order(item)" [disabled]="submitting">
              Place Demo Order
            </button>
          </div>
        </article>
      </section>

      <section class="orders-panel">
        <h2>Recent Persisted Orders ({{ orders.length }})</h2>
        <p class="muted" *ngIf="orders.length === 0">No demo orders placed yet. Click "Place Demo Order" above.</p>
        <div class="order-list" *ngIf="orders.length > 0">
          <div class="order-row" *ngFor="let ord of orders">
            <div>
              <strong>{{ ord.orderId }}</strong> &mdash; {{ ord.customerName }}
              <div class="muted">
                <span *ngFor="let it of ord.items; let last = last">
                  {{ it.name }} (&#8377;{{ it.price }})<span *ngIf="!last">, </span>
                </span>
              </div>
            </div>
            <div class="order-meta">
              <span class="price-pill">&#8377;{{ ord.totalAmount }}</span>
              <span class="status-pill">{{ ord.status }}</span>
            </div>
          </div>
        </div>
      </section>
    </main>
  `,
})
class AppComponent implements OnInit {
  menu: MenuItem[] = [];
  orders: OrderRecord[] = [];
  customerName = 'Campus Customer';
  message = '';
  isError = false;
  healthStatus = 'checking';
  submitting = false;

  constructor(private http: HttpClient) {}

  ngOnInit(): void {
    this.refreshAll();
  }

  refreshAll(): void {
    this.http.get<{ status: string }>('/health').subscribe({
      next: (res) => {
        this.healthStatus = res.status || 'ok';
      },
      error: () => {
        this.healthStatus = 'unavailable';
      },
    });

    this.http.get<MenuItem[]>('/api/menu').subscribe({
      next: (data) => {
        this.menu = data;
      },
      error: () => {
        this.isError = true;
        this.message = 'Backend unavailable — could not load menu';
      },
    });

    this.loadOrders();
  }

  loadOrders(): void {
    this.http.get<OrderRecord[]>('/api/orders').subscribe({
      next: (data) => {
        this.orders = data;
      },
      error: () => {
        // Keep existing list on transient errors
      },
    });
  }

  order(item: MenuItem): void {
    this.submitting = true;
    this.isError = false;
    this.http
      .post<{ message: string; orderId: string; totalAmount: number; storage?: string }>(
        '/api/orders',
        {
          customerName: this.customerName.trim() || 'Campus Customer',
          items: [{ id: item.id, name: item.name, price: item.price, quantity: 1 }],
        }
      )
      .subscribe({
        next: (data) => {
          this.submitting = false;
          this.isError = false;
          this.message = `${data.message} — ${data.orderId} (₹${data.totalAmount}, storage: ${data.storage || 'mysql'})`;
          this.loadOrders();
        },
        error: () => {
          this.submitting = false;
          this.isError = true;
          this.message = 'Could not place order';
        },
      });
  }
}

bootstrapApplication(AppComponent, { providers: [provideHttpClient()] }).catch(console.error);
