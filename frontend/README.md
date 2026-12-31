# Awesome Pizza - Frontend UI

React + TypeScript single-page application for placing customer orders, tracking order status, and managing the kitchen queue at **Awesome Pizza** (connects to the Spring Boot backend API).

## Tech Stack

- React 19 + TypeScript (Vite)
- React Router (`react-router-dom`)
- TanStack Query (`@tanstack/react-query`)
- `openapi-typescript` (generates DTO types from the backend OpenAPI spec)

## Prerequisites

- Node.js (LTS) and `npm`
- Awesome Pizza backend running on `http://localhost:8080`

## Running the Project

Install dependencies:

```bash
npm install
```

Start the dev server:

```bash
npm run dev
```

The app runs on `http://localhost:5173`.

## Configuration

Create `frontend/.env` with the backend API base URL:

```env
VITE_API_BASE_URL=http://localhost:8080/api/v1
```

## API Contract & Type Generation

TypeScript types in `src/api/schema.d.ts` are generated from the backend's OpenAPI endpoint (`/v3/api-docs`). Whenever backend DTOs change, make sure the backend is running on `:8080` and run:

```bash
npm run gen:api
```

## Project Structure

```text
src/
├── api/
│   ├── schema.d.ts          # Auto-generated OpenAPI types (do not edit manually)
│   ├── types.ts             # Domain type aliases (Pizza, Order, OrderStatus)
│   └── client.ts            # Fetch wrapper and ApiError handling (400, 404, 409)
├── features/
│   ├── menu/                # Customer menu and cart (/)
│   ├── tracker/             # Live order status tracker (/orders/:orderCode)
│   └── kitchen/             # Kitchen queue board (/kitchen)
├── components/              # Shared UI components
├── App.tsx                  # Routes and top navigation
└── main.tsx                 # QueryClientProvider and BrowserRouter setup
```

## Routes & API Mapping

| Route | Screen | Endpoints Used |
| :--- | :--- | :--- |
| `/` | Customer Menu & Cart | `GET /api/v1/pizzas`, `POST /api/v1/orders` |
| `/orders/:orderCode` | Order Tracker | `GET /api/v1/orders/{orderCode}` |
| `/kitchen` | Kitchen Queue Board | `GET /api/v1/orders`, `PATCH /api/v1/orders/{orderCode}/status` |

## Progress & Roadmap

### Phase 1: Monorepo & Backend Prep
- [x] Configure CORS in Spring Boot (`WebConfig`) for `http://localhost:5173`
- [x] Move backend into `backend/` and set up root `.gitignore`

### Phase 2: Frontend Bootstrap & API Client
- [x] Scaffold Vite + React + TypeScript project with `react-router-dom` and `@tanstack/react-query`
- [x] Generate initial OpenAPI types (`src/api/schema.d.ts`) via `npm run gen:api`
- [x] Add `@NotNull` constraints to backend response DTOs and regenerate `schema.d.ts`
- [x] Create `frontend/.env`, `src/api/types.ts`, and `src/api/client.ts`
- [x] Set up `QueryClientProvider` and `BrowserRouter` in `src/main.tsx`

### Phase 3: Feature Screens
- [x] **Navigation & Routing (`App.tsx`):** Top navbar linking `/` and `/kitchen` plus route setup
- [x] **Customer Menu & Cart (`/`):**
  - [x] Fetch and render available pizzas (`GET /api/v1/pizzas`)
  - [x] Manage local cart state (`pizzaId -> quantity`) and customer note
  - [x] Submit order (`POST /api/v1/orders`) and redirect to `/orders/:orderCode`
- **[ ] Order Tracker (/orders/:orderCode):** Poll GET /api/v1/orders/{orderCode} and display live order status (PENDING -> IN_PREPARATION -> READY -> COMPLETED) and receipt summary
- [ ] **Kitchen Queue Board (`/kitchen`):** Poll `GET /orders`, group into `PENDING` / `IN_PREPARATION` / `READY` columns, disable starting a second order while one is active, and handle `409 Conflict` responses

### Phase 4: Wrap-up
- [ ] Test Customer and Kitchen views side-by-side (polling and `409 Conflict` lock behavior)
- [ ] Update root `README.md` with instructions to run both services