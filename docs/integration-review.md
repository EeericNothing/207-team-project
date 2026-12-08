# Whole-project integration review

The application is a Java 11 Swing project using Clean Architecture boundaries.
The acceptance criteria are the sixteen use cases in the README, including their
failure flows. The course/design mapping is in [Ishaan's implementation notes](ishaan-use-cases.md).

## Findings and changes

| Observed problem | Resulting behaviour |
| --- | --- |
| The team's live database lacks `users.availability` and a users UPDATE policy. | The upgrade adds JSONB availability and allows updates to that column only. Password, email and username updates remain denied to the app role. |
| Event creation used separate event and attendance writes. | One transaction creates both. A failed attendance insert leaves no orphan event. |
| Joining or leaving rewrote a stale full attendee set; editing also rewrote attendees. | Attendance operations change one user only. Edits change details only. Concurrent joins and stale edits preserve the current attendees. |
| Cancellation could use an old attendee snapshot. | The transaction locks the event and returns its current attendees before deleting it, for post-write notifications. |
| Leaving a calendar silently cancelled authored events. | The transaction returns cancelled events and their attendees; the interactor sends cancellation notifications after the departure succeeds. |
| My Calendar uses a synthetic calendar ID, so its events failed shared-calendar membership lookup. | Personal-calendar event viewing checks actual attendance and opens the event. Unattended IDs are rejected. |
| Leaving a calendar reset the screen without loading remaining personal events. | The production presenter reloads My Calendar after a successful departure. |
| Demo people used the same positive IDs as newly registered accounts. | Demo IDs are negative; real accounts keep their identity and never inherit sample events. |
| Sign-up's initial account lookups could throw outside its failure handler. | Lookup outages produce a retryable failure without creating an account. Malformed or missing stored account IDs also fail explicitly. |
| The fresh schema omitted the calendar departure function. | The complete schema includes departure and event functions, and CI also applies the incremental upgrades. |
| English AM/PM input depended on the machine's default locale. | Calendar time parsing explicitly uses English. Supabase calls also have a bounded 15-second timeout. |

## Verification

[GitHub Actions run](https://github.com/EeericNothing/207-team-project/actions/runs/48144935441)
verifies the cumulative change against main:

- Full Java 11 `mvn --batch-mode clean verify`: **335 tests**, no failures,
  errors or skipped tests; runnable shaded JAR; zero Checkstyle violations.
- Separate real-database job: **3 integration tests**, no failures, errors or
  skipped tests. PostgreSQL 17 and PostgREST run in disposable CI containers.
  All requests use the application's `anon` database role, through the real
  Java HTTP client and production adapters.
- The multi-account journey exercises signup, login, logout, availability,
  calendar create/join/view/leave, event create/view/edit/delete/join/leave,
  personal events, filtering, and notifications to a recording sender.
- Additional journeys verify three concurrent joins followed by a stale edit,
  rejection of an outsider, current cancellation recipients, transactional
  rollback on a deliberately failed attendance insert, and denied password updates.
- The complete schema and all incremental upgrades are installed in CI, including
  repeated function definitions, before any journey runs.

`ProjectJourneyIT` requires an explicit `overlap.integration.url` and refuses
non-localhost hosts. `db/test_fixture.sql` deliberately rejects one fixture user
and belongs only in a disposable database. Never install it in the team project.
The default Maven test suite excludes `*IT`; CI invokes this class separately.

Email HTTP acknowledgement and error handling are tested without sending real
messages. Recording email during the database journey verifies recipients and
post-write timing, not delivery to an inbox.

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
to the team project on December 8, 2026. Post-upgrade checks confirmed all seven
new helpers/event functions use caller permissions, availability updates work
for both app roles, and anon password/email updates remain denied.

A live transaction using the `anon` role created two temporary accounts and
exercised availability saving, calendar creation/joining, event creation,
attendance changes, editing, current cancellation snapshots, and calendar
departure. All checks passed; the transaction was rolled back. The original
**12 accounts and 4 events** remained. No real user records were edited, no
fixture records persisted, and no emails were sent. Identity sequences may
advance during a rolled-back verification, which does not affect existing IDs.

## Email configuration status

A sending-only Resend API key is stored in the ignored local `config.properties`,
with file permissions `0600`. No secret is committed to the repository.
The sender is currently `Overlap <onboarding@resend.dev>`.

The connected Resend service accepted a simulated message to `delivered@resend.dev`
and subsequently reported it delivered. This checks the provider connection;
it is not evidence of delivery to a person's inbox or of a desktop-originated
live HTTP request. The Java transport's request and failure contracts are covered
by the test suite.

The included `resend.dev` sender is test-only. Resend permits real delivery from
it only to the email address associated with the Resend account. Sending event
notifications to other attendees requires verifying a domain the team controls
and changing `email.from` to an address on that domain. See the
[official sender-domain restriction](https://resend.com/docs/knowledge-base/403-error-resend-dev-domain).
No domain is currently verified in the connected account; no domain was purchased.
Verifying an existing domain fits the account's free plan, but its name and DNS
access must be available before the records can be configured.

## Remaining operating limits

The team's prototype uses its own account IDs and plaintext password adapter,
with shared anonymous database access. Membership checks enforce the app's flows,
but do not authenticate a hostile REST caller. This is the existing course-project
security model, not a production-ready account system. Moving to Supabase Auth
and identity-based RLS requires coordinated changes across signup, login and data access.

Real notifications require a verified Resend sender, `email.resend.key` and
`email.from`. Delivery failures are shown and recorded without undoing saved
event changes. Network work currently runs synchronously in the Swing flows;
slow calls can pause the UI until the configured timeout. Notifications have no
durable retry queue. A network timeout after the server commits also cannot
prove that no write occurred; refresh before retrying an uncertain mutation.

GitHub requires two approving reviews from collaborators with write access before
merging. Eric (`EeericNothing`) and Shawn (`staryshift`) have review requests on
[PR #33](https://github.com/EeericNothing/207-team-project/pull/33).
