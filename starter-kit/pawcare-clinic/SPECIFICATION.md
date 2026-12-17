# PawCare Feature Specification

## Scope

This specification covers name/status filtering, cancelling stays, rescheduling with fee and history, completion with PAW10, and the daily report.

## 4.1 Filtering and cancellation

- `status` accepts only `BOOKED`, `CANCELLED`, or `COMPLETED`; unknown values return 400.
- `petName` is trimmed and matched case-insensitively by substring.
- Both filters compose.
- Cancellation exists only for `BOOKED`; missing stays return 404 and other statuses return 409.

## 4.2 Rescheduling

- Only `BOOKED` stays can be rescheduled.
- `newDate` is required, strict `YYYY-MM-DD`, real, different from the current date, and not before TODAY.
- Maximum reschedule count is 2.
- Capacity is checked independently for SMALL and LARGE.
- Fee uses notice before the old check-in date:
  - 3+ days: 0
  - 1-2 days: 15% of totalPrice
  - 0 days: 30% of totalPrice
  - negative: 409
- A successful reschedule updates the stay and appends a history row.

## 4.3 Completion and report

- Only `BOOKED` stays that have reached check-in can complete.
- Empty loyalty code gives discount 0. `PAW10` requires at least 2 nights and gives 10% of totalPrice capped at 100000 VND.
- Invalid codes and PAW10 on 1-night stays return 400.
- `finalAmount = totalPrice + totalFee - discount`.
- Completed stays store completedDate = TODAY.
- Daily report requires a real `YYYY-MM-DD` date.
- Capacity reports BOOKED count and remaining slots for each kennel type.
- Revenue reports completed count and totals for totalPrice, totalFee, discount, and finalAmount by completedDate.

## Out of scope

- Authentication and authorization
- Owner accounts or payment integration
- Editing already completed/cancelled data
- Night-by-night overlapping-stay capacity
