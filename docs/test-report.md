# Test report

Generated from the actual result files of a local run (`mvn verify` against PostgreSQL 16, `vitest run --coverage`). CI produces the same reports as downloadable artifacts on every push.

| Suite | Tests | Passed | Failed | Line coverage | Branch coverage |
|---|---|---|---|---|---|
| Backend (JUnit 5, Spring Boot, real PostgreSQL) | 138 | 138 | 0 | 97.5% | 89.6% |
| Frontend (Vitest, Testing Library) | 78 | 78 | 0 | 91.9% | 84.7% |

Backend suite time: 50s (includes three concurrency tests and one deliberate 2-second lock timeout).

## Backend scenarios

<details><summary><b>ArchitectureTest</b> (6/6 passed)</summary>

- ✅ shared code does not depend on any feature
- ✅ events know nothing about bookings
- ✅ auth knows nothing about events or bookings
- ✅ controllers go through services not repositories
- ✅ nothing depends on a controller
- ✅ entities hold rules not framework code

</details>

<details><summary><b>HealthCheckTest</b> (1/1 passed)</summary>

- ✅ health endpoint is public and reports up when database is reachable

</details>

<details><summary><b>The committed OpenAPI contract matches the API</b> (1/1 passed)</summary>

- ✅ the committed contract describes the running api

</details>

<details><summary><b>Feature: the admin account</b> (3/3 passed)</summary>

- ✅ restarting the application does not create a second admin
- ✅ nobody can make themselves admin through registration
- ✅ the configured admin account is created at startup and can log in

</details>

<details><summary><b>Feature: a registered user logs in</b> (5/5 passed)</summary>

- ✅ an unknown email gets the same answer as a wrong password
- ✅ correct credentials return a token
- ✅ missing credentials are a bad request
- ✅ a wrong password is rejected without saying which part was wrong
- ✅ email letter case does not matter

</details>

<details><summary><b>Feature: repeated failed sign-ins are throttled</b> (7/7 passed)</summary>

- ✅ failures older than fifteen minutes no longer count
- ✅ unknown emails are throttled the same way so the limit reveals nothing
- ✅ email letter case does not give extra attempts
- ✅ after five failures even the right password is refused with a time to wait
- ✅ the owner signing in from another address is not locked out
- ✅ a successful sign in clears the earlier failures
- ✅ four failures are still allowed a fifth try

</details>

<details><summary><b>Feature: a visitor registers an account</b> (4/4 passed)</summary>

- ✅ an email that is already registered is rejected regardless of letter case
- ✅ invalid details are rejected with a reason for each field
- ✅ a new visitor gets a user account and a token
- ✅ the password is never stored in plain text

</details>

<details><summary><b>Feature: only valid tokens are accepted</b> (8/8 passed)</summary>

- ✅ issued tokens say who issued them and who they are for
- ✅ an expired token is refused
- ✅ a token from another issuer is refused even when signed with our key
- ✅ a valid token is accepted
- ✅ a token meant for another audience is refused even when signed with our key
- ✅ a token whose contents were changed is refused
- ✅ something that is not a token is refused
- ✅ a token signed with another key is refused

</details>

<details><summary><b>Booking (domain rules)</b> (6/6 passed)</summary>

- ✅ it cannot be cancelled once the event has started
- ✅ nobody else can cancel it
- ✅ it cannot be cancelled twice
- ✅ the owner cancelling marks it cancelled and returns the tickets
- ✅ confirming records who booked how many tickets when and the price paid
- ✅ no booking is made when the event refuses the seats

</details>

<details><summary><b>Feature: a user books tickets for an event</b> (8/8 passed)</summary>

- ✅ the booking is stored with user event tickets total time and status
- ✅ booking two tickets confirms the booking and takes two seats
- ✅ an anonymous visitor cannot book
- ✅ the ticket count must be a whole number of at least one
- ✅ the total keeps the price at the time of booking when the price changes later
- ✅ an event that has already started cannot be booked
- ✅ booking an unknown event is not found
- ✅ asking for more tickets than seats available is rejected and nothing changes

