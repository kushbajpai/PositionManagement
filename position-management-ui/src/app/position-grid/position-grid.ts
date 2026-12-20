import { Component, Input } from '@angular/core';
import { DecimalPipe } from '@angular/common';
import { MatCardModule } from '@angular/material/card';
import { MatTableModule } from '@angular/material/table';
import { Position } from '../position-api';

@Component({
  selector: 'app-position-grid',
  standalone: true,
  imports: [DecimalPipe, MatCardModule, MatTableModule],
  template: `
    <mat-card>
      <mat-card-header><mat-card-title>Net positions</mat-card-title></mat-card-header>
      <mat-card-content>
        <table mat-table [dataSource]="positions">
          <ng-container matColumnDef="securityCode">
            <th mat-header-cell *matHeaderCellDef>Security</th>
            <td mat-cell *matCellDef="let row">{{ row.securityCode }}</td>
          </ng-container>
          <ng-container matColumnDef="quantity">
            <th mat-header-cell *matHeaderCellDef class="num">Quantity</th>
            <td mat-cell *matCellDef="let row" class="num" [class.short]="row.quantity < 0">{{ row.quantity | number }}</td>
          </ng-container>
          <tr mat-header-row *matHeaderRowDef="columns"></tr>
          <tr mat-row *matRowDef="let row; columns: columns"></tr>
        </table>
      </mat-card-content>
    </mat-card>
  `,
  styles: [`.num { text-align: right; } .short { color: #b00020; }`],
})
export class PositionGridComponent {
  @Input() positions: Position[] = [];
  readonly columns = ['securityCode', 'quantity'];
}
