# ServiceSphere Web

React 19 + Vite frontend for the ServiceSphere home-services marketplace.

## Requirements

- Node.js 22+
- npm 10+
- ServiceSphere Spring Boot API running at `http://localhost:8080`

## Run locally

```bash
npm install
npm run dev
```

Open the local URL printed by Vite (usually `http://localhost:5173`). API calls to `/api` are proxied to `http://localhost:8080`.

To use a separately hosted API, create `.env.local` in this folder and set:

```env
VITE_API_BASE_URL=https://your-api-host
```

## Included workflows

- Customer and provider registration/login.
- Customer marketplace browsing and category filtering.
- Customer booking requests, booking history, and cancellation.
- Provider profile onboarding, editing, and resubmission for verification.
- Provider availability controls after admin approval.
- Provider booking inbox with accept, decline, and complete actions.
- Administrator review queue with approve/reject actions.

## Tests and production build

```bash
npm test
npm run build
npm run preview
```

The production bundle is generated in `dist/`.
