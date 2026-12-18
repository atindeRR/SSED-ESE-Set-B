import { Component } from '@angular/core';
import { bootstrapApplication } from '@angular/platform-browser';
import { HttpClient, provideHttpClient } from '@angular/common/http';
import { CommonModule } from '@angular/common';

interface Item { id: number; name: string; price: number; }
interface Receipt { orderId: string; message: string; }

@Component({
  selector: 'app-root', standalone: true, imports: [CommonModule],
  template: `<main>
    <header><strong>Campus Eats</strong><span>Demo ordering</span></header>
    <h1>Today's menu</h1>
    <p>Choose a dish to place a test order. No payment is required.</p>
    <section>
      <article *ngFor="let item of menu">
        <div aria-hidden="true">{{ icons[item.id] }}</div>
        <h2>{{item.name}}</h2>
        <strong>₹{{item.price}}</strong>
        <button (click)="order(item)" [disabled]="busy">Place demo order</button>
      </article>
    </section>
    <p role="status" *ngIf="message">{{message}}</p>
  </main>`
})
class AppComponent {
  menu: Item[] = [];
  message = 'Loading menu…';
  busy = false;
  icons: Record<number, string> = {1:'🍕', 2:'🍔', 3:'🍝'};

  constructor(private http: HttpClient) {
    this.http.get<Item[]>('/api/menu').subscribe({
      next: data => { this.menu = data; this.message = ''; },
      error: () => this.message = 'Menu unavailable. Refresh to try again.'
    });
  }

  order(item: Item) {
    this.busy = true;
    this.message = 'Sending order…';
    this.http.post<Receipt>('/api/orders', {items:[item]}).subscribe({
      next: data => {
        this.busy = false;
        this.message = data.message + ' for ' + item.name + ' · ' + data.orderId;
      },
      error: () => { this.busy = false; this.message = 'Could not place order. Please try again.'; }
    });
  }
}
bootstrapApplication(AppComponent, {providers:[provideHttpClient()]}).catch(console.error);
