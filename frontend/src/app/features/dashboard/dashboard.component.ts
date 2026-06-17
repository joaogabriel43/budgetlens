import { Component, OnInit } from '@angular/core';
import { CommonModule, CurrencyPipe } from '@angular/common';
import { ActivatedRoute, Router, RouterModule } from '@angular/router';
import { MatCardModule } from '@angular/material/card';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { MatSnackBar, MatSnackBarModule } from '@angular/material/snack-bar';
import { MatSelectModule } from '@angular/material/select';
import { MatFormFieldModule } from '@angular/material/form-field';
import { forkJoin } from 'rxjs';
import { StatementService } from '../../core/services/statement.service';
import { CategoryService } from '../../core/services/category.service';
import { StatementSummaryResponse } from '../../core/models/statement.model';
import { CategoryResponse } from '../../core/models/category.model';
import { CurrencyBrPipe } from '../../shared/pipes/currency-br.pipe';
import { TransactionListComponent } from './transaction-list/transaction-list.component';
import { Chart, registerables } from 'chart.js';

Chart.register(...registerables);

@Component({
  selector: 'app-dashboard',
  standalone: true,
  imports: [
    CommonModule,
    RouterModule,
    MatCardModule,
    MatButtonModule,
    MatIconModule,
    MatProgressSpinnerModule,
    MatSnackBarModule,
    MatSelectModule,
    MatFormFieldModule,
    CurrencyBrPipe,
    TransactionListComponent
  ],
  templateUrl: './dashboard.component.html',
  styleUrl: './dashboard.component.scss'
})
export class DashboardComponent implements OnInit {
  statementId = '';
  summary: StatementSummaryResponse | null = null;
  categories: CategoryResponse[] = [];
  selectedCategoryId: string | null = null;
  loading = true;
  errorMessage = '';
  private chart: Chart | null = null;

  constructor(
    private route: ActivatedRoute,
    private router: Router,
    private statementService: StatementService,
    private categoryService: CategoryService,
    private snackBar: MatSnackBar
  ) {}

  ngOnInit(): void {
    this.statementId = this.route.snapshot.paramMap.get('statementId') ?? '';

    forkJoin({
      summary: this.statementService.getSummary(this.statementId),
      categories: this.categoryService.getCategories()
    }).subscribe({
      next: ({ summary, categories }) => {
        this.summary = summary;
        this.categories = categories;
        this.loading = false;
        setTimeout(() => this.renderChart(), 100);
      },
      error: () => {
        this.loading = false;
        this.errorMessage = 'Erro ao carregar dados do dashboard.';
      }
    });
  }

  private renderChart(): void {
    const canvas = document.getElementById('categoryChart') as HTMLCanvasElement;
    if (!canvas || !this.summary?.categoryBreakdown?.length) return;

    if (this.chart) {
      this.chart.destroy();
    }

    const breakdown = this.summary.categoryBreakdown;

    this.chart = new Chart(canvas, {
      type: 'doughnut',
      data: {
        labels: breakdown.map(b => b.categoryName),
        datasets: [{
          data: breakdown.map(b => Math.abs(b.total)),
          backgroundColor: breakdown.map(b => b.categoryColor || this.generateColor(b.categoryName)),
          borderWidth: 2,
          borderColor: '#fff'
        }]
      },
      options: {
        responsive: true,
        maintainAspectRatio: false,
        plugins: {
          legend: {
            position: 'right',
            labels: { font: { size: 13 }, padding: 16 }
          },
          tooltip: {
            callbacks: {
              label: (ctx) => {
                const value = ctx.parsed;
                return ` R$ ${value.toLocaleString('pt-BR', { minimumFractionDigits: 2 })} (${breakdown[ctx.dataIndex].percentage.toFixed(1)}%)`;
              }
            }
          }
        }
      }
    });
  }

  private generateColor(name: string): string {
    const colors = ['#3f51b5','#e91e63','#ff9800','#4caf50','#9c27b0','#00bcd4','#f44336','#607d8b'];
    let hash = 0;
    for (let i = 0; i < name.length; i++) hash = name.charCodeAt(i) + ((hash << 5) - hash);
    return colors[Math.abs(hash) % colors.length];
  }

  onCategoryFilter(categoryId: string | null): void {
    this.selectedCategoryId = categoryId;
  }

  onCategoryCorrected(): void {
    this.snackBar.open('Categoria atualizada! O sistema aprendeu com sua correção.', 'Fechar', {
      duration: 4000,
      panelClass: ['success-snackbar']
    });
  }

  navigateToInsights(): void {
    this.router.navigate(['/insights', this.statementId]);
  }

  get balanceClass(): string {
    if (!this.summary) return '';
    return this.summary.balance >= 0 ? 'positive' : 'negative';
  }
}
