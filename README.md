# Project Name: Overlap
## Team Information
### Team Members
- Mingfei (Eric) He
- Rocky Shi
- Shawn Yu
- Berk Akbay
- Ishaan Kelkar
---
## Project Description
Overlap is a Java Swing calendar app for coordinating group events. Members
record their free time, share calendars, manage attendance, and compare availability
to find a time to meet. Supabase stores shared accounts, calendars, events, and availability.
---
## User Stories
### User Story 1
As a user, I want to create an account, log in, and log out so I can access my calendars and end my session when I’m done.
### User Story 2
As a user, I want to create a shared calendar, join one using an ID and password, and leave one I no longer need so I can choose which groups I schedule with.
### User Story 3
As a calendar member, I want to open a shared calendar and view an event’s time, details, and attendees so I can decide whether to attend.
### User Story 4
As a calendar member, I want to create, edit, or cancel events I organize and join or leave other members’ events so I can coordinate plans with my group.
### User Story 5
As a user, I want to mark when I’m free and update my availability so my group can plan around my schedule.

---
## Use Cases
### Use Case 1: Sign up

Primary actor: New user

Success Outcome: Create a personal account so that the user can be scheduled with by their group.

Preconditions: The user is on the sign-up screen and does not yet have an account.

Trigger: The user submits the sign-up form.

Main success scenario:
1. The user enters a username, an email address, a password, and a repeated password.
2. The user submits the form.
3. The system verifies that no account with that username exists.
4. The system verifies that the email address has the form of a real address.
5. The system verifies that no account with that email address exists.
6. The system verifies that the two passwords match.
7. The system creates the account, records the account email address, and stores it.
8. The system confirms the account was created and takes the user to the log-in screen.

Extensions / failure flows

- 1a. A required field is empty: The system reports which field is required and does not create an account.
- 3a. Username already taken: The system reports that the username is unavailable and leaves the entered data on screen so the user can change only the username.
- 4a. The email address is not a valid address: The system reports that the address cannot be used and leaves the rest of the entered data on screen.
- 5a. An account already uses that email address: The system reports that an account with that address exists and suggests logging in instead. The user stays on the sign-up screen, where a link takes them to the log-in screen when they choose to go.
- 6a. Passwords do not match: The system reports the mismatch and clears both password fields.
- 7a. The account cannot be stored (e.g. the service is unreachable): The system reports that sign-up failed and that no account was created, so the user can retry.

Postconditions

- Success: an account exists with its email address recorded; the user is not yet logged in. Accounts persist across restarts when Supabase is configured. Demo accounts last for the current process.
- Failure: no account is created and no partial data is stored.


### Use Case 2: Log In

Primary actor: Registered user

Success Outcome: Access the user’s own calendar and their group’s availability.

Preconditions: The user has an account and is on the log-in screen.

Trigger: The user submits the log-in form.

Main success scenario:

1. The user enters their username and password.
2. The user submits the form.
3. The system verifies that an account with that username exists.
4. The system verifies that the password matches the account.
5. The system records that this user is the current user.
6. The system opens the main calendar screen, where the user’s own availability and their group’s availability can be viewed.

Extensions / failure flows:

- 1a. Empty field: The system reports which field is required.
- 3a/4a. No account has that username, or the password does not match it: The system reports one and the same message for both, without saying which of the two was wrong, so that nobody can use the log-in screen to find out which accounts exist. The password field is cleared and the username is left on screen.
- 3b/4b. The account information cannot be retrieved: The system reports that log-in is temporarily unavailable and the user stays on the log-in screen.

Postconditions

- Success: a current user is set for the session, and the user’s stored calendar data is available to the rest of the program.
- Failure: no current user is set.
### Use Case 3: Logout

Primary actor: Logged-in user

Success Outcome: End the session so that another person can use the program on the same machine.

Preconditions: A user is logged in.

Trigger: The user selects “Log out”.

Main success scenario

1. The user selects “Log out”.
2. The system clears the current user.
3. The system returns to the log-in screen.

Extensions / failure flows

- Availability edits require an explicit Save or Cancel before returning to the calendar. Logout clears session drafts and filter state; it does not silently save a draft.

Postconditions
- No current user is set, and no other user’s data is visible on screen.

### Use Case 4: Set Up Own Availability

Primary actor: Logged-in user

Goal: Record free time for group scheduling without changing existing events.

Preconditions: The user is logged in and can open the calendar screen.

Trigger: The user selects **Edit availability** for the displayed week.

Main success scenario:

