# marketplace

Jumia-style multi-vendor e-commerce backend — Java 17, Spring Boot 3, MySQL.
Every flow is wired end-to-end (auth → onboarding → catalog → cart → checkout → payment → reviews).
The frontend only needs to call the REST endpoints below — no backend editing required.

## 1. Before running

Config is split across three YAML files in `src/main/resources/`:

| File | Purpose |
|---|---|
| `application.yml` | Common settings shared by every profile — no secrets, always safe to commit |
| `application-dev.yml` | **Active by default.** Local MySQL settings can be overridden with `DEV_DB_URL`, `DEV_DB_USERNAME`, and `DEV_DB_PASSWORD`; it uses dev-only JWT/webhook values, a local bootstrap admin, and logs OTP emails to the console |
| `application-prod.yml` | Every value comes from an environment variable — nothing hardcoded. Activate with `SPRING_PROFILES_ACTIVE=prod` |

### Running locally (dev profile, zero config edits)

1. Make sure MySQL is running locally. The datasource URL has
   `createDatabaseIfNotExist=true`, and Flyway creates every table from the migrations
   automatically on first boot. Set `DEV_DB_USERNAME` and `DEV_DB_PASSWORD` in your IDE run
   configuration if your local MySQL credentials differ from the defaults.
2. Run it: `mvn spring-boot:run` (no `--spring.profiles.active` flag needed — `dev` is the
   default, set in `application.yml`).
3. A `PENDING_VERIFICATION` admin won't exist — instead, an **ACTIVE** admin is created
   automatically on first boot from `application-dev.yml`'s `app.admin.bootstrap-email`/
   `bootstrap-password` (`admin@local.test` / `Admin123!` by default) — log in with those immediately.
4. **No SMTP needed to test locally.** Signup/address-verification/password-reset OTPs are
   written to the console (`LoggingMailServiceImpl`) instead of actually emailed — copy the
   code straight out of your terminal output.

Once it's up: **`GET /api/health`** → `{"status":"UP"}` confirms it's reachable, and
**`/swagger-ui.html`** gives you a live, clickable list of every endpoint below — see
section 4 for how to actually call protected endpoints from it.

### Running in production (prod profile)

Activate it with `SPRING_PROFILES_ACTIVE=prod` (or `--spring.profiles.active=prod`), and set
these environment variables on your host — `application-prod.yml` has **no defaults** for
most of these, so the app refuses to start if one's missing rather than silently running
with something unset:

| Env var | What to put |
|---|---|
| `DB_URL` / `DB_USERNAME` / `DB_PASSWORD` | Your production MySQL connection |
| `SMTP_BREVO_MAIL_PASSWORD` (or `MAIL_PASSWORD`) / `MAIL_FROM` | Brevo SMTP key and a sender address verified in Brevo. Production defaults to Brevo's host, port 587, and configured login; override `SMTP_BREVO_MAIL_HOST`, `SMTP_BREVO_MAIL_PORT`, or `SMTP_BREVO_MAIL_USERNAME` if needed. `LoggingMailServiceImpl` is dev-only; production sends real email. |
| `JWT_SECRET` | A long random string — generate with `openssl rand -base64 64` |
| `PAYMENT_WEBHOOK_SECRET` | A random secret — used to verify `/api/webhooks/payment` calls |
| `CORS_ALLOWED_ORIGINS` | Your deployed frontend's URL(s), comma-separated |
| `ADMIN_BOOTSTRAP_EMAIL` / `ADMIN_BOOTSTRAP_PASSWORD` | Optional — leave both unset to skip the one-time admin bootstrap entirely |

Build with `mvn package`, run with `java -jar target/*.jar` (plus the env vars/profile above).

## 2. How the frontend should use it

- Base URL: `http://localhost:8080` (or wherever you deploy it)
- Every response is wrapped the same way: `{ success, message, data, timestamp }`
- After login, store `accessToken` + `refreshToken`. Send `Authorization: Bearer <accessToken>`
  on every authenticated request. When a request 401s because the access token expired, call
  `/api/auth/refresh` with the refresh token to get a new pair — no need to log in again.

### Reading endpoint names

The endpoint reference uses the HTTP method as the action and the path as the resource:

| Method | What it means | Example |
|---|---|---|
| `GET` | Read or list information | `GET /api/products/42` — view product 42 |
| `POST` | Create something or perform an action | `POST /api/orders/checkout` — place an order |
| `PATCH` | Update selected fields or status | `PATCH /api/cart/update-item/7?quantity=2` — change item quantity |
| `DELETE` | Remove something | `DELETE /api/wishlist/remove-product/42` — remove product 42 from my wishlist |

In Swagger UI, each operation is labeled with a plain-English action and describes its
access requirements, inputs, and result. `{id}` or `{productId}` in a path is a value the
frontend supplies, for example `/api/products/42`.

## 3. Full endpoint reference

