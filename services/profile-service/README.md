# Profile Service – Amina

Microservice REST chargé de gérer les profils des utilisatrices et leurs préférences (style, couleurs préférées et budget).

- Responsable : Amina
- Port : `8081`
- Java : 17
- Spring Boot : 3.3.5
- Persistance : Spring Data JPA + PostgreSQL (base dédiée `profile_db`)
- Documentation : Springdoc OpenAPI / Swagger UI

## Lancement avec Docker Compose (Microservice + PostgreSQL)

Pour démarrer votre microservice avec sa base PostgreSQL dédiée en mode monoservice :

```bash
docker compose up -d --build
```

Pour arrêter les conteneurs :

```bash
docker compose down
```

## Lancement Docker unitaire

```bash
docker build -t glow-profile-service .
```

## Swagger

- Swagger UI : http://localhost:8081/swagger-ui.html
- OpenAPI JSON : http://localhost:8081/v3/api-docs
- Console H2 : http://localhost:8081/h2-console

## Endpoints REST

| Méthode | Endpoint | Description |
|---|---|---|
| GET | `/api/profiles` | Liste tous les profils |
| GET | `/api/profiles/{id}` | Consulte un profil |
| POST | `/api/profiles` | Crée un profil |
| PUT | `/api/profiles/{id}` | Modifie le profil et ses préférences |
| DELETE | `/api/profiles/{id}` | Supprime un profil |

## Exemple de création (POST)

```json
{
  "fullName": "Amina Ben Ali",
  "email": "amina@example.com",
  "stylePreference": "Casual",
  "favoriteColors": "Black, Beige",
  "budget": 150.00
}
```

Codes attendus : `201 Created` pour la création, `200 OK` pour les lectures et modifications, `204 No Content` pour la suppression, `400 Bad Request` pour les données invalides, `404 Not Found` si le profil n'existe pas et `409 Conflict` si l'adresse e-mail est déjà utilisée.

## Tests automatisés

```bash
mvn test
```

Les tests couvrent la création/lecture, la modification des préférences, la suppression et le contrôle des e-mails en double.