1. The system loads the user's saved availability and attended-event markers for the seven-day period.
2. The editor shows a grid of half-hour cells with saved free time selected.
3. The user clicks cells to toggle them or drags a rectangular range to mark it free or busy. The preview updates immediately.
4. If a gesture changes an occupied cell, the system asks whether to keep or undo the entire gesture. Events remain unchanged.
5. The user selects **Save**. The system rechecks event conflicts and asks for confirmation when necessary.
6. The system saves only this period, preserving free time outside it and merging adjacent or overlapping intervals.
7. The system confirms the save. Returning to the calendar refreshes the availability filter.

Extensions / failure flows:

- Repeated selections never duplicate free time. A drag beyond the grid stops at its boundary.
- **Cancel changes** restores the loaded snapshot without writing. Returning with a draft requires Save or Cancel.
- A failed load disables editing and saving until **Reload** succeeds, preventing an unread schedule from being overwritten.
- A failed save preserves both the draft on screen and the previously confirmed schedule, allowing retry.
- A missing session or invalid period produces an error without changing storage.

Postconditions:

- Success: the user's saved free time matches the confirmed grid for this period; other periods and all events remain unchanged.
- Availability persists in Supabase, or in username-keyed local JSON in demo mode. Demo accounts themselves are not persisted.
- Cancel or a rejected write leaves the previously saved schedule unchanged. Logout clears the editor's draft and markers.

### Use Case 5: Create Calendar

Primary actor: Logged-in user

Goal: Start a shared calendar where a group can schedule events.

Preconditions: The user is logged in and can access the main calendar screen.

Trigger: The user selects “Create calendar”.

Main success scenario

1. The user enters a calendar name and chooses a calendar password.
2. The user selects “Create”.
3. The system assigns a unique calendar ID and saves the calendar with the creator as its first member.
4. The system opens the empty calendar and shows its ID so the creator can share it with the group.

Extensions / failure flows

- 2a. If either field is blank, the system identifies the missing field and lets the user complete the form.
- 3a. If the calendar and its initial membership cannot be saved together, the system reports the failure and offers a retry.

Postconditions

- Success: The Calendar opens after the creator creates it. Other users can join with its ID and calendar password (Use Case 6).
- Failure: No partial calendar or membership is saved.

### Use Case 6: Join Calendar

Primary actor: Logged-in user

Goal: Become a member of an existing group calendar so the user can view its schedule.

Preconditions: The user is logged in. A group member has shared the calendar ID and calendar password with them.

Trigger: The user selects “Join calendar”.

Main success scenario

1. The user enters the calendar ID and calendar password, then selects “Join”.
2. The system finds the calendar and verifies its password.
3. The system adds the user to the calendar’s member list and saves the membership.
4. The system opens the shared calendar and displays its existing events, if any.

Extensions / failure flows

- 1a. If a field is blank or the ID is not a number, the system asks the user to correct the entry.
- 2a. If the ID and password do not match a calendar, the system asks the user to check both entries before trying again.
- 3a. If the user is already a member, the system opens the calendar using their existing membership.
- 3b. If the membership cannot be saved, the system reports that joining failed and lets the user retry.

Postconditions

- Success: The user appears once in the member list and can reopen the calendar after logging in again.
- Failure: The member list is unchanged and the attempted join grants no access.

### Use Case 7: Leave Calendar
Primary Actor: Logged-in User with Calendar

Success Outcome: The Specified Calendar no longer shows up for the user

Preconditions: 
- User is logged in
- User is a part of the calendar they want to leave

Trigger: User Selects Leave Calendar

Main Success Scenario:

1. The User clicks "Leave Calendar"
2. The system removes the user from all events on said calendar 
3. The system removes the user from the calendar
4. The system returns the user to the main screen

Extensions/ failure flows:
- 2a, see use case 11
- 3a, if the user is the last person in the calendar delete the calendar object too

Postconditions: 
- the user is no longer able to see/is part of the calendar they wanted to leave and is no longer part of the events in the calendar

### Use Case 8: Calendar View
Primary Actor: Logged-in User with Calendar

Success Outcome: The user sees the Calendar they wanted to view

Preconditions:
- the user is logged in
- user is a part of the calendar they want ot leave

Trigger: User clicks the calendar they want to view

Main Success Scenario:

1. User clicks the Calendar they want to view
2. The system retrieves the information about the calendar
3. The system builds the view for the calendar
4. The systems shows the User the calendar with the calendar information

Extensions/ failure flows:
- None, they should not be able to click a calendar they have not joined, the system should always build the calendar correctly

Postconditions:
- the user sees the information of the calendar they selected

### Use Case 9: Adding Events

Primary actor: Logged-in user

Success outcome: Create a new event on the shared calendar.

