# Whole-project integration review

The application is a Java 11 Swing project using Clean Architecture boundaries.
The acceptance criteria are the fifteen use cases in the README, including their
failure flows. The course/design mapping is in [Ishaan's implementation notes](ishaan-use-cases.md).

## Findings and changes

| Observed problem | Resulting behaviour |
| --- | --- |
| The team's live database originally lacked `users.availability` and a users UPDATE policy. | The upgrade adds JSONB availability and allows updates to that column only. Password, email and username updates remain denied to the app role. |
| Event creation used separate event and attendance writes. | One transaction creates both. A failed attendance insert leaves no orphan event. |
| Joining or leaving rewrote a stale full attendee set; editing also rewrote attendees. | Attendance operations change one user only. Edits change details only. Concurrent joins and stale edits preserve the current attendees. |
| Cancellation could use an old attendee snapshot. | The transaction locks the event and returns its current attendees before deleting it, confirming the actual cancelled event. |
| Calendar departure must remove attendance and cancel authored events together. | A single transaction removes membership and associated event participation, deleting the calendar when its final member leaves. |
| My Calendar uses a synthetic calendar ID, so its events failed shared-calendar membership lookup. | Personal-calendar event viewing checks actual attendance and opens the event. Unattended IDs are rejected. |
| Leaving a calendar reset the screen without loading remaining personal events. | The production presenter reloads My Calendar after a successful departure. |
| Demo people used the same positive IDs as newly registered accounts. | Demo IDs are negative; real accounts keep their identity and never inherit sample events. |
| Sign-up's initial account lookups could throw outside its failure handler. | Lookup outages produce a retryable failure without creating an account. Malformed or missing stored account IDs also fail explicitly. |
| The fresh schema omitted the calendar departure function. | The complete schema includes departure and event functions, and CI also applies the incremental upgrades. |
| English AM/PM input depended on the machine's default locale. | Calendar time parsing explicitly uses English. Supabase calls also have a bounded 15-second timeout. |
| An event reload failure closed only its model, leaving the modal dialog visible. | The presenter publishes the closed state and the dialog disposes its window, so stale event details cannot remain open after a failed reload. |

## Scope

The MVP now consists of UC1–UC15. Ishaan owns UC4 and UC15. Email delivery,
notification hooks, status UI, failure logs, tests, and configuration have been
removed. Event editing, cancellation, attendance, and signup email validation
remain independent of an email provider. No sender domain or email key is needed.

## Verification

The [Java verification workflow](../.github/workflows/java.yml) validates the
entire PR against main, not just the availability packages:

- Java 11 `mvn --batch-mode clean verify` runs the full unit/adapter/Swing suite,
  builds a runnable shaded JAR, and checks style.
- A separate job runs **3 integration tests** against disposable PostgreSQL 17
  and PostgREST containers through the real Java HTTP client and production
  adapters. All requests use the application's `anon` database role.
- The multi-account journey exercises signup, login, logout, availability,
  calendar create/join/view/leave, event create/view/edit/delete/join/leave,
  personal events, and filtering: all fifteen MVP use cases.
- Further journeys check three concurrent joins followed by a stale edit,
  rejection of an outsider, confirmed cancellations, transactional rollback on
  a deliberately rejected attendance insert, and denied password updates.
- CI installs both the complete schema and the incremental upgrades before
  running these journeys, checking that repeated function definitions work.
- The same database job runs `DesktopJourneyIT` under Xvfb with real Swing
  windows and `java.awt.Robot` mouse/keyboard input. Two accounts use signup,
  login/logout, calendar creation/joining/leaving, availability save/cancel and
  reload, filtering, event creation/viewing/editing/cancellation/deletion,
  attendance, and My Calendar. Application controllers and storage adapters are
  composed by the production builder. A loopback proxy only translates the
  normal Supabase `/rest/v1` prefix to the disposable PostgREST service.
- The `desktop-journey` workflow artifact contains screenshots and test reports,
  including the last visible state if the desktop journey fails. This is an
  automated desktop walkthrough, not a claim of manual testing on every OS.

The PR's checks provide the authoritative result for each commit:
[PR #33](https://github.com/EeericNothing/207-team-project/pull/33/checks).

`ProjectJourneyIT` requires an explicit `overlap.integration.url` and refuses
non-localhost hosts. `db/test_fixture.sql` deliberately rejects one fixture user
and belongs only in a disposable database. Never install it in the team project.
The default Maven test suite excludes `*IT`; CI invokes this class separately.

## Database setup

The team project is **Calendar** (`bpijkdqslxrkrvnqhujt`), in **Calender App**.
Its API URL is `https://bpijkdqslxrkrvnqhujt.supabase.co`.
Use the project's publishable/anon key in the ignored local configuration;
never use a service-role key in the desktop application.

For an existing team database, apply these scripts in order in the SQL editor:

1. [availability.sql](../db/availability.sql)
2. [leave_shared_calendar.sql](../db/leave_shared_calendar.sql)
3. [event_operations.sql](../db/event_operations.sql)

These upgrades preserve existing account, calendar and event records. The
availability migration revokes table-wide users UPDATE permission and grants
UPDATE on availability only. Event functions run with the caller's permissions.
Calendar departure retains the existing function's security-definer behaviour.

For a new empty database, [schema.sql](../db/schema.sql) includes the full schema.
It is not a reset script and should not be used to upgrade an existing project;
policy creation deliberately fails when those policies already exist.
The fresh schema also enforces case-insensitive email uniqueness. An existing
project needs a separate duplicate-email audit before adding that index.

The three existing-database upgrades were applied together in one transaction
to the team project on December 8, 2026. Post-upgrade checks confirmed the installed
new helpers/event functions use caller permissions, availability updates work
for both app roles, and anon password/email updates remain denied.

A live transaction using the `anon` role created two temporary accounts and
exercised availability saving, calendar creation/joining, event creation,
attendance changes, editing, current cancellation snapshots, and calendar
departure. All checks passed; the transaction was rolled back. The original
**12 accounts and 4 events** remained. No real user records were edited, no
fixture records persisted, and no emails were sent. An unused compatibility
snapshot function from the earlier upgrade remains
in the live database; it sends no messages and the app no longer calls it.
Identity sequences may advance during a rolled-back verification, which does
not affect existing IDs.

## Remaining operating limits

The team's prototype uses its own account IDs and plaintext password adapter,
with shared anonymous database access. Membership checks enforce the app's flows,
but do not authenticate a hostile REST caller. This is the existing course-project
security model, not a production-ready account system. Moving to Supabase Auth
and identity-based RLS requires coordinated changes across signup, login and data access.

Network work currently runs synchronously in the Swing flows; slow calls can
pause the UI until the configured timeout. A network timeout after the server
commits cannot prove that no write occurred; refresh before retrying an uncertain
mutation. The local sandbox cannot reach Supabase or bind a loopback HTTP server,
so current end-to-end verification uses disposable CI services. The live
database checks above were completed separately before this scope change.

GitHub requires two approving reviews from collaborators with write access before
merging. Eric (`EeericNothing`) and Shawn (`staryshift`) have review requests on
[PR #33](https://github.com/EeericNothing/207-team-project/pull/33).
