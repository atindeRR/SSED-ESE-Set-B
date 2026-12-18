import { Component, OnInit, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { FoodService } from './food.service';
import { MenuItem, Order } from './models';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './app.component.html',
  styleUrl: './app.component.css'
})
export class AppComponent implements OnInit {
  private api = inject(FoodService);

  menu: MenuItem[] = [];
  categories: string[] = [];
  selectedCategory = 'All';
  cart = new Map<number, number>();
  orders: Order[] = [];

  customerName = '';
  phone = '';
  address = '';

  loading = true;
  error = '';
  placing = false;
  lastOrder: Order | null = null;

  ngOnInit(): void {
    this.loadMenu();
    this.loadOrders();
  }

  loadMenu(): void {
    this.loading = true;
    this.error = '';
    this.api.getMenu().subscribe({
      next: items => {
        this.menu = items;
        this.categories = ['All', ...Array.from(new Set(items.map(i => i.category)))];
        this.loading = false;
      },
      error: () => {
        this.error = 'Could not load the menu. Is the backend running?';
        this.loading = false;
      }
    });
  }

  loadOrders(): void {
    this.api.getOrders().subscribe({ next: o => (this.orders = o), error: () => {} });
  }

  get visibleMenu(): MenuItem[] {
    return this.selectedCategory === 'All'
      ? this.menu
      : this.menu.filter(m => m.category === this.selectedCategory);
  }

  qty(id: number): number {
    return this.cart.get(id) ?? 0;
  }

  add(item: MenuItem): void {
    this.cart.set(item.id, this.qty(item.id) + 1);
  }

  remove(item: MenuItem): void {
    const q = this.qty(item.id) - 1;
    if (q <= 0) this.cart.delete(item.id);
    else this.cart.set(item.id, q);
  }

  get cartLines(): { item: MenuItem; qty: number }[] {
    return this.menu
      .filter(m => this.cart.has(m.id))
      .map(m => ({ item: m, qty: this.qty(m.id) }));
  }

  get cartCount(): number {
    return this.cartLines.reduce((n, l) => n + l.qty, 0);
  }

  get total(): number {
    return this.cartLines.reduce((s, l) => s + l.item.price * l.qty, 0);
  }

  get canOrder(): boolean {
    return this.cartCount > 0 && this.customerName.trim().length > 0 && !this.placing;
  }

  placeOrder(): void {
    if (!this.canOrder) return;
    this.placing = true;
    this.error = '';
    this.api
      .placeOrder({
        customerName: this.customerName.trim(),
        phone: this.phone.trim(),
        address: this.address.trim(),
        items: this.cartLines.map(l => ({ menuItemId: l.item.id, quantity: l.qty }))
      })
      .subscribe({
        next: order => {
          this.lastOrder = order;
          this.cart.clear();
          this.placing = false;
          this.loadOrders();
        },
        error: () => {
          this.error = 'Order failed. Please try again.';
          this.placing = false;
        }
      });
  }

  dismissConfirmation(): void {
    this.lastOrder = null;
  }
}
