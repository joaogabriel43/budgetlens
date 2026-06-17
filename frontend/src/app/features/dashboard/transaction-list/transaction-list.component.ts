import { Component, Input, OnChanges, Output, EventEmitter, SimpleChanges } from '@angular/core';
import { CommonModule } from '@angular/common';
import { MatTableModule } from '@angular/material/table';
import { MatPaginatorModule, PageEvent } from '@angular/material/paginator';
import { MatSelectModule } from '@angular/material/select';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { MatIconModule } from '@angular/material/icon';
import { MatChipsModule } from '@angular/material/chips';
import { StatementService } from '../../../core/services/statement.service';
import { TransactionService } from '../../../core/services/transaction.service';
import { TransactionResponse } from '../../../core/models/transaction.model';
import { CategoryResponse } from '../../../core/models/category.model';
import { CurrencyBrPipe } from '../../../shared/pipes/currency-br.pipe';

@Component({
  selector: 'app-transaction-list',
  standalone: true,
  imports: [
    CommonModule,
    MatTableModule,
    MatPaginatorModule,
    MatSelectModule,
    MatFormFieldModule,
    MatProgressSpinnerModule,
    MatIconModule,
    MatChipsModule,
    CurrencyBrPipe
  ],
  templateUrl: './transaction-list.component.html',
  styleUrl: './transaction-list.component.scss'
})
export class TransactionListComponent implements OnChanges {
  @Input() statementId = '';
  @Input() categories: CategoryResponse[] = [];
  @Input() selectedCategoryId: string | null = null;
  @Output() categoryCorrected = new EventEmitter<void>();

  displayedColumns = ['date', 'description', 'amount', 'category'];
  transactions: TransactionResponse[] = [];
  totalElements = 0;
  page = 0;
  pageSize = 20;
  loading = true;
  updatingId: string | null = null;

  constructor(
    private statementService: StatementService,
    private transactionService: TransactionService
  ) {}

  ngOnChanges(changes: SimpleChanges): void {
    if (changes['statementId'] && this.statementId) {
      this.loadTransactions();
    }
    if (changes['selectedCategoryId'] && !changes['statementId']) {
      this.page = 0;
      this.loadTransactions();
    }
  }

  loadTransactions(): void {
    this.loading = true;
    this.statementService.getTransactions(
      this.statementId,
      this.page,
      this.pageSize,
      this.selectedCategoryId ?? undefined
    ).subscribe({
      next: (res) => {
        this.transactions = res.content;
        this.totalElements = res.totalElements;
        this.loading = false;
      },
      error: () => {
        this.loading = false;
      }
    });
  }

  onPageChange(event: PageEvent): void {
    this.page = event.pageIndex;
    this.pageSize = event.pageSize;
    this.loadTransactions();
  }

  onCategoryChange(transaction: TransactionResponse, newCategoryId: string): void {
    if (newCategoryId === transaction.categoryId) return;

    this.updatingId = transaction.id;

    this.transactionService.updateCategory(transaction.id, newCategoryId).subscribe({
      next: (updated) => {
        const idx = this.transactions.findIndex(t => t.id === transaction.id);
        if (idx !== -1) this.transactions[idx] = updated;
        this.updatingId = null;
        this.categoryCorrected.emit();
      },
      error: () => {
        this.updatingId = null;
      }
    });
  }

  getSourceIcon(source: string): string {
    const icons: Record<string, string> = {
      USER_CORRECTION: 'person',
      LEARNED: 'school',
      AI_CACHED: 'memory',
      AI: 'smart_toy',
      FALLBACK: 'help_outline'
    };
    return icons[source] ?? 'label';
  }

  getSourceTooltip(source: string): string {
    const labels: Record<string, string> = {
      USER_CORRECTION: 'Corrigido por você',
      LEARNED: 'Aprendido de correções anteriores',
      AI_CACHED: 'IA (em cache)',
      AI: 'Categorizado pela IA',
      FALLBACK: 'Categoria padrão'
    };
    return labels[source] ?? source;
  }

  isDebit(tx: TransactionResponse): boolean {
    return tx.transactionType === 'DEBIT' || tx.amount < 0;
  }
}
