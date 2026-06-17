export type StatementStatus = 'PENDING' | 'PROCESSING' | 'CATEGORIZED' | 'INSIGHTS_READY';

export interface StatementUploadResponse {
  statementId: string;
  bankName: string;
  status: StatementStatus;
  transactionCount: number;
  message: string;
}

export interface StatementStatusResponse {
  statementId: string;
  statementStatus: StatementStatus;
  batchStatus: string | null;
  jobExecutionId: number | null;
  totalTransactions: number;
  categorizedTransactions: number;
}

export interface StatementListResponse {
  id: string;
  bankName: string;
  periodStart: string;
  periodEnd: string;
  status: StatementStatus;
  transactionCount: number;
  createdAt: string;
}

export interface CategoryBreakdown {
  categoryId: string;
  categoryName: string;
  categoryColor: string;
  total: number;
  percentage: number;
  transactionCount: number;
}

export interface TopTransaction {
  description: string;
  amount: number;
  categoryName: string;
  date: string;
}

export interface StatementSummaryResponse {
  totalIncome: number;
  totalExpenses: number;
  balance: number;
  categoryBreakdown: CategoryBreakdown[];
  topTransactions: TopTransaction[];
}

export interface ProcessJobResponse {
  jobExecutionId: number;
  statementId: string;
  status: string;
}
