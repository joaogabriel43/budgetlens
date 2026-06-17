import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ActivatedRoute, Router, RouterModule } from '@angular/router';
import { MatCardModule } from '@angular/material/card';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { MatChipsModule } from '@angular/material/chips';
import { StatementService } from '../../core/services/statement.service';
import { InsightResponse } from '../../core/models/insight.model';

@Component({
  selector: 'app-insights',
  standalone: true,
  imports: [
    CommonModule,
    RouterModule,
    MatCardModule,
    MatButtonModule,
    MatIconModule,
    MatProgressSpinnerModule,
    MatChipsModule
  ],
  templateUrl: './insights.component.html',
  styleUrl: './insights.component.scss'
})
export class InsightsComponent implements OnInit {
  statementId = '';
  insights: InsightResponse[] = [];
  loading = true;
  errorMessage = '';

  constructor(
    private route: ActivatedRoute,
    private router: Router,
    private statementService: StatementService
  ) {}

  ngOnInit(): void {
    this.statementId = this.route.snapshot.paramMap.get('statementId') ?? '';
    this.statementService.getInsights(this.statementId).subscribe({
      next: (data) => {
        this.insights = data;
        this.loading = false;
      },
      error: () => {
        this.loading = false;
        this.errorMessage = 'Não foi possível carregar os insights. Tente novamente mais tarde.';
      }
    });
  }

  getInsightIcon(type: string): string {
    const icons: Record<string, string> = {
      TREND: 'trending_up',
      ALERT: 'warning_amber',
      POSITIVE: 'emoji_events',
      INFO: 'info_outline'
    };
    return icons[type.toUpperCase()] ?? 'lightbulb';
  }

  getInsightColor(type: string): string {
    const colors: Record<string, string> = {
      TREND: '#3f51b5',
      ALERT: '#ff9800',
      POSITIVE: '#4caf50',
      INFO: '#00bcd4'
    };
    return colors[type.toUpperCase()] ?? '#9e9e9e';
  }

  getTypeLabel(type: string): string {
    const labels: Record<string, string> = {
      TREND: 'Tendência',
      ALERT: 'Atenção',
      POSITIVE: 'Conquista',
      INFO: 'Informação'
    };
    return labels[type.toUpperCase()] ?? type;
  }

  goToDashboard(): void {
    this.router.navigate(['/dashboard', this.statementId]);
  }
}
