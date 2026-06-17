import { Component, OnDestroy } from '@angular/core';
import { CommonModule } from '@angular/common';
import { Router } from '@angular/router';
import { MatCardModule } from '@angular/material/card';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { MatChipsModule } from '@angular/material/chips';
import { Subscription, interval, switchMap, takeWhile } from 'rxjs';
import { StatementService } from '../../core/services/statement.service';
import { StatementStatus, StatementStatusResponse } from '../../core/models/statement.model';

type UploadStep = 'idle' | 'uploading' | 'processing' | 'done' | 'error';

@Component({
  selector: 'app-upload',
  standalone: true,
  imports: [
    CommonModule,
    MatCardModule,
    MatButtonModule,
    MatIconModule,
    MatProgressBarModule,
    MatProgressSpinnerModule,
    MatChipsModule
  ],
  templateUrl: './upload.component.html',
  styleUrl: './upload.component.scss'
})
export class UploadComponent implements OnDestroy {
  step: UploadStep = 'idle';
  isDragOver = false;
  selectedFile: File | null = null;
  statementId = '';
  statusResponse: StatementStatusResponse | null = null;
  errorMessage = '';

  private pollSub: Subscription | null = null;

  constructor(private statementService: StatementService, private router: Router) {}

  ngOnDestroy(): void {
    this.pollSub?.unsubscribe();
  }

  onDragOver(event: DragEvent): void {
    event.preventDefault();
    this.isDragOver = true;
  }

  onDragLeave(): void {
    this.isDragOver = false;
  }

  onDrop(event: DragEvent): void {
    event.preventDefault();
    this.isDragOver = false;
    const file = event.dataTransfer?.files[0];
    if (file) this.selectFile(file);
  }

  onFileSelected(event: Event): void {
    const input = event.target as HTMLInputElement;
    if (input.files?.[0]) this.selectFile(input.files[0]);
  }

  selectFile(file: File): void {
    if (!file.name.endsWith('.csv')) {
      this.errorMessage = 'Apenas arquivos .csv são aceitos.';
      return;
    }
    this.errorMessage = '';
    this.selectedFile = file;
  }

  upload(): void {
    if (!this.selectedFile) return;

    this.step = 'uploading';
    this.errorMessage = '';

    this.statementService.upload(this.selectedFile).subscribe({
      next: (res) => {
        this.statementId = res.statementId;
        this.triggerProcessing();
      },
      error: (err) => {
        this.step = 'error';
        this.errorMessage = err.error?.message || 'Erro ao fazer upload do arquivo.';
      }
    });
  }

  private triggerProcessing(): void {
    this.step = 'processing';

    this.statementService.process(this.statementId).subscribe({
      next: () => this.startPolling(),
      error: () => this.startPolling()
    });
  }

  private startPolling(): void {
    this.pollSub = interval(3000).pipe(
      switchMap(() => this.statementService.getStatus(this.statementId)),
      takeWhile((res) => !this.isFinalStatus(res.statementStatus), true)
    ).subscribe({
      next: (res) => {
        this.statusResponse = res;
        if (this.isFinalStatus(res.statementStatus)) {
          this.step = 'done';
        }
      },
      error: () => {
        this.step = 'error';
        this.errorMessage = 'Erro ao verificar status do processamento.';
      }
    });
  }

  private isFinalStatus(status: StatementStatus): boolean {
    return status === 'INSIGHTS_READY' || status === 'CATEGORIZED';
  }

  get progressValue(): number {
    if (!this.statusResponse) return 0;
    const { totalTransactions, categorizedTransactions } = this.statusResponse;
    if (totalTransactions === 0) return 0;
    return Math.round((categorizedTransactions / totalTransactions) * 100);
  }

  get statusLabel(): string {
    if (!this.statusResponse) return 'Iniciando...';
    const labels: Record<StatementStatus, string> = {
      PENDING: 'Aguardando processamento...',
      PROCESSING: `Categorizando transações... ${this.progressValue}%`,
      CATEGORIZED: 'Categorização concluída! Gerando insights...',
      INSIGHTS_READY: 'Processamento completo!'
    };
    return labels[this.statusResponse.statementStatus] || 'Processando...';
  }

  getChipClass(status: StatementStatus): string {
    const current = this.statusResponse?.statementStatus;
    if (!current) return 'chip-pending';
    const order: StatementStatus[] = ['PENDING', 'PROCESSING', 'CATEGORIZED', 'INSIGHTS_READY'];
    const currentIdx = order.indexOf(current);
    const statusIdx = order.indexOf(status);
    if (currentIdx > statusIdx) return 'chip-done';
    if (currentIdx === statusIdx) return 'chip-active';
    return 'chip-pending';
  }

  navigateToDashboard(): void {
    this.router.navigate(['/dashboard', this.statementId]);
  }

  reset(): void {
    this.step = 'idle';
    this.selectedFile = null;
    this.statementId = '';
    this.statusResponse = null;
    this.errorMessage = '';
    this.pollSub?.unsubscribe();
  }
}
