type Role = 'USER' | 'ADMIN';

interface Utilisateur {
    id: number;
    username: string;
    role: Role;
}