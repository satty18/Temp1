# Insurance Premium Installment Service

A production-grade Spring Boot backend API that splits insurance premiums into monthly payment plans.

## Business Rules Implemented

- **Per-category processing charges** — HEALTH 5.5%, AUTO 6.5%, LIFE 4%, TRAVEL 7%, MARINE 9%, AVIATION 10%
- **Promotional campaigns** — discount a percentage off the processing fee; validated for existence, active flag, and date window (expired / not-yet-valid rejected with 422)
- **High-risk minimum upfront** — MARINE requires 25% upfront, AVIATION 30%; upfront deducted before splitting
- **Equal installments with exact totals** — remainder cents from rounding are distributed one cent at a time to the earliest installments; a runtime invariant guarantees `sum(installments) + upfront == totalPayable`
- **Calendar-month scheduling** — due dates anchored on the start date's day-of-month, clamped to the last valid day for short months (Jan 31 → Feb 28/29; Feb 29 leap anchor handled)

## Edge Cases Covered

Invalid premium values (400/422) · expired or future promo codes (422) · leap years · February clamping · max 12 installments · past/far-future start dates · duplicate active plan per policy (422) · unknown plan id (404)

## API

| Method | Path | Description |
|---|---|---|
| POST | `/api/v1/plans` | Create a repayment plan |
| GET | `/api/v1/plans/{id}` | Plan with full payment schedule |
| GET | `/api/v1/plans/{id}/schedule` | Payment schedule |
| GET | `/api/v1/plans/{id}/summary` | Contract-style summary paragraph |

### Example

```bash
curl -X POST http://localhost:8080/api/v1/plans \
  -H "Content-Type: application/json" \
  -d '{
    "policyNumber": "POL-1001",
    "category": "AVIATION",
    "premiumAmount": 1200.00,
    "installmentCount": 6,
    "startDate": "2026-09-01",
    "promoCode": "WELCOME10"
  }'
```

Seeded promo codes (H2 in-memory, recreated on startup):
- `WELCOME10` — 10% off processing fee (valid)
- `RAMADAN25` — 25% (expired)
- `NEWYEAR50` — 50% (not yet valid)

## Run

```bash
mvn spring-boot:run        # app on :8080, H2 console at /h2-console
mvn clean verify           # 29 tests (unit + MockMvc integration)
```

## Architecture

Layered: `controller` → `service` → `repository`, with immutable Java-record DTOs, `@RestControllerAdvice` global exception handling, `BigDecimal` everywhere for money, constructor injection, and all money/date math isolated in the side-effect-free `InstallmentCalculator` for exhaustive unit testing.