### Auth — `/api/auth` (all public)
| Method | Path | Purpose |
|---|---|---|
| POST | `/signup` | Create account (role: BUYER or SELLER). Sends an email OTP. |
| POST | `/verify-otp` | Verify email/phone/password-reset OTP → `{email, code, purpose}` |
| POST | `/resend-otp?email=` | Resend the email-verification OTP |
| POST | `/login` | → `{email, password}` → returns `AuthResponse` (tokens + user) |
| POST | `/refresh` | → `{refreshToken}` → new token pair |
| POST | `/logout` | → `{refreshToken}` → revokes it |

### Addresses — `/api/addresses` (authenticated)
No code, no waiting — a buyer or seller just inputs an address and it's accepted immediately.
| Method | Path | Purpose |
|---|---|---|
| POST | `/add-address` | Add address → `{line1, line2?, city, state, postalCode?, country, latitude?, longitude?, isDefault?}` |
| GET | `/my-addresses` | List my addresses |
| PATCH | `/{id}/set-as-default` | Set the selected address as my default |
| DELETE | `/{id}/delete-address` | Delete the selected address |

If `latitude`/`longitude` are included (e.g. from a map picker on the frontend), the address
is recorded as location-backed (`verifyMethod: GEOCODE`); otherwise it's accepted as typed
(`verifyMethod: MANUAL`). Either way `verifyStatus` is `VERIFIED` immediately — there's no
blocking step and checkout doesn't gate on it. (There's no real geocoding API call here —
`GEOCODE` just means "coordinates were supplied with it," not that they were validated
against the typed address. Wire a real geocoding provider into `AddressServiceImpl` if you
want that check.)

### Seller onboarding
| Method | Path | Role | Purpose |
|---|---|---|---|
| POST | `/api/seller/apply` | SELLER | Apply with business details, `storeType`, optional store coordinates/location, and proof-of-business doc URL |
| GET | `/api/seller/me` | SELLER | Check my application status |
| PATCH | `/api/seller/store-location` | SELLER | Set/update `{locationAddress?, city?, state?, latitude, longitude}` for nearby-store discovery |
| GET | `/api/admin/sellers/pending` | ADMIN | List pending applications |
| POST | `/api/admin/sellers/{id}/decision` | ADMIN | `{approve: true/false, rejectionReason}` |

**Only an `APPROVED` seller can create products.**

### Store and market discovery

Buyers can discover approved businesses that have at least one active listing. Sellers choose
`storeType` when applying: `RESTAURANT`, `SUPERMARKET`, `MARKET`, `GROCERY_STORE`, `CANTEEN`,
`FOOD_VENDOR`, or `OTHER`. Store coordinates can be supplied during seller application or
updated later. Food menus and market items use the existing product, category, cart, and checkout flows.

| Method | Path | Purpose |
|---|---|---|
| GET | `/api/stores?type=SUPERMARKET&name=&page=&size=` | Browse approved stores by type/name; omit filters to browse all |
| GET | `/api/stores/nearby?latitude=&longitude=&radiusKm=10&type=&page=&size=` | Find active approved stores within the requested radius, sorted nearest first; distance is returned in km |
| GET | `/api/stores/{storeId}/products?page=&size=` | Browse that store's active menu or market listings |

The frontend can ask permission for buyer location with the browser/device geolocation API and
send latitude/longitude to `/api/stores/nearby`; a location picker can be used instead if
permission is declined. No external map API is required for the backend's radius search. From a
store product, buyers use normal product details, add items to `/api/cart`, and place an order
through `/api/orders/checkout`.

### Categories
| Method | Path | Role | Purpose |
|---|---|---|---|
| GET | `/api/categories` | public | All categories |
| GET | `/api/categories/roots` | public | Top-level categories |
| GET | `/api/categories/{id}/children` | public | Sub-categories |
| POST | `/api/admin/categories` | ADMIN | Create `{name, parentId?}` |
| DELETE | `/api/admin/categories/{id}` | ADMIN | Delete |

### Products
| Method | Path | Role | Purpose |
|---|---|---|---|
| GET | `/api/products?name=&categoryId=&minPrice=&maxPrice=&page=&size=` | public | Search/filter ACTIVE products — every param optional, paginated |
| GET | `/api/products/{id}` | public | One product + its variants + images |
| GET | `/api/products/category/{categoryId}?page=&size=` | public | Shortcut for `?categoryId=`, paginated |
| POST | `/api/seller/products` | SELLER | Create product (starts as `DRAFT`) |
| PATCH | `/api/seller/products/{id}` | SELLER | Partial update `{name?, description?, categoryId?}` |
| DELETE | `/api/seller/products/{id}` | SELLER | Delete — blocked with a clear message if any variant has order history (delist instead) |
| POST | `/api/seller/products/{id}/variants` | SELLER | Add a variant (SKU/size/color/price/initial stock) |
| PATCH | `/api/seller/products/{id}/variants/{variantId}` | SELLER | Partial update `{size?, color?, price?}` — SKU is immutable |
| DELETE | `/api/seller/products/{id}/variants/{variantId}` | SELLER | Delete — blocked if this variant has order history |
| PATCH | `/api/seller/products/{id}/variants/{variantId}/stock` | SELLER | `{delta}` — positive adds stock, negative removes it |
| POST | `/api/seller/products/{id}/images` | SELLER | `{imageUrl, sortOrder}` — just stores the URL (upload the file to S3/Cloudinary/etc. yourself first) |
| DELETE | `/api/seller/products/{id}/images/{imageId}` | SELLER | Remove an image |
| POST | `/api/seller/products/{id}/publish` | SELLER | Flip to `ACTIVE` (needs ≥1 variant) |
| GET | `/api/seller/products/mine` | SELLER | My products (any status, unpaginated) |

