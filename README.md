# Glow Modest Style

**A microservices-based modest-fashion platform for personalized outfit planning and product recommendations.**

Glow Modest Style is a student team project that helps users explore modest-fashion products and build outfit plans based on their style preferences, favorite colors, occasion, and budget.

## Project overview

The application combines a web interface with independently deployed backend services. It uses three distinct communication approaches for different responsibilities:

- **REST** for the API Gateway and the main application services.
- **gRPC** for the product recommendation service.
- **SOAP** for partner-store stock availability.

Each backend service owns its data store. The Docker Compose environment defines separate PostgreSQL databases for the Profile, Catalog, Planner, Favorites, and Partner Store services.

## Main capabilities

- Manage user profiles and fashion preferences.
- Browse a product catalog.
- Generate outfit plans using an occasion and a budget.
- Rank products using style, color, occasion, and budget criteria.
- Manage favorites and user feedback.
- Check product availability through the partner-store SOAP service.

## Architecture

```mermaid
flowchart LR
    User[User] --> Web[React Web App]
    Web --> Gateway[API Gateway - REST]

    Gateway --> Profile[Profile Service - REST]
    Gateway --> Catalog[Catalog Service - REST]
    Gateway --> Planner[Planner Service - REST]
    Gateway --> Favorites[Favorites Service - REST]

    Planner -->|gRPC| Recommendation[Recommendation Service]
    Planner -->|SOAP| Partner[Partner Store Service]

    Profile --> ProfileDB[(Profile PostgreSQL)]
    Catalog --> CatalogDB[(Catalog PostgreSQL)]
    Planner --> PlannerDB[(Planner PostgreSQL)]
    Favorites --> FavoritesDB[(Favorites PostgreSQL)]
    Partner --> PartnerDB[(Partner Store PostgreSQL)]
```

## Technology stack

| Area | Technologies |
|---|---|
| Frontend | React, TypeScript, Vite, Tailwind CSS |
| Backend | Java 17, Spring Boot |
| API communication | REST, gRPC, SOAP |
| Databases | PostgreSQL |
| Containerization | Docker, Docker Compose |

## Services and local ports

| Component | Protocol | Local port |
|---|---|---:|
| API Gateway | REST | `8087` |
| Profile Service | REST | `8081` |
| Catalog Service | REST | `8082` |
| Planner Service | REST | `8083` |
| Favorites Service | REST | `8085` |
| Partner Store Service | SOAP | `8086` |
| Recommendation Service | gRPC | `9090` |

For requests from the host computer, use `localhost`. For service-to-service communication inside Docker Compose, use the Compose service names instead of `localhost`.

## Run the project locally

### Prerequisites

- Docker Engine
- Docker Compose v2

Run the following commands from the repository root, where `docker-compose.yml` is located.

**Linux / WSL with Docker Engine:**

```bash
sudo docker compose config --quiet
sudo docker compose up --build -d
sudo docker compose ps
```

Use `docker compose` without `sudo` when your Docker environment does not require elevated permissions.

### Check the REST Gateway

```bash
curl -i http://localhost:8087/api/profiles
curl -i http://localhost:8087/api/catalog/products
```

The SOAP WSDL is published by the Partner Store service at:

`http://localhost:8086/ws/partnerStore.wsdl`

## API and integration contracts

- [OpenAPI specifications](contracts/openapi/)
- [gRPC Protocol Buffer definition](services/recommendation-service/src/main/proto/recommendation.proto)
- [SOAP XSD contract](contracts/soap/partner-store.xsd)
- [SOAP contract notes](contracts/soap/README-partner-store.md)
- [Recommendation service configuration](docs/config/README.md)

## Automated tests

Automated tests are included in several service modules. To run a module's Maven tests, open a terminal in that module's directory and execute:

```bash
mvn test
```

## Repository structure

```text
.
├── api-gateway/       # REST entry point
├── contracts/         # OpenAPI and SOAP contracts
├── docs/              # Configuration and integration notes
├── frontend/          # React web application
├── services/          # Backend microservices
├── tests/             # Integration and gateway test resources
└── docker-compose.yml # Local multi-service environment
```

---

*This project is intended for academic and demonstration purposes. Its services and integrations are developed as a collaborative team project.*
