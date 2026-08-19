import { Component, inject, OnInit } from '@angular/core';
import { HttpClient } from '@angular/common/http';

@Component({
  selector: 'app-dashboard-page',
  imports: [],
  templateUrl: './dashboard-page.component.html',
  styleUrl: './dashboard-page.component.scss'
})
export class DashboardPageComponent implements OnInit {
  private http = inject(HttpClient);

  ngOnInit() {
    this.http.get('http://localhost:8080/api/users/me').subscribe({
      next: (res) => console.log('✅ Réponse via intercepteur:', res),
      error: (err) => console.error('❌ Erreur via intercepteur:', err)
    });
  }
}