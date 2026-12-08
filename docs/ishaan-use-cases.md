# Availability editing and filtering

Ishaan's revised MVP responsibilities are **UC4: Set Up Own Availability** and
**UC15: Filter Calendars to See User Availability**. Both are implemented in the
production application, with local and shared-database adapters. The README is
the acceptance contract. Email notifications and their configuration are removed
from the MVP; signup still records an account email address.

## Course and architecture

The available course materials emphasize focused user goals, explicit failure
flows, Clean Architecture, SOLID, Swing/Observer, persistence, testing, and Git
collaboration. No three-use-case minimum per student was found in those materials;
the team's existing MVP also assigns two use cases to Rocky. This mapping does
not substitute for any private course marking instructions.

| Concern | Implementation |
| --- | --- |
| UC4 input and output | `SetAvailabilityController` → `SetAvailabilityInputBoundary` / interactor → output boundary → presenter / view model → editor. |
| UC15 input and output | `FilterAvailabilityController` → input boundary / interactor → output boundary → presenter / view model → calendar overlay. |
| Entity rules | `AvailabilityIntervals` merges and subtracts half-open intervals; `AvailabilitySlotGrid` converts week cells without losing time outside the edited week. |
| Persistence ports | Use cases depend on interfaces. File JSON and Supabase JSONB adapters implement those interfaces; failures become `DataAccessException`. Local identity lookup has its own availability port. |
| Swing / Observer | The editor retains its draft after a failed save. Grid gestures support keep/undo. View-model changes refresh the calendar and filter; logout clears session state. |
| Dependency direction | Framework, HTTP, and file details remain in adapters. Interactors do not depend on Swing or concrete storage. `AppBuilder` composes the production graph. |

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

## Run and configure

```sh
mvn clean verify
java -jar target/TeamProject-1.0-SNAPSHOT.jar
```

Use Java 11 or newer. On the calendar, choose **Edit availability**, edit cells,
then **Save**. **Cancel changes** restores the loaded values. **Reload** retries
a failed read. On a shared calendar, **Filter** chooses members and the
everyone-free option; **Clear availability filter** removes the overlay.

Without Supabase configuration, availability is saved in
`data/availability.json`, keyed by username so temporary IDs do not attach a saved
schedule to a different account after restart. Demo accounts and events remain
in memory. Use Supabase for persistent shared accounts and cross-machine data.

For Supabase, follow the [database setup instructions](integration-review.md#database-setup).
Only `supabase.url` and `supabase.key` are needed in the ignored
`config.properties`. The availability adapter reads and patches only the
availability column. Malformed stored JSON produces an error, rather than an
empty schedule. SQL scripts are not applied automatically to a live database.

## Verification

Tests cover interval boundaries and randomized properties, malformed local and
Supabase data, other users and periods remaining unchanged, grid mouse gestures
on the Swing event thread, draft retention and retry, navigation failures, and
filter refresh. Production event callbacks are also exercised without any email
dependency.

GitHub Actions runs the full Java 11 suite and packages the runnable JAR. Its
separate `database-integration` job runs all fifteen use cases through the real
Java HTTP client, PostgREST, and PostgreSQL using the application's `anon` role.
Additional journeys check concurrent joins, stale edits, rollback, and column
permissions. `ProjectJourneyIT` refuses non-localhost servers.

`DesktopJourneyIT` additionally operates the real windows with mouse and keyboard
input against that disposable database. It exercises availability save/cancel,
reopening persisted selections, the filter menu, event occupancy, and the rest
of the fifteen-use-case journey across two accounts. CI saves screenshots and
reports in the `desktop-journey` artifact. The graphical journey runs separately
under Xvfb, with `-Djava.awt.headless=false`; it is not part of the headless unit
suite.

On a sandbox that forbids opening loopback sockets, the existing
`SupabaseClientTest` server tests cannot run locally. For that environment only:

```sh
mvn '-Dtest=*Test,!SupabaseClientTest' clean verify
```

The exclusion is not part of CI or the normal project build. See the
[integration review](integration-review.md) for current results and operating limits.
