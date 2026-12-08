# Availability and event notifications

The README assigns Ishaan **UC4, UC15 and UC16**. This replacement is based on
the current team implementation and the success, alternate and failure flows
written in that README. It replaces the earlier implementations while keeping
their boundary contracts compatible with the team's calendar and event code.

## Course context and design

The course progresses from Java object models, encapsulation, interfaces,
inheritance and polymorphism through collections, Swing, API/file access,
specifications, SOLID, layered architectures, patterns and refactoring. Git,
JUnit, Checkstyle and clear documentation support the work throughout.
The implementation applies those topics as follows:

| Course topic | Application here |
| --- | --- |
| Specifications and scenario walkthroughs | The README's observable success and failure flows are the acceptance criteria below. |
| Encapsulation and collections | Free intervals are canonicalized; requests, results and drafts copy mutable collections and arrays. |
| SOLID and Clean Architecture | Interactors depend on use-case-owned input/output/data interfaces; no Swing, HTTP or JSON in the core. |
| Entities | `AvailabilityIntervals` defines half-open interval union and period replacement without knowing persistence or the UI. |
| Controllers, presenters and view models | Controllers construct requests; presenters translate results; views observe presentation state. |
| Swing and Observer | The editor keeps its unsaved draft; calendar and notification feedback follow model changes. |
| API and file adapters | The same boundaries support local JSON and Supabase JSONB. Resend and the failure log implement outbound boundaries. |
| Dependency injection and integration | `AppBuilder` supplies the actual notifier to edit, delete and owner-leave interactors. |
| Testing and refactoring | Preserve existing contracts, run regressions, test interval boundaries and failure isolation, and verify the Java 11 build. |
| Git collaboration | Publish the replacement on a new branch and PR; preserve shared history and the two-review merge rule. |

Course references: [roadmap](https://github.com/kelkarI/207-course-notes/blob/main/developer-roles.md),
[specifications](https://github.com/kelkarI/207-course-notes/blob/main/08-program-specification.md),
[SOLID](https://github.com/kelkarI/207-course-notes/blob/main/09-design-principles.md),
[Clean Architecture](https://github.com/kelkarI/207-course-notes/blob/main/11-clean-architecture.md),
[Swing](https://github.com/kelkarI/207-course-notes/blob/main/04-GUIs-with-swing.md),
[Git workflow](https://github.com/kelkarI/207-course-notes/blob/main/00-introduction-to-git.md).
These are the available course notes; private Quercus marking instructions are
not included in the repository.

## Acceptance criteria

| Use case | Behaviour and verification |
| --- | --- |
| UC4 load | Load the logged-in user's saved free time and attended-event markers for a chosen seven-day period. Failed loads disable editing and saving until a successful reload. |
| UC4 edit | Click to toggle or drag a rectangular range of half-hour cells. The entire range is painted free/busy consistently, repeated free cells are not duplicated, and dragging outside the grid clamps to its edges. |
| UC4 event warnings | Selecting or clearing an occupied slot asks to keep or undo the gesture. Undo restores the whole gesture. Saving rechecks conflicts; events themselves never change. |
| UC4 save | Replace only the shown period, splitting intervals at both boundaries and preserving free time elsewhere. Merge adjacent and overlapping free intervals. |
| UC4 cancel/failure | Cancel restores the loaded snapshot without a write. A failed save retains the draft and the saved schedule, allowing retry. Logout clears the draft and markers. |
| UC15 membership | Require the viewer to belong to the calendar and reject selected IDs outside its membership before reading their schedules. |
| UC15 filters | Null selection means all members; an empty selection means nobody. Show per-cell free counts and names; each member contributes once. An additional option shows only cells where everyone selected is free. |
| UC15 occupancy | Subtract attended events across all calendars, including partial-cell overlaps. Two adjacent free fragments can jointly cover a cell. |
| UC15 refresh | Recompute on week navigation, event/calendar refresh and returning from the availability editor. Clear the overlay on calendar changes or read failures. Filtering never writes data. |
| UC16 changed details | After a confirmed edit, send a separate plain-text email to each attendee except the actor. Repeated confirmed edits each produce notifications. |
| UC16 cancellation | Snapshot attendees before deletion. Explicit deletion, the owner leaving an event, and leaving a calendar with authored events notify the remaining attendees after storage confirms deletion. An ordinary attendee leaving sends no cancellation. |
| UC16 failures | A missing email, failed lookup or rejected/unreachable email service records a failure for that attendee and continues with others. Notification failure cannot undo a saved edit or cancellation. If the failure log also fails, show that outcome in the calendar's separate notification status line. |

## Run and configure

Build with Java 11 or newer:

```sh
mvn clean verify
java -jar target/TeamProject-1.0-SNAPSHOT.jar
```

On the calendar, choose **Edit availability**, edit cells and press **Save**.
**Cancel changes** restores the loaded values. **Reload** retries a failed read.
On a shared calendar, **Filter** chooses people and the everyone-free option;
**Clear availability filter** removes the overlay.

Without Supabase configuration, availability is saved in
`data/availability.json`, keyed by username so temporary demo IDs do not attach
a saved schedule to a different name after restart. Demo accounts and events
remain in memory, as in the rest of the application.

For Supabase, follow the [database upgrade instructions](integration-review.md#database-setup).
The availability migration adds `users.availability` and permits updates only to that column. The adapter requests only that column
and patches only that column. Malformed stored JSON produces an error rather
than being interpreted as an empty schedule. Repository scripts are not applied automatically to a live database.

Set `email.resend.key` and `email.from` in the ignored
`config.properties` to use a verified Resend sender. The API adapter uses a
15-second call timeout and requires a successful response with a message ID.
It sends one recipient per request. Acceptance by the API is not an inbox
delivery guarantee. See [Resend's send-email contract](https://resend.com/docs/api-reference/emails/send-email).

Missing credentials and other delivery failures are appended and flushed to
`data/notification-failures.jsonl`, one record per attendee, with event ID,
change type, actor ID, attendee ID, time and reason. Event changes remain saved.
The calendar reports failed notifications separately from calendar/filter status.

## Verification

The tests cover interval boundary/property checks, malformed local/Supabase
data, preservation of other users, real grid mouse gestures on the Swing event
thread, draft retention/retry, failed navigation, filter refresh, HTTP payloads
and acknowledgements without sending email, post-write notification semantics,
and the production AppBuilder action wiring.

The Java verification workflow runs the full suite on GitHub. In a sandbox that
forbids opening local sockets, the three existing `SupabaseClientTest` tests
cannot start their loopback HTTP server. For that environment only:

```sh
mvn '-Dtest=*Test,!SupabaseClientTest' clean verify
```

This exclusion is not in the project's build or CI configuration. The separate
`database-integration` job explicitly runs `ProjectJourneyIT` through PostgREST
and PostgreSQL using the app's `anon` role. It checks all sixteen use cases,
concurrent joins, stale edits, rollback and column permissions. Its safety check
permits localhost only. Email transport tests use interceptors; real inbox
delivery requires the team's configured sender and is not claimed by these tests.