Paginated endpoints return `{content, page, size, totalElements, totalPages}` — standard
Spring Data paging. Pass `?page=0&size=20&sort=name,asc` etc.; defaults to page 0, size 20.

### Cart — `/api/cart` (authenticated)
| Method | Path | Purpose |
|---|---|---|
| GET | `/my-cart` | View my cart with line totals |
| POST | `/add-item` | `{variantId, quantity}` — adds a product option and checks stock |
| PATCH | `/update-item/{itemId}?quantity=` | Update quantity (0 removes it) |
| DELETE | `/remove-item/{itemId}` | Remove item from my cart |

### Orders & Payment
| Method | Path | Role | Purpose |
|---|---|---|---|
| POST | `/api/orders/checkout` | authenticated | `{addressId, paymentMethod, couponCode?}` — from cart |
| GET | `/api/orders?page=&size=` | authenticated | My orders, newest first, paginated |
| GET | `/api/orders/{id}` | authenticated | One order + items + subtotal/shipping/discount breakdown |
| POST | `/api/orders/{id}/cancel` | authenticated (owner) | Only while still `PLACED` — restocks inventory |
| PATCH | `/api/admin/orders/{id}/status` | ADMIN | Update fulfillment status — `CANCELLED` also restocks |
| GET | `/api/orders/{orderId}/payment` | authenticated (owner) or ADMIN | Payment status for an order |
| POST | `/api/admin/orders/{orderId}/payment/confirm` | ADMIN | `{status, txnRef}` — manual confirm (e.g. `CASH_ON_DELIVERY`, testing) |
| POST | `/api/webhooks/payment` | signature-verified, no JWT | `{orderId, status, txnRef}` + `X-Webhook-Signature` header — see below |
| GET | `/api/seller/orders?page=&size=` | SELLER | **"My sales"** — every line item across every order containing one of your products |

