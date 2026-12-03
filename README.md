# PeerHour

PeerHour is a community skill exchange where members teach and learn without money. Each completed teaching hour earns one time credit; each completed learning hour uses one. The product tagline is **Share What You Know. Learn What You Love.**

This repository is an in-progress local-first Java 25 application, not a completed PeerHour product. Auth and browser pages for registration, email verification, password login, Google OIDC login, public information, and the skills empty state are implemented and unit-tested. Google OAuth has not been exercised through a real provider login in this work. The operator reports that ADMIN login works. Public routes, assets, CSRF behavior, and role protections are covered by Gateway tests; local verification of the latest Gateway/Auth changes is recorded in IMPLEMENTATION_STATUS.md. Local self-registration still requires SMTP before an account can be created and verified; Marketplace data and most product workflows remain unfinished.

## Planned features

- Public landing pages, member profiles, skill offers, and learning requests.
- User and administrator experiences. ADMIN handles community reports and moderation.
- Password and Google OpenID Connect sign-in. Google identities are resolved by the provider's stable subject; an email match alone never merges an existing PeerHour account.
- Booking requests, explicit schedule proposals, and booking-specific private conversations.
- Persisted message history with REST polling and unread indicators.
- A credit wallet, reservations, immutable ledger, reviews, and disputes.
- Manual Zoom join-link sharing on accepted bookings. A teacher creates a Zoom meeting outside PeerHour and pastes only the participant-facing HTTPS join URL into the booking.
- A separate support chatbot using Spring AI and Gemini.
- Email verification and password recovery.

## Technology

Java 25, Spring Boot 4.2, Spring Cloud 2026.0, Spring AI 2.1, Spring Security, Spring Data MongoDB, Thymeleaf, Bootstrap 5, Maven, Docker Compose, and Nginx.

The version lines are aligned using the official Spring compatibility information: Spring Boot 4.2 supports Java 25; Spring Cloud 2026.0 is the current release train for that Boot generation; Spring AI 2.1 targets Boot 4.2. See [Spring Boot requirements](https://docs.spring.io/spring-boot/system-requirements.html), [Spring Cloud releases](https://github.com/spring-cloud/spring-cloud-release/releases), and [Spring AI compatibility](https://github.com/spring-projects/spring-ai#spring-boot-version-compatibility).

## Repository layout

- api-gateway: Thymeleaf application and public API edge
- discovery-server: Eureka
- microservices/auth-service: identity, registration, and authentication
- microservices/marketplace-service: profiles, offers, requests, and moderation reports
- microservices/exchange-service: bookings, conversations, credits, and reviews
- microservices/ai-assistant-service: separate support-chat history and Gemini integration
- nginx: local single-URL edge load balancer
- docs: architecture, API, development, and continuation notes
- scripts: local development helpers

## Required tools

- JDK 25.
- Docker Desktop with Docker Compose.
- Internet access for the first Maven Wrapper dependency download.

The Maven Wrapper is the supported build entry point (.\mvnw.cmd on Windows and ./mvnw on Unix-like systems). Maven is not required to be installed globally.

## Configuration

Copy .env.example to .env when ready to configure external services. It contains empty placeholders only. Do not commit .env, private keys, or real credentials.

The local MongoDB replica set is intended for development and transaction testing. Each application service owns its own database. Database URIs, Google OAuth, Gemini, SMTP, signing keys, OTP hashing pepper, and encryption keys are configured externally. `scripts/start-local.ps1` creates ignored local-only RSA keys and an OTP pepper when they are missing. Configure SMTP before creating accounts; with SMTP absent, registration returns an explicit unavailable error before saving an account. There are no fake success responses. Setup instructions are in docs/DEVELOPMENT_GUIDE.md.

### Google OAuth / OpenID Connect

Google sign-in is disabled until `GOOGLE_OAUTH_ENABLED=true`, `GOOGLE_CLIENT_ID`, and `GOOGLE_CLIENT_SECRET` are all configured. Put the values from your Google Cloud OAuth web client in the root `.env`; keep the secret out of templates and JavaScript. The browser origin is `http://localhost:8080`. Add this exact Authorized redirect URI in Google Cloud Console: `http://localhost:8080/login/oauth2/code/google`. Auth Service owns the OIDC callback and PeerHour account/JWT work; API Gateway proxies both public OAuth paths. The callback uses Spring Security's default `/login/oauth2/code/google` endpoint and the configured `GOOGLE_REDIRECT_URI` defaults to the same public URL.

Password and Google sign-in share the same HttpOnly, host-only PeerHour access and refresh cookies. They use `SameSite=Lax` so the access cookie is available after Google's top-level GET callback redirect; refresh remains limited to `/api/auth/v1`. Local HTTP sets `Secure=false`, while the secure-cookie setting defaults to `true` for HTTPS deployments. Gateway CSRF protection remains enabled for state-changing requests. Nginx access logs record the URI path without query parameters, so callback codes and state values are excluded.

Google sign-in resolves an existing account only by the stable Google `sub`. If the verified Google email matches an existing PeerHour account but the `sub` is not already associated with it, Auth rejects the sign-in and does not merge the accounts; the member must use the original PeerHour sign-in method. New Google registrations receive USER. There is no account-link UI or linking flow. `/favicon.ico` is a public Gateway static resource and requires no token.

```dotenv
GOOGLE_OAUTH_ENABLED=true
GOOGLE_CLIENT_ID=YOUR_WEB_CLIENT_ID.apps.googleusercontent.com
GOOGLE_CLIENT_SECRET=YOUR_WEB_CLIENT_SECRET
GOOGLE_REDIRECT_URI=http://localhost:8080/login/oauth2/code/google
```

After changing `.env`, rebuild and restart the Auth and Gateway containers, then restart Nginx so its upstream addresses refresh:

```powershell
docker compose up -d --build auth-service-1 api-gateway-1 api-gateway-2
docker compose restart nginx
docker compose ps
```

Open `http://localhost:8080/login` and choose **Continue with Google**. After authentication, Auth issues PeerHour's JWT and refresh cookie and redirects USER to `/user/dashboard` or ADMIN to `/admin/dashboard`. Local tests do not verify a live Google login; confirm the selected role's dashboard loads after a real provider sign-in before treating OAuth as end-to-end verified. See [Google OAuth details](docs/ARCHITECTURE.md#google-openid-connect) and [development setup](docs/DEVELOPMENT_GUIDE.md#google-oauth).

The first ADMIN uses a one-time Auth bootstrap endpoint with an operator supplied 256-bit token and no default credentials. The operator reported that the local bootstrap succeeded. The bootstrap token is no longer configured in the running Auth container, and its local token file has been removed. See the development guide for the login check; never share the password in chat.

On this workstation Docker Desktop provides about 1.92 GiB to Linux containers. A single-instance stack is healthy; the full two-replica topology needs more memory, with 4 GB recommended. The first-admin helper prompts for a fresh password locally; never put it in chat or `.env`.

## Build and run

Run the full build and start the stack with .\scripts\start-local.ps1. To run the steps manually, execute .\mvnw.cmd -B -ntp verify, then `docker --context default compose up -d --build`. The Docker images package the local build artifacts, so run Maven first. The intended local URL is http://localhost:8080, routed through Nginx. Internal services and Eureka will not publish public host ports.

## Project status

See IMPLEMENTATION_STATUS.md for verified progress, current limitations, and the next task. Do not treat a module or file's existence as a completed feature.
