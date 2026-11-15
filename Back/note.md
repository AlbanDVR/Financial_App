### Interface accès BDD

Convention de nommage des méthodes Spring Data JPA :

```
<verbe><Sujet optionnel>By<Champ1><Opérateur><Champ2>And/Or...
```

| Verbe                                           | Retourne                          | Exemple                     |
|--------------------------------------------------|-----------------------------------|------------------------------|
| `findBy` / `getBy` / `readBy` / `queryBy` (synonymes) | l'entité, `Optional`, `List`, `Page`... | `findByNom(String nom)`      |
| `existsBy`                                       | `boolean`                         | `existsByNom(String nom)`    |
| `countBy`                                        | `long`                            | `countByBanque(String banque)` |
| `deleteBy` / `removeBy`                          | `void` ou nb/liste supprimée      | `deleteByNom(String nom)`    |

#### Autres mots-clés utiles (à insérer entre deux champs)

| Mot-clé                          | Usage                                         |
|-----------------------------------|------------------------------------------------|
| `Between`, `LessThan`, `GreaterThan` | comparaisons numériques/dates                |
| `Like`, `Containing`, `StartingWith` | recherche texte                              |
| `IsNull`, `IsNotNull`             | tests de nullité                               |
| `OrderBy...Asc`/`Desc`            | tri (ex : `findByCompteIdOrderByDateDesc`)     |
| `IgnoreCase`                      | insensible à la casse                          |