Preconditions: The user is logged in and on the shared calendar.

Trigger: The user selects "New Event".

Main success scenario

1. The user select a block of time on the calendar.
2. The user selects “New Event”.
2. The system shows a window that allow the user to set the information about the event (Name, Description, Time).
3. The event is shown on the shared calendar. 

Extensions / failure flows

- 2a. If no time is selected: The system display an "Invalid Time Selected" Error.

Postconditions
- The event is on the shared calendar allowing other user to see and join it.
- The user is the author of the event

### Use Case 10: Modifying Events

Primary actor: Logged-in user who created the event

Success outcome: The details of the event (Name, Description, Time) is updated and shown on the shared calendar. 

Preconditions: The user is logged in and on the shared calendar and is the author of the event.

Trigger: The user selects "Edit" while viewing an event.

Main success scenario

1. The user selects "Edit".
2. The user can edit the name and description by typing in the text field. 
2. The user can select a new block of time on the calendar to edit the time of the event. 
3. The user can select save to save the new details, or cancel to return to the event view. 
4. The event is shown on the shared calendar with the new fields.

Extensions / failure flows

- 3a. Cancel is selected: The changes are discarded and the user returns to the event view.

Postconditions
- The event is on the shared calendar showing new details for all users.

### Use Case 11: Deleting Events

Primary actor: Logged-in user who created the event.

Goal: Delete an event the user created.

Preconditions: The user is looking to delete a preexisting event they've created.

Trigger: The user clicks on the event and presses the delete event button.

Main success scenario
1. The user selects an event on the calendar.
2. The selected event is one the user created.
3. The user clicks the delete event button.
4. The system deletes the event entity.
5. All instances of this event in this user and other users who are attached to this event are freed in this time block.

Extension / failure flows

2a. If the user did not create the event, the system notifies the users and prevents them from deleting.

Postconditions

- Success: The user was able to delete the event and all users attached to that event have this event removed from their calendars.
- Failure: The system remains unchanged because the user did not have permission to delete the event.

### Use Case 12: Join Events

Goal: Join an existing event on the calendar.

Preconditions: The user is logged in and added to a calendar which contains the event they want to join and they are 
not already an attendee. 

Trigger: The user selects the event and clicks join event to add themselves.

Main success scenario

1. The user enters clicks on the event in the shared calendar and clicks join in the event popup.
2. The system finds event and adds them to the attendee lst.
3. The system updates the user's calendar to reflect the added event in their personal calendar.

Extensions / failure flows

- 2a. If the user is already attending the event the system shows the leave event button instead of the join event button see use case 14
- 3a. If the user cannot be added to an event the event remains unchanged and no changes are made to the user's personal calendar.

Postconditions
- Success: The user joins an event and this is reflected in the event itself and the user's calendar.
- Failure: The user is unable to join the event, the event is unchanged and no changes are made to the user's calendar.

### Use Case 13: View Event

Primary actor: Logged-in user

Goal: See everything about an event, so that the user knows what it is, when it takes place and who else is going.

Preconditions: The user is logged in and is viewing a calendar they belong to, and that calendar has at least one event.

Trigger: The user selects an event.

Main success scenario:

1. The user selects an event from the calendar.
2. The system shows the event's name, description, start time and end time.
3. The system shows who is attending the event.
4. The system indicates whether the user themselves is attending it.
5. The user closes the event and returns to the calendar.

Extensions / failure flows:

- 1a. The event was removed by someone else since the calendar was last shown: The system reports that the event no longer exists and refreshes the calendar.
- 2a. The event cannot be retrieved (e.g. the service is unreachable): The system reports that the event cannot be shown and the user stays on the calendar.
- 2b. The event has no description: The system shows the remaining details and leaves the description empty.
- 3a. Nobody has joined the event yet: The system states that the event has no attendees.
- 4a. The user is not attending the event: The system offers the user the option to join it.

Postconditions:

- The user has seen the details of the event.
- Nothing is changed by viewing: the event, its list of attendees and the user's own availability all stay as they were.

### Use Case 14: Leave Event

Primary actor: Logged-in user who is in an event

Goal: Leave an event.

Preconditions: The user is logged in and is a participant of the event.

Trigger: The user selects leave event.

Main success scenario:

1. The user selects the leave event button when viewing an event.
2. The user is removed from the list of participants of the event.
3. the user's availability is unblocked for the event time.

Extensions / failure flows:

- 2a. Author Leaves: If the user is the author of the event, then the event is deleted. 

Postconditions:

- The user is no longer in the list participants of the event. 
- The event is no longer in the list of event the user is participating in. 

### Use Case 15: Filter Calendars to See User Availability