`GET /api/seller/orders` closes a real gap: sellers previously had no way to see which
orders contained their products at all. It returns a leaner, privacy-conscious shape
(`SellerOrderItemResponse`: product, quantity, price, order status, buyer's first name, and
ship-to city/state — not the buyer's full name, email, phone, or exact street address).
There's no per-seller fulfillment status yet, though — one `OrderRecord` has a single status
for the whole order, so in a multi-seller cart, one seller can't independently mark just
their own items shipped. Splitting fulfillment status per seller would need a schema change
(a status field on `OrderItem` or a junction table) — a known limitation, not a bug.

`OrderResponse` now breaks the total down as `subtotal`, `shippingFee`, `discountAmount`,
`couponCode`, `totalAmount` (`totalAmount = subtotal + shippingFee - discountAmount`).
Inventory is restocked consistently in every cancellation path (buyer cancel, admin
force-cancel, payment failure) — they all route through the same internal logic.

> **Payment security, fixed in this pass**: `getByOrderId` and the manual confirm endpoint
> previously had **no ownership or role check at all** — any logged-in user could view or
> confirm any order's payment by guessing the `orderId`. Fixed: `GET .../payment` now
> requires you to own the order (or be ADMIN), and manual confirm moved to
> `/api/admin/orders/{orderId}/payment/confirm` (ADMIN-only).
>
> **Webhook signature**: `POST /api/webhooks/payment` is public (no JWT) because the caller
> is a payment gateway, not a logged-in user. It's instead protected by an
> `X-Webhook-Signature` header — HMAC-SHA256 of `"{orderId}:{status}:{txnRef}"` using
> `app.payment.webhook-secret`, computed with `WebhookSignatureUtil`. **This is a generic,
> working pattern for your own integration/testing — it is NOT Paystack's, Flutterwave's,
> or Stripe's actual signature format.** Wiring a real gateway means reading their docs and
> matching their exact scheme (usually HMAC over the raw request body, under their own
> header name) — see the comment in `PaymentWebhookController` for specifics on what to change.

### Coupons
| Method | Path | Role | Purpose |
|---|---|---|---|
| POST | `/api/admin/coupons` | ADMIN | `{code, discountType: PERCENTAGE\|FIXED, discountValue, minOrderAmount?, usageLimit?, expiresAt?}` |
| GET | `/api/admin/coupons` | ADMIN | List all coupons |
| PATCH | `/api/admin/coupons/{code}/deactivate` | ADMIN | Deactivate (soft — history is kept) |
| POST | `/api/coupons/preview` | authenticated | `{code}` — validates against your current cart subtotal, returns the discount without applying it |

Pass `couponCode` in the checkout body to actually apply one. Validation (active, not
expired, usage limit, minimum order amount) happens again at checkout time — a preview
isn't a reservation, so a coupon that was valid when previewed could still fail at checkout
if, say, its usage limit got hit by someone else in between.

### Your own profile — `/api/users/me` (any authenticated user)
| Method | Path | Purpose |
|---|---|---|
| GET | `/get-my-profile` | Fetch your own profile (previously only came back inline in signup/login) |
| PATCH | `/update-my-profile` | Update `{firstName?, lastName?, phone?}` — changing phone resets `phoneVerified` |
| POST | `/change-password` | `{currentPassword, newPassword}` while logged in — revokes other sessions |

### Reviews
| Method | Path | Purpose |
|---|---|---|
| POST | `/api/reviews` | authenticated — `{productId, rating, comment}` |
| GET | `/api/products/{productId}/reviews?page=&size=` | public, paginated |

### Wishlist — `/api/wishlist` (authenticated)
The "save for later" / heart-icon feature — was entirely missing before.
| Method | Path | Purpose |
|---|---|---|
| GET | `/my-wishlist?page=&size=` | View my saved products, including name, lowest variant price, thumbnail, and date added |
| POST | `/add-product/{productId}` | Save a product — idempotent, saving something already on the list is a no-op |
| DELETE | `/remove-product/{productId}` | Remove a product from my wishlist |
| GET | `/check-product/{productId}` | Returns `{wishlisted: true/false}` — useful for rendering a filled/empty heart |

### Password reset (also used for a new admin's first login — see below)
| Method | Path | Purpose |
|---|---|---|
| POST | `/api/auth/forgot-password` | `{email}` — sends an OTP. Always returns the same message whether or not the email exists, to avoid leaking registered emails. |
| POST | `/api/auth/reset-password` | `{email, code, newPassword}` — sets the new password, revokes all existing sessions |

### Buyer onboarding — `/api/buyer/onboarding` (role: BUYER or ADMIN)
A lightweight checklist flow on top of what already exists (email verification + addresses),
so a frontend can show "finish setting up your account" progress after signup.

| Method | Path | Purpose |
|---|---|---|
| GET | `/status` | → `{emailVerified, hasVerifiedAddress, onboardingCompleted}` |
| POST | `/complete` | Marks onboarding done — fails with a clear message if email isn't verified yet or no address is verified yet |

Typical flow: `signup` → verify email OTP → `POST /api/addresses/add-address` (accepted immediately, no
verification step) → `POST /api/buyer/onboarding/complete`.

### Admin onboarding (how you actually get an admin into the system)
There was previously no way to create an `ADMIN` account at all (self-registration as ADMIN is
blocked). Two ways now exist:

1. **First admin — automatic, one-time bootstrap.** Already set in `application-dev.yml`
   (`admin@local.test` / `Admin123!`) — for production, set `ADMIN_BOOTSTRAP_EMAIL`/
   `ADMIN_BOOTSTRAP_PASSWORD` env vars before first boot instead. On startup, if no user
   with that email exists yet, it's created as an active `ADMIN` automatically. They're only
   read once, at startup — unset them afterward if you don't want this running on every deploy.
2. **Every admin after that** — `POST /api/admin/admins` (ADMIN only) with
   `{email, phone, firstName, lastName}`. The new admin gets an unusable random password and
   an emailed OTP; they call `/api/auth/reset-password` to set their real password before
   their first login.

### Staff onboarding — invite link, with access assigned up front
A `STAFF` account is a limited role with **no access by default**. Rather than an admin
directly creating the account, an admin sends an **invite link** with the intended
permissions already attached — the staff member completes their own signup through that
link, and the permissions apply automatically the moment they accept.

| Method | Path | Role | Purpose |
|---|---|---|---|
| POST | `/api/admin/staff/invites` | ADMIN | `{email, permissions: [ORDERS, PRODUCTS, ...]}` — creates the invite, emails the link |
| GET | `/api/admin/staff/invites` | ADMIN | List every invite (pending/accepted/expired/revoked) + its link |
| DELETE | `/api/admin/staff/invites/{id}` | ADMIN | Revoke a still-pending invite |
| GET | `/api/staff-invites/{token}` | public | Preview — `{email, permissions, expiresAt}`. No account exists yet, so no auth. |
| POST | `/api/staff-invites/{token}/accept` | public | `{firstName, lastName, phone, password}` — creates the account, applies every permission on the invite, and logs them straight in (returns `AuthResponse`) |

`permissions` is any combination of `ORDERS`, `SELLERS`, `PRODUCTS`, `USERS`, `PAYMENTS`,
`REVIEWS` — this is what an admin uses to control exactly which parts of the site a given
staff member can see. The invite link is built as `{app.frontend-url}/staff-onboard?token=...`
— point your frontend's routing at that path to render the "set your password" page. Invites
expire after 7 days; `GET`ing or accepting an expired one marks it `EXPIRED` and rejects it.
The create-invite response also includes `inviteLink` directly (not just the email) — handy
in dev mode, where the email itself is only logged to the console (see section 1).

Once accepted, an admin can still adjust an existing staff member's access directly (add a
scope they weren't originally invited with, or take one away) without a new invite:

| Method | Path | Role | Purpose |
|---|---|---|---|
| GET | `/api/admin/staff` | ADMIN | List all active staff + their current permissions |
| POST | `/api/admin/staff/{id}/permissions` | ADMIN | Grant one additional scope → `{scope}` |
| DELETE | `/api/admin/staff/{id}/permissions/{scope}` | ADMIN | Revoke one scope |

Staff then hits their own read-only endpoints — same login flow as everyone else:

| Method | Path | Requires |
|---|---|---|
| GET | `/api/staff/my-permissions` | STAFF or ADMIN — see which scopes you currently hold |
| GET | `/api/staff/orders?page=&size=` | `ORDERS` scope |
| GET | `/api/staff/sellers?page=&size=` | `SELLERS` scope |
| GET | `/api/staff/products?page=&size=` | `PRODUCTS` scope |
| GET | `/api/staff/users?page=&size=` | `USERS` scope |
| GET | `/api/staff/payments?page=&size=` | `PAYMENTS` scope |
| GET | `/api/staff/reviews?page=&size=` | `REVIEWS` scope |

All six are paginated (same `{content, page, size, totalElements, totalPages}` shape).

A staff member hitting a scope they weren't granted gets a clean 401 ("You don't have monitor
access to orders", etc.) rather than a 403/500 — `ADMIN` always passes every scope check since
it already has unrestricted access through its own role-gated endpoints.

## 4. Caching

Added via Spring's cache abstraction (`CacheConfig`). The default `dev` profile uses
Caffeine in-memory. Activate the `redis` profile alongside `prod` to use shared Redis
caches and shared login/OTP rate limits across app instances. Local Docker Compose starts
Redis automatically; managed Redis can be configured with `REDIS_HOST`, `REDIS_PORT`, and
optional `REDIS_PASSWORD`.

| Cached | TTL | Evicted on |
|---|---|---|
| `GET /api/categories`, `/roots`, `/{id}/children` | 10 min | Any `POST`/`DELETE` under `/api/admin/categories` |
| `GET /api/products/{id}` | 10 min | Any seller write to that product — update, delete, variant/image/stock changes, publish — and any new review on it (ratings would go stale otherwise) |

**Deliberately not cached**: paginated product search/listing results (`GET /api/products`
with filters). Caching every distinct filter+page combination would grow unbounded and go
stale the moment stock or price changes — far less worthwhile than caching the single-product
lookups those listings link to.

On top of the server-side cache, `GET /api/categories/**` and the public `GET /api/products/**`
browsing endpoints also send a `Cache-Control: public, max-age=60` (categories) or `max-age=30`
(products) header, so a browser or CDN in front of this API can skip the round trip entirely
for a repeat request within that window.

**Also closed in this pass — a real N+1 query problem**, not just a caching gap: product
*listing* endpoints (`/api/products` search, `/api/seller/products/mine`, every `/api/staff/products`
page) built each product's response one at a time, and the per-product path itself queried
inventory once **per variant**. For a page of 20 products with ~3 variants each, that was
roughly **140 separate queries for a single listing request**. `ProductServiceImpl.toResponseBatch`
now assembles a whole page with 4 queries total, regardless of page size or variant count —
one batched query each for variants, stock, images, and rating stats, joined in memory. The
single-product path (`getById`) is unchanged and doesn't need this, since it's exactly one
product and is cached on top of that anyway.

## 5. Security hardening

A few gaps that existed before this pass, now closed:

- **No brute-force protection on login.** `POST /api/auth/login` had no lockout — nothing
  stopped unlimited password guesses against one account. Fixed: 5 failed attempts for an
  email locks it out for 15 minutes (`RateLimiterService`, in-memory/per-JVM — see the caching
  note above about what that means if you scale to multiple instances). Cleared immediately
  on a successful login.
- **Credential stuffing specifically wasn't caught by the above.** That attack's pattern is
  many *different* accounts, 1-2 attempts each, from one source — each account stays well
  under its own 5-attempt threshold. Added a second, IP-based counter: 20 failed attempts
  across *any* accounts from one source IP locks that IP out for 15 minutes too (not cleared
  on a success, since a stuffing run can include real hits mixed in with failures). See
  `ClientIpUtil` for how the IP is extracted, and its important caveat: this is only
  trustworthy behind a reverse proxy that sets `X-Forwarded-For` itself — if this app were
  ever directly internet-facing with no proxy in front, a client could put anything in that
  header. Most managed hosts (Railway, Render, behind an ALB) handle this correctly by default.
- **Refresh tokens had no absolute session ceiling.** Each rotation reset the clock to a
  fresh 7-day sliding window — a token (or one stolen) refreshed periodically would never
  actually force re-authentication, no matter how long ago the session began. Fixed:
  `RefreshToken` now tracks `sessionStartedAt`, set once at login and carried forward
  unchanged through every rotation of that session. `app.jwt.absolute-session-max-days`
  (default 30) caps the sliding window and eventually refuses to rotate at all once it
  passes, however often `/api/auth/refresh` gets called. Extracted the token-issuing logic
  itself into a shared `TokenIssuanceService` in the process — it was previously duplicated
  almost verbatim between `AuthServiceImpl` and `StaffInviteServiceImpl`, which is exactly
  the kind of duplication that lets a fix like this land in one place and not the other.
- **No throttling on OTP-sending endpoints.** `/api/auth/signup`, `/api/auth/resend-otp`, and
  `/api/auth/forgot-password` all send an email — nothing stopped email-bombing an address.
  Fixed: 3 requests per email per 10-minute window across all three. `forgotPassword`
  specifically checks the rate limit *before* looking up whether the email exists, so a 429
  looks identical either way — preserving the no-account-enumeration property that endpoint
  already had.
- **A too-short JWT secret failed obscurely.** Previously, a misconfigured `app.jwt.secret`
  under 256 bits would only surface the first time someone tried to log in, as a `WeakKeyException`
  thrown deep inside the `jjwt` library. Fixed: `JwtService` now validates the secret's length
  at startup (`@PostConstruct`) and fails immediately with a clear message telling you to
  run `openssl rand -base64 64`, rather than booting successfully and failing later.
- **Free-text and URL fields had no length limits.** `ProductRequest.description`,
  `ReviewRequest.comment`, `SellerApplicationRequest`, address fields, etc. could previously
  accept arbitrarily large payloads — a basic storage/DoS abuse vector. Fixed: `@Size` limits
  added, pinned to the actual DB column widths where a column exists (so validation now fails
  cleanly with a 400 instead of the request passing validation and then failing at the
  database with a truncation error). Also added `@URL` validation to `docUrl` and `imageUrl`
  so garbage non-URL strings are rejected up front.
- **No server-side defense against stored XSS.** This is a JSON API — the *authoritative*
  XSS defense is the frontend auto-escaping values on render (React/Vue do this by default
  for anything not explicitly rendered as raw HTML), not this backend. But as defense-in-depth,
  free text shown to *other* users — product descriptions, review comments, seller business
  names — is now run through `HtmlSanitizer` (Jsoup, strips all markup) before being stored,
  so a stored value can never contain a working `<script>` tag or event-handler attribute in
  the first place, even if a frontend ever uses `dangerouslySetInnerHTML`/`v-html` on this
  data without sanitizing it again itself.

## 6. Using Swagger to check your API

Every endpoint in the tables above is auto-discovered and shown at **`/swagger-ui.html`**
(the raw OpenAPI spec is at `/v3/api-docs`, both public) — nothing extra needed for them to
show up. Endpoints are grouped by tag so the ~70 operations are easy to scan: Auth,
Addresses, Seller Onboarding, Categories, Products, Cart, Orders, Payments, Payment
Webhooks, Reviews, My Profile, Staff Management (Admin), Staff Monitor, Buyer Onboarding,
Coupons, Health.

To test a protected endpoint directly from the UI:

1. Expand **Auth** → `POST /api/auth/login` → "Try it out" → run it with real credentials.
2. Copy the `accessToken` from the response.
3. Click the **Authorize** button (top right) → paste the token (no `Bearer ` prefix — the
   UI adds that) → Authorize → Close.
4. Every endpoint with a padlock icon now sends that token automatically when you "Try it out".

A tag whose endpoints mix public and protected access (Categories, Products, Reviews) won't
show padlocks on every operation — that's intentional (the padlock reflects what's actually
protected), but Authorize still works for the ones that need it within those tags.

