package interface_adapter.view_event;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

class ViewEventViewModelTest {

    @Test
    void startsWithAClosedDialog() {
        final ViewEventState state = new ViewEventViewModel().getState();

        assertNotNull(state);
        assertFalse(state.isOpen());
    }

    @Test
    void isNamedByItsViewName() {
        assertEquals(ViewEventViewModel.VIEW_NAME, new ViewEventViewModel().getViewName());
    }

    @Test
    void listenersHearAboutChangesToTheState() {
        final ViewEventViewModel viewModel = new ViewEventViewModel();
        final List<Object> heard = new ArrayList<>();
        viewModel.addPropertyChangeListener(event -> heard.add(event.getNewValue()));

        viewModel.firePropertyChanged();

        assertEquals(1, heard.size());
        assertSame(viewModel.getState(), heard.get(0));
    }
}
