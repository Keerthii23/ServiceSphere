# ServiceSphere Web

React + Vite frontend for the ServiceSphere home-services marketplace.

## Requirements

- Node.js 22+
- npm 10+
- ServiceSphere Spring Boot API running on port 8080

## Run locally

```bash
cd frontend
npm install
npm run dev
```

Open the local URL printed by Vite. API calls to `/api` are proxied to `http://localhost:8080` by default.

To use a separately hosted API, create `.env.local` and set:

```env
VITE_API_BASE_URL=https://your-api-host
```

## Production build

```bash
npm run build
npm run preview
```

The production bundle is generated in `dist/`.

## Included flows

- Customer registration and login using the existing JWT API.
- Browse service categories and verified providers.
- Filter providers by category.
- Submit service bookings with a future date/time and service address.
- View customer bookings and cancel pending/accepted requests.
- Provider booking inbox with accept, decline, and complete actions.

The API currently registers new accounts as customers. Provider accounts must already exist with the `PROVIDER` role and a provider profile in the backend.