## 7. Package layout note

Security-related classes all live under `config/` now (not a separate `security/` package):
`JwtService` (JWT generation/validation), `JwtFilter` (the request filter), `UserPrincipal`
(wraps `User` for Spring Security), `FetchUserDetailsFromDbService` (`UserDetailsService`
impl), `SecurityUtil` (static helper to get the current user id/email from anywhere),
`SecurityConfig`, `CustomAuthenticationEntryPoint`/`CustomAccessDeniedHandler` (JSON 401/403
responses), and `AdminBootstrapRunner`.

## 8. A security bug fixed in an earlier pass (JWT token-type check)

`JwtFilter` previously accepted **any** validly-signed JWT as a Bearer token —
including a refresh token, since refresh and access tokens are both JWTs and only differ by
an internal `type` claim the filter never checked. A refresh token obtained via
`/api/auth/login` could have been replayed directly against any API endpoint instead of
being exchanged through `/api/auth/refresh` first. Fixed: the filter now rejects any token
whose `type` claim isn't `"access"`.

## 9. What's intentionally left for you to extend

- Address verification currently only supports OTP (`VerifyMethod.OTP`). `GEOCODE` and
  `MANUAL` are modeled in the enum but not implemented — add a geocoding API call in
  `AddressServiceImpl` if you want automatic address-resolution checks.