</details>

<details><summary><b>Feature: a booking never waits forever on a busy event</b> (1/1 passed)</summary>

- ✅ when the event stays locked too long the user is told to retry

</details>

<details><summary><b>Feature: a user cancels a booking</b> (7/7 passed)</summary>

- ✅ a booking cannot be cancelled twice
- ✅ another user cannot cancel it
- ✅ an anonymous visitor cannot cancel
- ✅ a booking cannot be cancelled once the event has started
- ✅ cancelling an unknown booking is not found
- ✅ two simultaneous cancellations return the tickets only once
- ✅ cancelling marks the booking cancelled and returns the tickets

</details>

<details><summary><b>Feature: many users race for the last seats</b> (1/1 passed)</summary>

- ✅ twenty users booking the last five seats at once never oversell

</details>

<details><summary><b>Feature: retrying a booking never books twice</b> (9/9 passed)</summary>

- ✅ different keys are different bookings
- ✅ sending the same booking twice with one key books once and replays the first answer
- ✅ keys belong to one user so another user with the same key gets their own booking
- ✅ a key that is not a uuid is a bad request
- ✅ reusing a key for different details is refused and changes nothing
- ✅ ten simultaneous retries with one key still book once
- ✅ retrying after the booking was cancelled replays the cancelled booking instead of booking again
- ✅ a refused booking does not use up its key
- ✅ the key is optional for clients that do not send one

</details>

<details><summary><b>Feature: a user views their bookings</b> (4/4 passed)</summary>

- ✅ each booking says whether it can still be cancelled
- ✅ a user without bookings gets an empty list
- ✅ a user sees only their own bookings newest first with event details
- ✅ an anonymous visitor has no bookings to see

</details>

<details><summary><b>Feature: an admin adds seats to an event</b> (5/5 passed)</summary>

- ✅ adding seats increases the seats available
- ✅ the number of seats must be a whole number of at least one
- ✅ adding seats to an unknown event is not found
- ✅ seats cannot grow past the per event maximum
- ✅ a regular user cannot add seats

</details>

<details><summary><b>Feature: a user browses and searches upcoming events</b> (13/13 passed)</summary>

- ✅ a range whose start is after its end is rejected
- ✅ searching by category
- ✅ searching by price range includes both ends
- ✅ searching without filters returns every upcoming event and never past ones
- ✅ the list shows only upcoming events soonest first
- ✅ searching by date range
- ✅ searching by part of the name ignores letter case
- ✅ events are only visible to signed in users
- ✅ sql wildcards in search text are treated as plain characters
- ✅ a date range can be open at either end
- ✅ malformed filters are rejected
- ✅ searching by venue matches any venue containing the text
- ✅ filters combine

</details>

<details><summary><b>Deleting an event</b> (5/5 passed)</summary>

- ✅ deleting an event that does not exist is not found
- ✅ an event with confirmed bookings cannot be deleted
- ✅ an event whose bookings were all cancelled can be deleted
- ✅ an admin deletes an event and it disappears from the list
- ✅ a regular user cannot delete events

</details>

<details><summary><b>Updating an event</b> (4/4 passed)</summary>

- ✅ keeping its own code is fine but taking another events code is rejected
- ✅ an admin updates an events details
- ✅ a regular user cannot update events
- ✅ updating an event that does not exist is not found

</details>

<details><summary><b>Adding an event</b> (6/6 passed)</summary>

- ✅ a regular user cannot add events
- ✅ incomplete or invalid details are rejected field by field
- ✅ an anonymous visitor cannot add events
- ✅ an unknown category is rejected
- ✅ an admin adds an event with all its details
- ✅ an event code already in use is rejected even in different letter case

</details>

<details><summary><b>Feature: events are listed and searched page by page</b> (7/7 passed)</summary>

