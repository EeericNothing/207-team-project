package view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.DateTimeException;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

/**
 * Tests that the edit form starts from an event's details and reads back what was chosen. The form
 * is built but never shown, so these run without a display.
 */
class EventEditFormTest {

    private static final LocalDateTime MONDAY_9AM = LocalDateTime.of(2026, 11, 23, 9, 0);

    @Test
    void startsFromTheDetailsItWasGiven() {
        final EventEditForm form = new EventEditForm("Standup", "Daily sync",
                MONDAY_9AM, MONDAY_9AM.plusMinutes(90));

        assertEquals("Standup", form.getEventName());
        assertEquals("Daily sync", form.getDescription());
        assertEquals(MONDAY_9AM, form.getStart());
        assertEquals(MONDAY_9AM.plusMinutes(90), form.getEnd());
    }

    @Test
    void keepsATimeThatIsNotOnTheHalfHour() {
        final LocalDateTime quarterPast = MONDAY_9AM.plusMinutes(15);

        final EventEditForm form = new EventEditForm("Standup", "", quarterPast, quarterPast.plusMinutes(20));

        assertEquals(quarterPast, form.getStart());
        assertEquals(quarterPast.plusMinutes(20), form.getEnd());
    }

    @Test
    void anEventCanBeMovedToAnotherDay() {
        final EventEditForm form = new EventEditForm("Standup", "", MONDAY_9AM, MONDAY_9AM.plusHours(1));

        form.setStart(MONDAY_9AM.plusDays(3).plusHours(5));
        form.setEnd(MONDAY_9AM.plusDays(4));

        assertEquals(LocalDateTime.of(2026, 11, 26, 14, 0), form.getStart());
        assertEquals(LocalDateTime.of(2026, 11, 27, 9, 0), form.getEnd());
    }

    @Test
    void readingADayThatDoesNotExistThrows() {
        final EventEditForm form = new EventEditForm("Standup", "", MONDAY_9AM, MONDAY_9AM.plusHours(1));

        form.selectStartDay(2026, 2, 30);

        assertThrows(DateTimeException.class, form::getStart);
    }

    @Test
    void showsAndClearsAnErrorMessage() {
        final EventEditForm form = new EventEditForm("Standup", "", MONDAY_9AM, MONDAY_9AM.plusHours(1));
        assertEquals(" ", form.getErrorText());

        form.setErrorMessage("Invalid Time Selected");
        assertEquals("Invalid Time Selected", form.getErrorText());

        form.setErrorMessage("");
        assertEquals(" ", form.getErrorText());
    }
}