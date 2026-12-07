package entity;

import java.util.ArrayList;
import java.util.List;

public class User {
    private final int id;
    private final String username;
    private final String password;
    private final String email;
    private final ArrayList<Event> attendingEvents;
    private ArrayList<TimeSlot> availability;
    private ArrayList<SharedCalendar> calendars;

    public User(int id, String username, String password, String email, ArrayList<Event> attendingEvents) {
        this.id = id;
        this.username = username;
        this.password = password;
        this.email = email;
        this.attendingEvents = attendingEvents == null ? new ArrayList<>() : new ArrayList<>(attendingEvents);
        this.availability = new ArrayList<>();
        this.calendars = new ArrayList<>();
    }

    public int getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public String getPassword() {
        return password;
    }

    public String getEmail() {
        return email;
    }

    public List<TimeSlot> getAvailability() {
        return new ArrayList<>(availability);
    }

    public void setAvailability(List<TimeSlot> slots) {
        this.availability = slots == null ? new ArrayList<>() : new ArrayList<>(slots);
    }

    public Boolean isAttendingEvents(Event event) {
        for (Event e : attendingEvents) {
            if (e.equals(event)) {
                return true;
            }
        }
        return false;
    }
}
