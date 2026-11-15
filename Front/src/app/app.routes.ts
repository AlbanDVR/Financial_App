import { Routes } from '@angular/router';
import { ComptePages } from './pages/compte/compte.pages';
import { TransactionsPages } from './pages/transactions/transactions.pages';
import { CategoriesPages } from './pages/categorie/categorie.pages';
import { DashboardPages } from './pages/dashboard/dashboard.pages';
import { CategorieDetailPages } from './pages/categorieDetail/categorieDetail.pages';
import { RangementPages } from './pages/rangement/rangement.pages';
import { LoginPages } from './pages/login/login.pages';
import { AdminPages } from './pages/admin/admin.pages';
import { ProfilPages } from './pages/profil/profil.pages';
import { BilansPages } from './pages/bilans/bilans.pages';
import { ShellComponent } from './layout/shell/shell.component';
import { adminGuard, anonymeGuard, authGuard } from './guards/auth.guard';

export const routes: Routes = [
    { path: 'login', component: LoginPages, canActivate: [anonymeGuard] },
    {
        path: '',
        component: ShellComponent,
        canActivate: [authGuard],
        children: [
            { path: '', redirectTo: 'dashboard', pathMatch: 'full' },
            { path: 'dashboard', component: DashboardPages },
            { path: 'comptes', component: ComptePages },
            { path: 'transactions', component: TransactionsPages },
            { path: 'categories', component: CategoriesPages },
            { path: 'categories/:id', component: CategorieDetailPages },
            { path: 'rangement', component: RangementPages },
            { path: 'bilans', component: BilansPages },
            { path: 'profil', component: ProfilPages },
            { path: 'admin', component: AdminPages, canActivate: [adminGuard] },
        ],
    },
    { path: '**', redirectTo: ''},
];