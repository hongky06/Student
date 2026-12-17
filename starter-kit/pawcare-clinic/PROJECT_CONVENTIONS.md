# PawCare Project Conventions

- Language: Java 17, Spring Boot 3, JPA, MySQL 8, React 18/Vite.
- Public API responses use JSON. Errors use `{ "error": "..." }` with 400 for invalid input, 404 for missing data, and 409 for status/rule violations.
- All new source names, database names, and variables are in English.
- TODAY comes only from `PAWCARE_TODAY` and is never hard-coded into business decisions.
- Kennel prices: SMALL = 200000 VND/night; LARGE = 250000 VND/night.
- Dates use strict `YYYY-MM-DD` parsing and must be real calendar dates.
- Capacity counts only `BOOKED` stays for the exact date and exact kennel type, with a maximum of 4 each.
- Integer money values are in VND. Percentage fees/discounts use round-to-nearest-VND behavior.
- Status transitions: `CANCELLED` and `COMPLETED` are terminal for BOOKED-only operations.
- Reschedule history is append-only in `reschedule_logs`; cancelled or completed stays are not deleted.
- Do not commit `.env`, build directories, Gradle cache, or `node_modules`.

Verification conventions:
- Reset data only with `database/init.sql` while the backend is stopped.
- Run backend with `./gradlew bootRun`; run frontend with `npm run dev`.
- Verify API responses with `curl` and verify UI plus browser console before a commit.