- A real payment gateway isn't wired in — see the "Payment security" note under
  Orders & Payment in section 3.
- Shipping is flat-rate only (no zones/weight-based rates); coupons don't stack.
- `RETURNED` orders don't restock inventory (only `CANCELLED` does) — add that in
  `OrderServiceImpl` if you build out a returns flow.
- No per-seller fulfillment status in a multi-seller order — see section 11 below.

## 10. Everything from the previous "left to extend" list — now done

Product search/filter, pagination, shipping fees, a coupon system, seller edit/delete, and
payment webhook signature verification were all added in this pass:

- **Product search**: `GET /api/products?name=&categoryId=&minPrice=&maxPrice=` — see Products above.
- **Pagination**: every list endpoint that could grow unbounded (`/api/products`, `/api/orders`,
  all six `/api/staff/**` monitor endpoints, `/api/products/{id}/reviews`) now returns
  `PageResponse` with standard Spring Data paging.
- **Shipping fees**: flat fee with a free-above threshold, both configurable — see
  `ShippingServiceImpl`. `OrderResponse` now breaks out `subtotal`/`shippingFee`/
  `discountAmount`/`totalAmount` instead of one opaque number.
- **Coupons**: admin-managed, percentage or fixed, with expiry/usage-limit/minimum-order
  enforcement — see the Coupons section above.
