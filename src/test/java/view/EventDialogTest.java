package view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import javax.swing.JPanel;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import interface_adapter.view_event.ViewEventViewModel;

/**
 * Tests when the event dialog opens and closes. A window cannot be made without a display, so
 * the test swaps the step that shows one for a counter; everything that decides whether to show
 * it is the real code.
 */
class EventDialogTest {

    private ViewEventViewModel viewModel;
    private CountingDialog dialog;

    @BeforeEach
    void setUp() {
        viewModel = new ViewEventViewModel();
        dialog = new CountingDialog(viewModel);
    }

    @Test
    void doesNotOpenWhileTheStateIsClosed() {
        viewModel.firePropertyChanged();

        assertEquals(0, dialog.shown);
    }

    @Test
    void opensWhenTheStateSaysOpen() {
        viewModel.getState().setOpen(true);

        viewModel.firePropertyChanged();

        assertEquals(1, dialog.shown);
    }

    @Test
    void closingMarksTheStateClosedWithoutFiring() {
        final int[] heard = {0};
        viewModel.getState().setOpen(true);
        viewModel.firePropertyChanged();
        viewModel.addPropertyChangeListener(event -> heard[0]++);

        dialog.close();

        assertFalse(viewModel.getState().isOpen());
        assertEquals(0, heard[0]);
    }

    @Test
    void theSameEventCanBeOpenedAgainAfterClosing() {
        viewModel.getState().setOpen(true);
        viewModel.firePropertyChanged();
        dialog.close();

        viewModel.getState().setOpen(true);
        viewModel.firePropertyChanged();

        assertEquals(2, dialog.shown);
        assertTrue(viewModel.getState().isOpen());
    }

    @Test
    void aChangeWhileTheDialogIsShowingRedrawsItInsteadOfOpeningASecondWindow() {
        final ReentrantDialog reentrant = new ReentrantDialog(viewModel);
        viewModel.getState().setOpen(true);

        viewModel.firePropertyChanged();

        assertEquals(1, reentrant.shown);
    }

    @Test
    void theDialogOpensAgainOnceItHasBeenClosed() {
        final ReentrantDialog reentrant = new ReentrantDialog(viewModel);
        viewModel.getState().setOpen(true);
        viewModel.firePropertyChanged();

        viewModel.getState().setOpen(true);
        viewModel.firePropertyChanged();

        assertEquals(2, reentrant.shown);
    }

    @Test
    void aFailedOpenLeavesTheDialogClosed() {
        viewModel.getState().setOpen(false);

        viewModel.firePropertyChanged();

        assertEquals(0, dialog.shown);
    }

    @Test
    void aClosedStateDisposesAnAlreadyShownDialog() {
        viewModel.getState().setOpen(true);
        viewModel.firePropertyChanged();

        viewModel.getState().setOpen(false);
        viewModel.firePropertyChanged();

        assertEquals(1, dialog.closed);
        assertFalse(viewModel.getState().isOpen());
    }

    /**
     * A dialog whose window, while it is showing, hears the state change again, as happens when
     * the user joins or leaves from inside it.
     */
    private static final class ReentrantDialog extends EventDialog {

        private final ViewEventViewModel viewModel;
        private int shown;

        private ReentrantDialog(ViewEventViewModel viewModel) {
            super(new JPanel(), viewModel);
            this.viewModel = viewModel;
        }

        @Override
        void showModal() {
            shown++;
            viewModel.firePropertyChanged();
        }
    }

    /**
     * A dialog that counts how often it would have been shown instead of showing a window.
     */
    private static final class CountingDialog extends EventDialog {

        private int shown;
        private int closed;

        private CountingDialog(ViewEventViewModel viewModel) {
            super(new JPanel(), viewModel);
        }

        @Override
        void showModal() {
            shown++;
        }

        @Override
        public void close() {
            closed++;
            super.close();
        }
    }
}
