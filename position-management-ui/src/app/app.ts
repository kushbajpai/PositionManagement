import { Component, OnInit, inject } from '@angular/core';
import { forkJoin } from 'rxjs';
import { MatToolbarModule } from '@angular/material/toolbar';
import { TransactionFormComponent } from './transaction-form/transaction-form';
import { PositionGridComponent } from './position-grid/position-grid';
import { TransactionLogComponent } from './transaction-log';
import { Position, PositionApi, TransactionRecord } from './position-api';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [MatToolbarModule, TransactionFormComponent, PositionGridComponent, TransactionLogComponent],
  template: `
    <mat-toolbar>Trade Position Service</mat-toolbar>
    <main>
      <section class="left">
        <app-transaction-form (submitted)="refresh()" />
        <app-position-grid [positions]="positions" />
      </section>
      <section class="right">
        <app-transaction-log [transactions]="transactions" />
      </section>
    </main>
  `,
  styles: [`
    main { display: grid; grid-template-columns: minmax(360px, 1fr) 2fr; gap: 24px; padding: 24px; align-items: start; }
    .left { display: flex; flex-direction: column; gap: 24px; }
  `],
})
export class AppComponent implements OnInit {
  private readonly api = inject(PositionApi);
  positions: Position[] = [];
  transactions: TransactionRecord[] = [];

  ngOnInit(): void {
    this.refresh();
  }

  refresh(): void {
    forkJoin({ positions: this.api.positions(), transactions: this.api.transactions() }).subscribe(data => {
      this.positions = data.positions;
      this.transactions = [...data.transactions].reverse();
    });
  }
}