- ✅ the first page has twenty events soonest first and says how many there are
- ✅ walking through the pages returns every event exactly once in order
- ✅ search results are paged too
- ✅ a page past the end is empty but still reports the total
- ✅ name and venue searches can use a trigram index instead of reading every row
- ✅ events starting at the same moment are neither repeated nor skipped between pages
- ✅ page numbers and sizes outside the allowed range are rejected

</details>

<details><summary><b>Event (domain rules)</b> (7/7 passed)</summary>

- ✅ an event that has started cannot be booked
- ✅ adding seats increases the seats available
- ✅ reserving more tickets than seats available is refused and changes nothing
- ✅ reserving takes the tickets from the seats available
- ✅ a sold out event says so
- ✅ seats cannot grow past the per event maximum
- ✅ all remaining seats can be reserved

</details>

<details><summary><b>Feature: event times are venue times</b> (11/11 passed)</summary>

- ✅ a clock time that does not exist at the venue is rejected
- ✅ a venue time carrying a utc marker or offset is refused rather than misread
- ✅ the same clock time at a venue in another zone is a different moment
- ✅ an event cannot be moved into the past
- ✅ bookings show the venue time zone
- ✅ moving an event to a venue in another zone keeps its clock time and moves the moment
- ✅ searching by date uses the date printed on the ticket not the utc date
- ✅ the time zone must be a real region not a fixed offset
- ✅ in the hour repeated when clocks go back the earlier moment is used
- ✅ the past is judged by the clock at the venue
- ✅ the admin enters venue time and it is stored as the exact moment

</details>

<details><summary><b>Feature: retrying 'add seats' never adds them twice</b> (4/4 passed)</summary>

- ✅ ten simultaneous retries with one key add the seats once
- ✅ the same key twice adds the seats once and replays the answer
- ✅ reusing a key for a different number of seats is refused
- ✅ every addition is recorded with who added how many and when

</details>

<details><summary><b>Feature: venue time stays fixed when time-zone rules change</b> (5/5 passed)</summary>

- ✅ venue times written outside the application are read back unchanged
- ✅ on start up the moment is recomputed from the venue time with the current rules
- ✅ events that already happened are left as they were
- ✅ the database holds the venue time exactly as announced
- ✅ the announced venue time is kept even if the stored moment is out of date

</details>

## Frontend scenarios

<details><summary><b>api/client.test.ts</b> (10/10 passed)</summary>

- ✅ sends the bearer token and a JSON body
- ✅ sends the idempotency key with bookings and seat additions, so retries are safe
- ✅ leaves out search filters that are empty
- ✅ asks for one page of events at a time
- ✅ passes an abort signal through, and an aborted request stays an abort rather than a network error
- ✅ treats 204 No Content as success with no body
- ✅ turns an API problem into an ApiError carrying the server's message and field errors
- ✅ explains a network failure in plain words
- ✅ signs the user out when a signed-in request comes back 401 (expired session)
- ✅ does not sign anyone out when a login attempt is refused

</details>

<details><summary><b>auth/AuthContext.test.tsx</b> (2/2 passed)</summary>

- ✅ signs this tab out when the user signs out in another tab
- ✅ picks up a sign-in made in another tab

</details>

<details><summary><b>components/BookingDialog.test.tsx</b> (8/8 passed)</summary>

- ✅ starts at one ticket and shows the total
- ✅ updates the total as the number of tickets changes
- ✅ the + and − buttons stay within 1 and the seats available
- ✅ explains an invalid count and does not allow booking
- ✅ books the chosen number of tickets
- ✅ retries after a lost connection with the same key, so a booking that did go through is not repeated
- ✅ uses a fresh key for each new booking
- ✅ shows the server's reason when booking fails

</details>

<details><summary><b>components/BookingRow.test.tsx</b> (4/4 passed)</summary>

- ✅ shows the event, tickets and amount paid
- ✅ offers Cancel on a booking that can still be cancelled
- ✅ has no Cancel button once the booking is cancelled, and says so
- ✅ has no Cancel button once the event has started

</details>

<details><summary><b>components/EventTicket.test.tsx</b> (5/5 passed)</summary>

