import { Component } from '@angular/core';
import { bootstrapApplication } from '@angular/platform-browser';
import { HttpClient, provideHttpClient } from '@angular/common/http';
import { CommonModule } from '@angular/common';

@Component({
 selector: 'app-root', standalone: true, imports: [CommonModule],
 template: `<main><header><h1>Campus Eats</h1><p>Order from the demo menu</p></header>
 <p role="status" *ngIf="message">{{message}}</p><section><article *ngFor="let item of menu">
 <h2>{{item.name}}</h2><strong>₹{{item.price}}</strong>
 <button (click)="select(item)">{{selected.includes(item) ? 'Remove item' : 'Select item'}}</button></article></section>
 <p>{{selected.length}} item(s) selected</p>
 <button [disabled]="!selected.length || submitting" (click)="order()">{{submitting ? 'Submitting...' : 'Place demo order'}}</button></main>`,
})
class AppComponent {
 menu: any[] = []; selected: any[] = []; message = ''; submitting = false;
 constructor(private http: HttpClient) {
   this.http.get<any[]>('/api/menu').subscribe({next: data => this.menu=data, error: () => this.message='Backend unavailable'});
 }
 select(item: any) {
   this.selected = this.selected.includes(item) ? this.selected.filter(value => value !== item) : [...this.selected, item];
 }
 order() {
   this.submitting = true;
   this.http.post<any>('/api/orders', {items:this.selected}).subscribe({
     next: data => { this.message=data.message+' — '+data.orderId; this.selected=[]; this.submitting=false; },
     error: () => { this.message='Could not place order'; this.submitting=false; }
   });
 }
}
bootstrapApplication(AppComponent, {providers:[provideHttpClient()]}).catch(console.error);
