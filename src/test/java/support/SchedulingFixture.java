package support;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import entity.SharedCalendar;
import entity.TimeSlot;
import entity.User;
import use_case.CurrentUserDataAccessInterface;
import use_case.DataAccessException;
import use_case.SchedulingDataAccessInterface;

public class SchedulingFixture implements CurrentUserDataAccessInterface, SchedulingDataAccessInterface {
    private final Map<Integer, User> users = new HashMap<>();
    private final Map<Integer, SharedCalendar> calendars = new HashMap<>();
    private final Map<Integer, List<TimeSlot>> availability = new HashMap<>();
    private final Map<Integer, List<TimeSlot>> busy = new HashMap<>();
    private User current;
    private boolean failSave;
    private boolean failRead;

    public void putUser(User user) {
        users.put(user.getId(), user);
    }
    public void putCalendar(SharedCalendar calendar) {
        calendars.put(calendar.getCalendarId(), calendar);
    }
    public void setCurrent(User user) {
        current = user;
    }
    public void setBusy(int id, List<TimeSlot> slots) {
        busy.put(id, slots);
    }
    public void setFailSave(boolean failSave) {
        this.failSave = failSave;
    }
    public void setFailRead(boolean failRead) {
        this.failRead = failRead;
    }
    @Override
    public User getCurrentUser() {
        return current;
    }
    @Override
    public User getById(int id) {
        return users.get(id);
    }
    @Override
    public SharedCalendar getCalendar(int id) {
        return calendars.get(id);
    }
    @Override
    public List<TimeSlot> getAvailability(int id) {
        if (failRead) {
            throw new DataAccessException("Read failed.");
        }
        return new ArrayList<>(availability.getOrDefault(id, List.of()));
    }
    @Override
    public void saveAvailability(int id, List<TimeSlot> slots) {
        if (failSave) {
            throw new DataAccessException("Write failed.");
        }
        availability.put(id, new ArrayList<>(slots));
    }
    @Override
    public List<TimeSlot> getAttendingTimes(int id) {
        return new ArrayList<>(busy.getOrDefault(id, List.of()));
    }
}