- ✅ shows what, where, how much and how many seats are left
- ✅ opens booking for this event when Book is pressed
- ✅ disables booking and says why when the event is sold out
- ✅ disables booking and says why when the event has started
- ✅ uses the singular for the last seat

</details>

<details><summary><b>components/RouteGuards.test.tsx</b> (4/4 passed)</summary>

- ✅ sends a visitor who is not signed in to the sign-in page
- ✅ lets a signed-in user see the events
- ✅ keeps regular users out of the admin pages
- ✅ lets an admin into the admin pages

</details>

<details><summary><b>lib/bookingRules.test.ts</b> (13/13 passed)</summary>

- ✅ allows booking an upcoming event with seats left
- ✅ refuses a sold-out event
- ✅ refuses an event that has started, even at the exact start time
- ✅ reports "already started" before "sold out" when both are true
- ✅ accepts a whole number from 1 up to the seats available
- ✅ rejects "" as not a whole number of at least 1
- ✅ rejects "0" as not a whole number of at least 1
- ✅ rejects "-2" as not a whole number of at least 1
- ✅ rejects "2.5" as not a whole number of at least 1
- ✅ rejects "abc" as not a whole number of at least 1
- ✅ rejects "1e2" as not a whole number of at least 1
- ✅ rejects " " as not a whole number of at least 1
- ✅ rejects more tickets than seats available

</details>

<details><summary><b>lib/format.test.ts</b> (2/2 passed)</summary>

- ✅ shows the time on the venue's clock, with the zone, whatever the viewer's own zone
- ✅ shows whole rupees without paise and keeps paise when there are any

</details>

<details><summary><b>lib/idempotencyKey.test.ts</b> (2/2 passed)</summary>

- ✅ returns a random v4 UUID
- ✅ still works where crypto.randomUUID is missing (plain http on a LAN address)

</details>

<details><summary><b>lib/timeZones.test.ts</b> (3/3 passed)</summary>

- ✅ lists region zones sorted, without fixed-offset Etc/ zones
- ✅ still offers Indian time and the event's own zone in browsers without a zone list
- ✅ never lists a zone twice

</details>

<details><summary><b>lib/useLoad.test.ts</b> (3/3 passed)</summary>

- ✅ gives the loader an abort signal and aborts it when a newer request replaces it
- ✅ aborts the request in flight when the page is left
- ✅ never reports an aborted request as an error

</details>

<details><summary><b>pages/AdminPage.test.tsx</b> (8/8 passed)</summary>

- ✅ loads more events on request
- ✅ offers Indian time even where the browser only knows it by its old name
- ✅ adds a new event
- ✅ shows the server's reason, e.g. a duplicate event code
- ✅ edits an event without touching its seats
- ✅ adds seats to an event
- ✅ retries adding seats with the same key after a failure
- ✅ deletes an event after confirmation, or explains why it cannot

</details>

<details><summary><b>pages/EventsPage.test.tsx</b> (7/7 passed)</summary>

- ✅ lists the upcoming events
- ✅ searches with the filters the user filled in
- ✅ shows the first page with the full count, and loads more on request until the last page
- ✅ says so plainly when there are no events at all
- ✅ suggests loosening the filters when a search finds nothing
- ✅ books tickets, confirms it and shows the new seat count
- ✅ shows an error with a way to retry when events fail to load

</details>

<details><summary><b>pages/LoginPage.test.tsx</b> (2/2 passed)</summary>

- ✅ signs the user in and moves on to the events
- ✅ shows why signing in failed

</details>

<details><summary><b>pages/MyBookingsPage.test.tsx</b> (3/3 passed)</summary>

- ✅ cancels a booking after the user confirms, and marks it cancelled
- ✅ keeps the booking when the user changes their mind
- ✅ invites the user to browse events when they have no bookings

</details>

<details><summary><b>pages/RegisterPage.test.tsx</b> (2/2 passed)</summary>

- ✅ creates the account and signs the user straight in
- ✅ shows the reason next to each field the server rejected

</details>

