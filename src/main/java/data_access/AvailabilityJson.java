package data_access;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.json.JSONArray;
import org.json.JSONObject;

import entity.AvailabilityIntervals;
import entity.TimeSlot;

/** Strict shared codec for the local JSON file and Supabase JSONB column. */
final class AvailabilityJson {
    private AvailabilityJson() {
    }

    static JSONArray encode(List<TimeSlot> schedule) {
        final JSONArray result = new JSONArray();
        for (TimeSlot slot : AvailabilityIntervals.union(schedule)) {
            result.put(new JSONObject().put("start", slot.getStart().toString()).put("end", slot.getEnd().toString()));
        }
        return result;
    }

    static List<TimeSlot> decode(JSONArray encoded) {
        final List<TimeSlot> result = new ArrayList<>();
        for (int index = 0; index < encoded.length(); index++) {
            final JSONObject slot = encoded.getJSONObject(index);
            result.add(new TimeSlot(LocalDateTime.parse(slot.getString("start")),
                    LocalDateTime.parse(slot.getString("end"))));
        }
        return AvailabilityIntervals.union(result);
    }
}
