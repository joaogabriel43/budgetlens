export type TransactionType = 'CREDIT' | 'DEBIT';
export type CategorySource = 'USER_CORRECTION' | 'LEARNED' | 'AI_CACHED' | 'AI' | 'FALLBACK';

export interface TransactionResponse {
  id: string;
  date: string;
  description: string;
  amount: number;
  transactionType: TransactionType;
  categoryId: string;
  categoryName: string;
  categoryColor: string;
  categorySource: CategorySource;
}

export interface PageResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  last: boolean;
}

export interface UpdateCategoryRequest {
  categoryId: string;
}