- **Seller edit/delete**: update or delete a product/variant, plus a dedicated stock-adjustment
  endpoint — all blocked with a clear message if the variant/product already has order
  history (use delist/stock-zero instead of deleting something that's been sold).
- **Payment webhook signature**: `/api/webhooks/payment` is HMAC-verified instead of open to
  any authenticated user — and the old unrestricted confirm endpoint is now ADMIN-only.
  **Still worth knowing**: the signing scheme is generic/custom, not any specific real
  gateway's actual format — see the warning in `PaymentWebhookController`.

What's still genuinely not here: a specific real payment gateway integration (Paystack/
Flutterwave/etc. — the webhook plumbing is ready, but their exact request/response shapes
and signature schemes aren't wired in), shipping zones (currently flat-rate only, not
per-state/per-distance), and coupon stacking (only one coupon per order).

## 11. Matching a Jumia-style frontend's actual flow

No frontend code was shared to check against directly — what follows is the backend audited
against the *standard* Jumia-style buyer/seller journey, flagging and closing the gaps that
would trip up a typical frontend built against that flow. If your actual frontend expects
something different from what's below, tell me what and I'll align the backend to it.

**Closed in this pass — these were real gaps:**
- **No product ratings anywhere.** A product listing page needs to show a star rating and
  review count on every card, not just the detail page — fetching every review for every
  product in a listing just to compute that isn't realistic. `ProductResponse` now carries
  `averageRating` (null if no reviews — show "no ratings yet", not a 0-star rating) and
  `reviewCount`, computed with one aggregate query (`ReviewRepository.findAverageRatingByProductId`),
  not by loading every review.
- **Sellers had zero visibility into their own orders.** A seller dashboard's single most
  basic requirement — "what have I sold, what do I need to ship" — had no backing endpoint
  at all. Added `GET /api/seller/orders` (see Orders & Payment above).
- **No wishlist.** The heart-icon "save for later" feature common to this style of storefront
  didn't exist. Added (see Wishlist above).

**Buyer flow, endpoint-by-endpoint**: browse (`/api/products` search+filter) → product detail
(`/api/products/{id}`, now with images, variants, and rating) → reviews (`/api/products/{id}/reviews`)
→ add to cart → cart → addresses (instant, no verification) → coupon preview → checkout →
order confirmation → order tracking (`/api/orders`) → cancel if not yet shipped. This maps
cleanly to every screen a Jumia-style buyer flow needs.

**Seller flow**: apply → wait for admin approval → create product (draft) → add variants +
images → publish → manage stock → **see incoming orders** (now possible) → (no independent
per-item fulfillment status yet — see the note under Orders & Payment above).

**Known, deliberate gaps in the flow** (not bugs, just not built):
- No per-seller order fulfillment status in a multi-vendor cart (one `OrderStatus` per whole
  order, not per seller's items within it).
- No notifications system (order status change, back-in-stock, price drop) — a real
  storefront typically pushes these; nothing here generates them.
- No "recently viewed" or recommendation endpoints.
- No multi-image reordering endpoint beyond `sortOrder` set at upload time (no bulk reorder call).

## 12. Authentication, authorization & injection audit

A direct audit against a specific checklist, rather than general advice — what follows is
what was actually checked in this codebase, not a generic security primer.

**SQL injection — checked, clean.** Every query in the project is either a Spring Data
derived method (auto-parameterized) or a JPQL `@Query` using named parameters (`:productId`,
bound via `@Param`). There is no raw string concatenation building a query anywhere, and no
native/`createNativeQuery` usage at all. Nothing to fix here.

**Broken Object Level Authorization (BOLA/IDOR) — checked every ID-taking endpoint.** Every
user-owned resource verifies ownership in the service layer before acting, not just at the
route level:
- Addresses, cart items, orders (get/cancel), payments (get), and every seller product/variant/
  image/stock endpoint all check `resource.getUser()` (or `.getSeller().getUser()`) against the
  calling user's id, throwing `UnauthorizedException` on a mismatch — `getOwnedAddress`,
  `getOwnedItem`, `getOwnedProduct`, `getOwnedVariant`, and the ownership checks inline in
  `OrderServiceImpl`/`PaymentServiceImpl` all follow this same pattern.
- Endpoints that take an arbitrary ID with **no** ownership check (category delete, coupon
  management, seller-application decisions, staff permission grants, order status updates,
  payment confirm) are all role-gated to ADMIN specifically *because* the whole point of those
  endpoints is to act on resources that aren't the caller's own — that's the intended behavior
  for an admin, not an authorization gap.
- The two public, tokenized endpoints (`/api/staff-invites/{token}/...`) use an unguessable
  UUID, not a sequential ID, so there's no enumeration path even without a login.

**Row-level security (RLS) — MySQL has no native RLS, so this means: is per-row access
control actually enforced everywhere it should be, in code?** Checked every "list my own
X" endpoint specifically (`GET /api/orders`, `/api/cart`, `/api/addresses`, `/api/wishlist`,
`/api/seller/products/mine`, `/api/seller/orders`) — every one of them filters by the calling
user's id at the repository level (`findByUserId`, `findBySellerId`, etc.), never `findAll()`.
The only places that *do* call `findAll()`/unfiltered queries are the `/api/staff/**` monitor
endpoints and `/api/admin/**` management endpoints — both intentionally broad-visibility,
gated by role (and, for staff, by the specific `PermissionScope` granted — see
`StaffService.requirePermission`), not an oversight.