Primary actor: Logged-in member of a shared calendar

Goal: Find meeting times for selected calendar members.

Trigger: The user selects **Filter** on a shared calendar.

Main success scenario:

1. The user selects members and optionally **Only when everyone is free**.
2. The system verifies that the viewer and selected users belong to the calendar.
3. For each selected member, the system loads saved free time and subtracts events they attend across all calendars.
4. The weekly heat map shows how many selected members are free in each half-hour cell and identifies them. Each person is counted once, and a cell is free only when its whole interval is available.
5. In everyone-free mode, only cells free for every selected member are highlighted.
6. The system recomputes the overlay when the week, calendar, events, or saved availability changes.

Extensions / failure flows:

- The initial selection includes all members. Explicitly selecting nobody shows no free people; it does not select everyone.
- **Clear availability filter** removes the overlay without changing any schedules.
- Invalid membership or a failed read clears stale results and displays an error without writing data.
- Leaving the calendar or logging out clears the previous calendar's filter state.

Postconditions: the overlay reflects the selected members' effective free time. Filtering changes no availability, events, or attendance.

---
## Minimal Viable Product (MVP)

The MVP lets a group find a time to meet, schedule an event on a shared
calendar, and track who is attending.

| Feature | What users can do | Use Cases | Team Member |
|---------|-------------------|-----------|-------------|
| Accounts | Sign up with an email address, log in, and log out. | 1–3 | Berk |
| Shared calendars | Create a calendar, join one with its ID and password, or leave it. | 5–7 | Eric |
| Calendar and event views | Open a calendar and inspect event details and attendees. | 8, 13 | Rocky |
| Event management | Create events, edit or delete events they created, and join or leave events. | 9–12, 14 | Shawn |
| Availability | Record personal free time and filter a shared calendar by selected members' availability, including slots when everyone is free. | 4, 15 | Ishaan |

---
## Entities
### User: 
(userID: int, username: string, userPassword: string, email: string, 
attendingEvents: ArrayList<event>, availability: ArrayList<TimeSlot>, calendars: ArrayList<SharedCalendar>)
### TimeSlot: 
(start: LocalDateTime, end: LocalDateTime)
### Event: 
(eventID: int, eventName: string, description: string,
Time: TimeSlot, Final authorID: int
attendeeIDs: Set<int>)
### SharedCalendar: 
(calendarID: int, calendarName: string, calendarPassword: string, 
userIDs: Set<int>, eventIDs: ArrayList<int>)

---
## API Usage
**API Name: Supabase** 

**Documentation:** [Supabase documentation](https://supabase.com/docs)

**How it is used in the program: we are using supabase to store 
information about our users and calendars**
---
## Design Diagrams
The [implementation notes](docs/ishaan-use-cases.md) describe the dependency boundaries and acceptance criteria.

### Sequence Diagrams
#### Use Case 6: Join Calendar
![Join Calendar sequence diagram](docs/join-calendar-sequence.svg)

### Join Calendar (UC6)

This example shows how the join dialog sends input through the controller to
the interactor. The interactor uses interfaces for session and calendar access
and reports the result through the output boundary. The presenter opens the
shared calendar on success or updates the dialog's view model with an error.

![Join Calendar UML class diagram](docs/join-calendar-uml.png)

---
## How to Run

Install a JDK (Java 11 or newer) and Maven. Run the commands from the repository
root using a desktop environment, since the application opens a Swing window.

### Demo mode

Start the app with no `config.properties` file or with the example values still
in place. Sign up and then log in with the account you created. Demo mode opens
a sample shared calendar. Accounts, calendars, memberships, and event changes
last for the current process. Saved availability is stored locally in
`data/availability.json` under the username.

### Supabase mode

1. Copy [config.properties.example](config.properties.example) to
   `config.properties` in the repository root.
2. Set `supabase.url` to the team project's URL and `supabase.key` to its
   publishable (anon) key. Keep the local configuration out of Git.
3. If you are setting up a fresh Supabase project, run [db/schema.sql](db/schema.sql)
   once in the SQL Editor before launching. The team's existing project can use
   its configured schema.

### Build and launch

```sh
mvn clean package
java -jar target/TeamProject-1.0-SNAPSHOT.jar
```

In IntelliJ, open the project as a Maven project and run `app.Main` with the
repository root as the working directory.

Run the tests or Checkstyle separately with `mvn test` or `mvn checkstyle:check`.
If your environment blocks local loopback connections, the Supabase client
tests can fail during setup. To build the demo JAR in that environment, use
`mvn -DskipTests clean package`.

---
## Notes
[Any additional project information.]
