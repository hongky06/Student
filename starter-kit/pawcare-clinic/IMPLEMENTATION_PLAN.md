# PawCare Implementation Plan

1. **Prepare and verify the baseline**
   - Check starter-kit code and sample diff.
   - Verify database reset and backend health.
   - Check: `GET /api/health` reports TODAY and existing list/create APIs work.

2. **Implement filtering and cancellation**
   - Update service/controller for name/status filters and cancellation.
   - Check: sample name `" milo "`, unknown status 400, cancel/cancelled/not-found cases.

3. **Implement rescheduling and history**
   - Add RescheduleLog entity/repository/table and service/controller endpoints.
   - Check: 0/15/30 percent fees, passed date, capacity, 2-limit, and history persistence.

4. **Implement completion and daily report**
   - Add complete/report endpoints and money calculations.
   - Check: PAW10, no code, invalid code, 1-night code, future stay, and daily totals.

5. **Wire React and verify end-to-end**
   - Add name filter, action buttons, history panel, and report panel.
   - Check: reload retention, console/build, and unchanged existing create/filter behavior.

6. **Review agent diff and finalize evidence**
   - Record exactly three sample-agent.diff defects.
   - Run required API/UI evidence and capture git/build/status output.