**Authentication — JWT, stateless, horizontally-scalable by design** (no server-side session
to replicate). Access tokens are short-lived (15 min default) and the filter checks the
token's `type` claim so a refresh token can't be replayed as one (see section 8's earlier
fix). Passwords are BCrypt-hashed, never stored or logged in plaintext. Refresh tokens are
stored as a SHA-256 hash, not the raw token — a stolen database dump doesn't hand over usable
tokens. Section 5 above covers the two gaps found and fixed this pass (credential-stuffing
IP lockout, absolute session ceiling).

**Authorization model**: role-based (`BUYER`/`SELLER`/`STAFF`/`ADMIN`) at the route level via
`SecurityConfig`, layered with resource-ownership checks at the service level (the BOLA audit
above) and fine-grained permission scopes for `STAFF` specifically (`AdminPermission` /
`StaffService.requirePermission`). `ADMIN` always passes every scope check, by design.

## 13. Scaling notes

What's already fine for scaling, and what isn't:

- **Stateless auth** — no server-side session, so any number of app instances can serve any
  request; nothing needs sticky sessions.
- **The N+1 query fix in section 4** was the single biggest scaling-relevant change in this
  pass — product listing was the highest-traffic read path in the whole API and was also the
  most expensive per-request.
- **Use the `redis` Spring profile for multi-instance deployments.** It shares category and
  product-detail caches, invalidations, and login/OTP rate limits across instances. The default
  `dev` profile stays on Caffeine and needs no Redis server.
- **Database connection pooling** uses Spring Boot's HikariCP defaults (unconfigured) — fine
  to start, but worth tuning explicitly (`spring.datasource.hikari.maximum-pool-size`, etc.)
  once you know your actual concurrent load, rather than relying on invisible defaults.
- **"Open Session In View" (OSIV) is still on** — Spring Boot's default, not something this
  project explicitly disabled. It keeps a Hibernate session (and the DB connection backing it)
  open for an entire HTTP request, not just the duration of a query — a known scaling
  anti-pattern under load, since a slow unrelated step in the same request (an external email
  send, say) holds a pooled DB connection the whole time regardless. This codebase relies on
  it implicitly in a lot of places (any lazy association accessed outside an explicit
  `@Transactional`). Disabling it properly (`spring.jpa.open-in-view: false`) would mean
  auditing and adding explicit transaction boundaries everywhere that currently depends on
  it — a larger, separate change, flagged honestly here rather than silently left alone.

## 14. Deployment pipeline

There was **no pipeline at all** before this pass — no `Dockerfile`, no CI, no automated
anything. Added:

- **`Dockerfile`** — multi-stage (Maven build stage, slim JRE run stage), runs as a non-root
  user, activates the `prod` profile by default.
- **`docker-compose.yml`** — one command (`docker compose up --build`) runs the full stack
  (app + MySQL) locally against the built image, using throwaway local-only secrets.
- **`.github/workflows/ci.yml`** — on every push/PR to `main`: builds and runs the test suite
  against a *real* MySQL service container (not an in-memory substitute — this schema's
  `ENUM` columns and MySQL-specific migrations wouldn't translate faithfully to one). On an
  actual merge to `main`, a second job builds and pushes a Docker image to GitHub Container
  Registry using the repo's automatic `GITHUB_TOKEN` — no extra registry secret to configure.

**Also added — there were zero tests anywhere in this project before this pass.** Worth being
upfront about that rather than letting a green CI checkmark imply more than it should.
`MarketplaceApplicationTests` is a deliberately minimal smoke test: it verifies the full
Spring context wires up and all 7 Flyway migrations apply cleanly against a real MySQL
instance. It does **not** verify any business logic, authorization rule, or endpoint
behavior. The next two layers worth building out, in priority order: service-layer unit
tests with mocked repositories (cheap, fast, and would have caught several of the bugs fixed
across this conversation before they shipped), then `MockMvc`-based controller tests for the
authorization rules specifically (the BOLA audit in section 12 was done by reading the code —
tests that actually assert a 401 happens would catch a future regression that a manual read
wouldn't).
