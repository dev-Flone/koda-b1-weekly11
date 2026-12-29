# KodaDesk frontend

React and Vite client for the Spring Boot API.

## Run locally

1. Copy `.env.example` to `.env` and set `VITE_API_BASE_URL` to the backend API base URL.
2. Start the backend with the `dev` profile if requester registration is needed.
3. Run `npm install` and `npm run dev` from this directory.

`VITE_ENABLE_REGISTRATION` is on in the development example so the registration screen matches the Weekly 11 reference. Keep it off in production; the backend also accepts `/api/auth/register` only with its development profile.

## Authentication

The access token is held only in the in-memory auth module and sent as `Authorization: Bearer <token>`. Logout and any `401` response clear the token and signed-in user. Reloading the page requires signing in again because this backend does not provide a refresh-token endpoint. Do not store access tokens or external email provider keys in browser storage or frontend environment variables.
