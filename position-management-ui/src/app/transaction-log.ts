import { Component, Input } from '@angular/core';
import { MatCardModule } from '@angular/material/card';
import { MatTableModule } from '@angular/material/table';
import { TransactionRecord } from './position-api';

@Component({
  selector: 'app-transaction-log',
  standalone: true,
  imports: [MatCardModule, MatTableModule],
  template: `
    <mat-card>
      <mat-card-header><mat-card-title>Transaction log</mat-card-title></mat-card-header>
      <mat-card-content>
        <table mat-table [dataSource]="transactions">
          @for (col of columns; track col) {
            <ng-container [matColumnDef]="col">
              <th mat-header-cell *matHeaderCellDef>{{ headers[col] }}</th>
              <td mat-cell *matCellDef="let row" [class]="col === 'outcome' ? row.outcome.toLowerCase() : ''">{{ row[col] }}</td>
            </ng-container>
          }
          <tr mat-header-row *matHeaderRowDef="columns"></tr>
          <tr mat-row *matRowDef="let row; columns: columns"></tr>
        </table>
      </mat-card-content>
    </mat-card>
  `,
  styles: [`.applied { color: #1b5e20; } .stale { color: #8d6e00; } .duplicate { color: #616161; }`],
})
export class TransactionLogComponent {
  @Input() transactions: TransactionRecord[] = [];
  readonly columns = ['tradeId', 'version', 'securityCode', 'quantity', 'action', 'side', 'outcome'];
  readonly headers: Record<string, string> = {
    tradeId: 'Trade', version: 'Ver', securityCode: 'Security', quantity: 'Qty',
    action: 'Action', side: 'Side', outcome: 'Outcome',
  };
}
