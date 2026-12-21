# ServiceKart

A neighbourhood services directory for finding trusted tutors, plumbers, electricians and contractors. Customers can search approved providers, view work photos, recommend providers and exchange messages. Providers manage their listings and administrators review them.

## Architecture

```mermaid
flowchart LR
  U["Browser"] --> F["Static frontend<br/>HTML, CSS, JavaScript"]
  F -->|HTTPS and bearer token| A["Spring Boot API"]
  A --> S["Services and Spring Data JPA"]
  S --> P[("PostgreSQL")]
  A -->|Flyway migrations| P
  A -->|Work photos| C["Cloudinary or local storage"]
  A -->|Notifications| M["SMTP"]
```

## Project structure

```text
service-cart/
├── backend/       Java 21, Spring Boot, Spring Security, Flyway and tests
├── frontend/      Static bilingual UI, assets and legacy templates
├── docs/          Deployment, language and operational guides
├── deploy/        Hosting examples
├── scripts/       Local startup, verification and frontend build scripts
├── .github/        CI and secret scanning workflow examples
├── render.yaml    Render Blueprint for this repository layout
└── docker-compose.yml
```

## Run locally

Install Docker Desktop and start its engine. From this folder in Windows Command Prompt run

```bat
scripts\start-local.cmd
```

The local script starts PostgreSQL and the API, then opens the frontend at http://localhost:5174/. The API uses http://localhost:18081. Local credentials are generated in the ignored `.env.local` file. Keep that file private.

## Verify

With Java 21 installed, run

```bat
scripts\verify.cmd
```

The backend test profile uses an in-memory database. For an integration smoke test, start the local stack and check http://localhost:18081/actuator/health.

## Hosting

See [Render and Neon](docs/RENDER-NEON.md) for a free-tier preview setup, including Cloudinary and SMTP configuration. Use the `service-cart/render.yaml` Blueprint path when connecting this repository. The API and static site require their exact HTTPS origins. Keep database credentials, mail passwords and image-host secrets in the hosting dashboard.

AWS and other deployment examples are in [docs](docs/) and [deploy](deploy/). Free plans have limits and can sleep.

## Security and repository layout

Do not commit environment files, database dumps or uploaded user photos. The workflows under `.github/workflows` are examples in this subfolder. GitHub Actions only discovers workflows in the repository root's `.github/workflows` directory, so move and adjust them there if you want to enable CI for this project.
