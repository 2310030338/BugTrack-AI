# BugTrack AI

**BugTrack AI** is a full-stack software issue and defect tracking system built with **Java 21**, **Spring Boot**, **Spring Security (JWT)**, **Spring Data JPA**, **MySQL**, and **React (Vite)**. It combines role-based project and bug management with a rule-based **Smart Bug Triage** assistant to help engineering teams classify, prioritize, assign, and resolve software defects efficiently.

---

## Table of Contents

- [Project Overview & Problem Statement](#project-overview--problem-statement)
- [Core Features](#core-features)
- [Technology Stack](#technology-stack)
- [Project Folder Structure](#project-folder-structure)
- [Database Setup (MySQL)](#database-setup-mysql)
- [Installation & Running on Windows](#installation--running-on-windows)
- [REST API Reference](#rest-api-reference)
- [How Smart Bug Triage Works](#how-smart-bug-triage-works)
- [Application Screenshots](#application-screenshots)
- [Testing & Build Results](#testing--build-results)

---

## Project Overview & Problem Statement

In software engineering teams, bug reports frequently arrive with inconsistent severity labels, unclear priorities, or missing component tags, slowing down triage and developer assignment.

**BugTrack AI** solves this by providing:
1. A structured, **role-based defect lifecycle** (`OPEN` → `IN_PROGRESS` → `FIXED` → `CLOSED` / `REOPENED`) scoped cleanly across Administrators, Team Leads, and Developers.
2. **Backend-enforced security** using stateless JWT authentication and method-level authorization so users can only view and modify projects, bugs, and comments they are permitted to access.
3. **Smart Bug Triage**, a transparent, deterministic keyword-matching engine that analyzes bug titles and descriptions to suggest `BugCategory`, `Priority`, and `Severity` with a clear explanation before submission.

---

## Core Features

### 1. Authentication & Security (`JWT` + `BCrypt`)
- User registration (`POST /api/auth/register`) and login (`POST /api/auth/login`) returning signed HS256 JWT tokens.
- Passwords hashed with `BCryptPasswordEncoder` and never exposed in API responses.
- Stateless Spring Security filter chain (`JwtAuthenticationFilter`), custom JSON `401 Unauthorized` / `403 Forbidden` responses, and CORS configured for React development.
- Signing secret configured via environment variable (`JWT_SECRET`), with an ephemeral key fallback in local development if unset.

### 2. Role-Based Access Control (`ADMIN`, `TEAM_LEAD`, `DEVELOPER`)
- **`ADMIN`**: Full access to user management, project CRUD, all bugs, status updates, developer assignment, and comments.
- **`TEAM_LEAD`**: View and update projects assigned to them as team lead; create, edit, delete, assign, and manage bugs within their permitted projects.
- **`DEVELOPER`**: View bugs assigned to them, update status on their assigned bugs, and view/post comments on accessible bugs.

### 3. Project Management
- Create, list, view details, update, and delete projects.
- Resolve and validate project `teamLead` assignments via `UserRepository`.
- Clean DTO responses (`ProjectResponse`) with zero password leakage or JSON infinite recursion.

### 4. Bug Management, Assignment & Advanced Filtering
- Create, read, update (`PUT /api/bugs/{id}`), delete, and assign bugs to developers (`PUT /api/bugs/{bugId}/assign/{developerId}`).
- Dynamic multi-filter search on `GET /api/bugs` using JPA Specifications (`BugSpecification`) across optional parameters:
  - `status`, `priority`, `severity`, `projectId`, `assignedToId`, `reportedById`
- Preserves original `reportedBy` and `createdAt` on updates while refreshing `updatedAt` via `@PreUpdate`.

### 5. Bug Status Tracking & Comments
- Update bug lifecycle status via `PUT` or `PATCH /api/bugs/{bugId}/status` (supporting JSON objects, raw status strings, or query parameters).
- Add, retrieve (ordered chronologically by `createdAt`), and delete comments on accessible bugs (`GET/POST /api/bugs/{bugId}/comments`, `DELETE /api/comments/{id}`).

### 6. Smart Bug Triage
- One-click **"Suggest with Smart Triage"** in the React bug form (`POST /api/bugs/triage`).
- Suggests `BugCategory`, `Priority`, and `Severity` along with matched keywords and an explanation.
- Users can accept suggestions or manually edit any dropdown before submitting; normal bug creation works independently even if triage is skipped or fails.

---

## Technology Stack

| Layer | Technologies |
| :--- | :--- |
| **Backend** | Java 21, Spring Boot 4.1.2, Spring Web MVC, Spring Data JPA, Spring Validation |
| **Security** | Spring Security 7.1.2, `BCryptPasswordEncoder`, JJWT (`0.12.6`) |
| **Database** | MySQL (`mysql-connector-j`), Hibernate ORM |
| **Frontend** | React 18, Vite 6, React Router DOM 6, Axios, CSS |
| **Testing** | JUnit 5, Mockito, Spring MockMvc (`@WebMvcTest`) |

---

## Project Folder Structure

```text
bugtrack/
├── pom.xml
├── mvnw.cmd
├── README.md
├── src/
│   ├── main/
│   │   ├── java/BugTrack/
│   │   │   ├── BugtrackApplication.java
│   │   │   ├── config/          # AppConfig (PasswordEncoder bean)
│   │   │   ├── controller/      # Auth, Bug, Comment, Project, User, SmartTriage controllers
│   │   │   ├── dto/             # Request/Response DTOs
│   │   │   ├── exception/       # GlobalExceptionHandler, ResourceNotFoundException, DuplicateResourceException
│   │   │   ├── model/           # Entities (User, Project, Bug, Comment) & Enums
│   │   │   ├── repository/      # Spring Data JPA repositories & BugSpecification
│   │   │   ├── security/        # SecurityConfig, JwtAuthenticationFilter, AccessControlService, UserDetailsService
│   │   │   └── service/         # Auth, Bug, Comment, Project, User, Jwt, SmartTriage services
│   │   └── resources/
│   │       └── application.properties
│   └── test/
│       └── java/BugTrack/       # Service, Controller, Security, and Context tests
└── frontend/
    ├── .env.example             # Template for local VITE_API_BASE_URL configuration
    ├── index.html
    ├── package.json
    ├── vite.config.js
    └── src/
        ├── api/                 # Axios client & endpoint modules
        ├── components/          # Layout, Sidebar, Topbar, ProtectedRoute, Badges, Modals
        ├── context/             # AuthContext (JWT storage, expiry check, role helpers)
        ├── pages/               # Login, Register, Dashboard, Bugs, BugForm, BugDetails, Projects, Users
        ├── styles/              # global.css (SaaS dashboard styling)
        └── utils/               # Constants & formatters
```

---

## Database Setup (MySQL)

1. Ensure **MySQL Server** is running (the existing backend configuration targets `localhost:3307`).
2. Create the database:
   ```sql
   CREATE DATABASE IF NOT EXISTS bugtrack_ai_db;
   ```
3. Verify your local settings in `src/main/resources/application.properties`:
   - Server port: `8082`
   - Database name: `bugtrack_ai_db`
   - Hibernate `ddl-auto=update` will automatically create/update the `users`, `projects`, `bugs`, and `comments` tables on startup.
   - Update datasource username/password locally if your MySQL instance uses different credentials (do not commit personal passwords to version control).

---

## Installation & Running on Windows

### Prerequisites
- **Java JDK 21**
- **Node.js (v18+ or v24) & npm**
- **MySQL Server**

### 1. Run the Spring Boot Backend
Open PowerShell in the project root (`bugtrack/`):

```powershell
# Optional for persistent JWT signing across restarts (32+ characters recommended)
$env:JWT_SECRET = "your-32-byte-or-longer-development-secret-key"

# Start backend on http://localhost:8082
.\mvnw.cmd spring-boot:run
```

### 2. Run the React Frontend
Open a second PowerShell terminal in `bugtrack/frontend/`:

```powershell
cd frontend

# Install dependencies (first time only)
npm install

# Copy the environment template to create your local .env file
Copy-Item .env.example .env

# Start Vite dev server on http://localhost:5173
npm run dev
```

Open **`http://localhost:5173`** in your browser.

---

## REST API Reference

All endpoints except `/api/auth/**` require an `Authorization: Bearer <jwt_token>` header.

### Authentication (`/api/auth`)
| Method | Endpoint | Access | Description |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/auth/register` | Public | Self-register a new `DEVELOPER` account and return JWT |
| `POST` | `/api/auth/login` | Public | Authenticate with email/password and return JWT |

### Users (`/api/users`)
| Method | Endpoint | Access | Description |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/users` | `ADMIN` | List all users (passwords excluded) |
| `GET` | `/api/users/{id}` | `ADMIN` | Get user by ID |
| `POST` | `/api/users` | `ADMIN` | Create user with BCrypt password hashing |
| `PUT` | `/api/users/{id}` | `ADMIN` | Update user details / role / optional password |
| `DELETE` | `/api/users/{id}` | `ADMIN` | Delete user |

### Projects (`/api/projects`)
| Method | Endpoint | Access | Description |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/projects` | `ADMIN`, `TEAM_LEAD` | List all projects (`ADMIN`) or assigned projects (`TEAM_LEAD`) |
| `GET` | `/api/projects/{id}` | `ADMIN`, Assigned `TEAM_LEAD` | Get project details |
| `POST` | `/api/projects` | `ADMIN` | Create project and optionally assign a `teamLeadId` |
| `PUT` | `/api/projects/{id}` | `ADMIN`, Assigned `TEAM_LEAD` | Update project details |
| `DELETE` | `/api/projects/{id}` | `ADMIN` | Delete project |

### Bugs & Smart Triage (`/api/bugs`)
| Method | Endpoint | Access | Description |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/bugs` | Authenticated (scoped) | List/filter bugs (`status`, `priority`, `severity`, `projectId`, `assignedToId`, `reportedById`) |
| `GET` | `/api/bugs/{id}` | Permitted User | Get bug details |
| `POST` | `/api/bugs` | `ADMIN`, Project `TEAM_LEAD` | Create a new bug |
| `PUT` | `/api/bugs/{id}` | `ADMIN`, Project `TEAM_LEAD` | Update bug details while preserving `reportedBy` and `createdAt` |
| `DELETE` | `/api/bugs/{id}` | `ADMIN`, Project `TEAM_LEAD` | Delete bug and cascade-delete comments |
| `PUT` | `/api/bugs/{bugId}/assign/{developerId}` | `ADMIN`, Project `TEAM_LEAD` | Assign a developer to a bug |
| `PUT` / `PATCH` | `/api/bugs/{bugId}/status` | `ADMIN`, Project `TEAM_LEAD`, Assigned `DEVELOPER` | Update bug status |
| `POST` | `/api/bugs/triage` | Authenticated | Suggest `category`, `priority`, `severity`, and explanation |

### Comments
| Method | Endpoint | Access | Description |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/bugs/{bugId}/comments` | Permitted Bug Viewer | List comments for a bug (oldest first) |
| `POST` | `/api/bugs/{bugId}/comments` | Permitted Bug Viewer | Add a comment to a bug |
| `GET` | `/api/comments` | `ADMIN` | List all comments |
| `POST` | `/api/comments` | Permitted Bug Viewer | Create comment using `Comment` entity payload |
| `DELETE` | `/api/comments/{id}` | `ADMIN`, Project `TEAM_LEAD`, Author | Delete a comment |

---

## How Smart Bug Triage Works

Smart Bug Triage (`SmartTriageService`) uses a **deterministic, rule-based Java keyword engine** rather than paid external LLM APIs, keeping it fast, predictable, and offline-ready:

1. **Text Normalization:** Concatenates `title` and `description` and normalizes to lowercase.
2. **Word-Boundary Matching:** Checks keywords using character boundary validation so short terms like `"ui"` or `"api"` do not falsely match inside unrelated words such as `"build"` or `"capital"`.
3. **Category Classification (`BugCategory`):** Evaluates component keyword rules in priority order (`SECURITY` → `DATABASE` → `API` → `PERFORMANCE` → `UI` → `BACKEND`), defaulting to `OTHER` if no component keywords match.
4. **Impact Classification (`Priority` & `Severity`):**
   - **Critical** (`CRITICAL` / `CRITICAL`): e.g., `crash`, `down`, `outage`, `data loss`, `production`, `breach`, `sql injection`, `cannot login`, `security`.
   - **High** (`HIGH` / `MAJOR`): e.g., `error`, `fail`, `broken`, `exception`, `500`, `timeout`, `deadlock`, `unauthorized`.
   - **Low** (`LOW` / `MINOR`): e.g., `typo`, `alignment`, `spacing`, `color`, `cosmetic`, `tooltip`, `label`.
   - **Default**: `MEDIUM` priority and `MODERATE` severity.
5. **Explainability:** Returns a plain-English explanation naming the matched keywords so developers know why a suggestion was made and can accept or override it before submitting.

---

## Application Screenshots

| Screen | Preview |
| :--- | :--- |
| **Login & Registration** | ![Login Page](docs/screenshots/login.png) |
| **Admin / Developer Dashboard** | ![Dashboard](docs/screenshots/dashboard.png) |
| **Bug Tracker & Filters** | ![Bugs List](docs/screenshots/bugs-list.png) |
| **Smart Bug Triage in Action** | ![Smart Triage](docs/screenshots/smart-triage.png) |
| **Bug Details & Comments** | ![Bug Details](docs/screenshots/bug-details.png) |
| **Projects & User Management** | ![Projects and Users](docs/screenshots/projects-users.png) |

---

## Testing & Build Results

### Backend Unit & WebMvc Tests
Executed with JUnit 5, Mockito, and Spring `@WebMvcTest` (mocking database repositories where needed):
- **51 tests run, 0 failures, 0 errors, 0 skipped**:
  - Service unit tests (`29` tests): `AuthServiceTest` (4), `BugServiceTest` (7), `CommentServiceTest` (3), `JwtServiceTest` (2), `ProjectServiceTest` (4), `SmartTriageServiceTest` (5), `UserServiceTest` (4).
  - Controller & Security tests (`22` tests): `AuthControllerTest` (3), `BugControllerTest` (6), `CommentControllerTest` (3), `ProjectControllerTest` (1), `SmartTriageControllerTest` (2), `UserControllerTest` (3), `SecurityAuthorizationTest` (4).
- **Important Note:** Full Spring Boot context integration test `BugtrackApplicationTests.contextLoads()` requires a live MySQL instance on `localhost:3307` (`bugtrack_ai_db`) and was not run inside the offline/sandboxed verification environment.

### Frontend Production Build
Executed `npm run build` (`vite build`) in `frontend/`:
- **Result:** Build succeeded cleanly (`115` modules transformed into `frontend/dist/`).
- **Note:** Interactive end-to-end browser flows against a live MySQL + Spring Boot backend should be verified locally after starting both servers.
