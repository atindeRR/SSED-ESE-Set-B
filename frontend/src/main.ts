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
  totalAmount: number;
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
        <div class="header-row">
          <div>
            <h1>Campus Eats</h1>
            <p>Online Food Ordering System &mdash; Kubernetes &amp; Prometheus Lab</p>
          </div>
          <span class="badge">Live Menu &amp; MySQL Orders</span>
        </div>
      </header>

      <div class="banner success" *ngIf="message">{{ message }}</div>
      <div class="banner error" *ngIf="errorMessage">{{ errorMessage }}</div>

      <section class="menu-grid">
        <article *ngFor="let item of menu">
          <div class="card-top">
            <h2>{{ item.name }}</h2>
            <span class="price">&#8377;{{ item.price }}</span>
          </div>
          <p class="desc">{{ item.description || 'Freshly prepared campus favorite' }}</p>
          <div class="actions">
            <button class="secondary" (click)="addToCart(item)">Add to Cart</button>
            <button class="primary" (click)="quickOrder(item)">Place Demo Order</button>
          </div>
        </article>
      </section>

      <section class="panel" *ngIf="cart.length > 0">
        <div class="panel-header">
          <h2>Current Cart ({{ cart.length }} item{{ cart.length > 1 ? 's' : '' }})</h2>
          <strong>Total: &#8377;{{ cartTotal() }}</strong>
        </div>
        <ul class="cart-list">
          <li *ngFor="let c of cart; let i = index">
            <span>{{ c.name }} &mdash; &#8377;{{ c.price }}</span>
            <button class="link-btn" (click)="removeFromCart(i)">Remove</button>
          </li>
        </ul>
        <button class="primary" (click)="submitCartOrder()">Confirm Cart Order</button>
      </section>

      <section class="panel" *ngIf="orders.length > 0">
        <div class="panel-header">
          <h2>Recent Orders (Persisted in MySQL)</h2>
          <button class="secondary" (click)="loadOrders()">Refresh</button>
        </div>
        <div class="orders-list">
          <div class="order-row" *ngFor="let o of orders">
            <div>
              <strong>{{ o.orderId }}</strong>
              <span class="status-pill">{{ o.status }}</span>
            </div>
            <div>
              <span>{{ summarizeItems(o.items) }}</span>
              <strong> &#8226; &#8377;{{ o.totalAmount }}</strong>
            </div>
          </div>
        </div>
      </section>
    </main>
  `,
})
class AppComponent {
  menu: MenuItem[] = [];
  cart: MenuItem[] = [];
  orders: OrderRecord[] = [];
  message = '';
  errorMessage = '';

  constructor(private http: HttpClient) {
    this.loadMenu();
    this.loadOrders();
  }

  loadMenu() {
    this.http.get<MenuItem[]>('/api/menu').subscribe({
      next: (data) => {
        this.menu = data;
        this.errorMessage = '';
      },
      error: () => {
        this.errorMessage = 'Backend unavailable — unable to load menu.';
      },
    });
  }

  loadOrders() {
    this.http.get<OrderRecord[]>('/api/orders').subscribe({
      next: (data) => {
        this.orders = data;
      },
      error: () => {
        // Ignore silent refresh error on startup
      },
    });
  }

  addToCart(item: MenuItem) {
    this.cart.push(item);
    this.message = `Added "${item.name}" to cart.`;
    this.errorMessage = '';
  }

  removeFromCart(index: number) {
    this.cart.splice(index, 1);
  }

  cartTotal(): number {
    return this.cart.reduce((sum, item) => sum + (item.price || 0), 0);
  }

  quickOrder(item: MenuItem) {
    this.submitOrder([item]);
  }

  submitCartOrder() {
    if (this.cart.length === 0) return;
    const items = [...this.cart];
    this.submitOrder(items, () => {
      this.cart = [];
    });
  }

  private submitOrder(items: MenuItem[], onSuccess?: () => void) {
    this.http.post<any>('/api/orders', { items }).subscribe({
      next: (data) => {
        this.errorMessage = '';
        this.message = `${data.message} — ${data.orderId} (Total: ₹${data.totalAmount})`;
        if (onSuccess) onSuccess();
        this.loadOrders();
      },
      error: () => {
        this.errorMessage = 'Could not place order. Please try again.';
      },
    });
  }

  summarizeItems(items: MenuItem[]): string {
    if (!items || items.length === 0) return 'Order items';
    return items.map((i) => i.name).join(', ');
  }
}

bootstrapApplication(AppComponent, { providers: [provideHttpClient()] }).catch(console.error);
