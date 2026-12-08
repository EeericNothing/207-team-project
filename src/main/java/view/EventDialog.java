package view;

import java.awt.Component;
import java.awt.Dialog;
import java.awt.Window;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.function.IntConsumer;

import javax.swing.AbstractAction;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;

import interface_adapter.view_event.ViewEventViewModel;

/**
 * The window that shows one event over the calendar.
 *
 * <p>It opens when the view model's state says the dialog is open, and is modal, so the calendar
 * behind it waits until the user presses Close, presses Escape or closes the window. The event
 * view model fires a change every time the presenter finishes, even for an event that was shown
 * a moment ago, so clicking the same event again opens the dialog again.</p>
 *
 * <p>When the dialog closes, it marks the state closed without firing. Nobody has to hear about
 * that, and firing would only make this dialog react to its own closing.</p>
 *
 * <p>The state can also change while the dialog is already showing, for example after the user
 * joins, leaves or edits the event. Then the content is redrawn in place; a second window is never
 * stacked on top of the first.</p>
 */
public class EventDialog implements PropertyChangeListener {

    private static final String CLOSE_KEY = "closeEventDialog";

    private final Component anchor;
    private final ViewEventViewModel viewModel;
    private final EventView eventView;
    private JDialog dialog;
    private boolean showing;

    /**
     * Builds the dialog's content and starts listening to the view model.
     *
     * @param anchor    a component on the window the dialog should open over
     * @param viewModel the state of the event dialog
     */
    public EventDialog(Component anchor, ViewEventViewModel viewModel) {
        this.anchor = anchor;
        this.viewModel = viewModel;
        this.eventView = new EventView(viewModel);
        eventView.setCloseAction(this::close);
        viewModel.addPropertyChangeListener(this);
    }

    /**
     * Sets what happens when the user presses the button in the dialog while not attending
     * (the button says Join).
     *
     * @param action receives the id of the event shown; until one is set the button is disabled
     *               while the user is not attending
     */
    public void setJoinAction(IntConsumer action) {
        eventView.setJoinAction(action);
    }

    /**
     * Sets what happens when the user presses the button in the dialog while attending
     * (the button says Leave).
     *
     * @param action receives the id of the event shown; until one is set the button is disabled
     *               while the user is attending
     */
    public void setLeaveAction(IntConsumer action) {
        eventView.setLeaveAction(action);
    }

    /**
     * Sets what happens when the author confirms deleting the event in the dialog.
     *
     * @param action receives the id of the event shown; until one is set Delete is disabled
     */
    public void setDeleteAction(IntConsumer action) {
        eventView.setDeleteAction(action);
    }

    /**
     * Sets what happens when the author saves changes to the event in the dialog.
     *
     * @param action receives the id of the event shown and the details chosen; until one is set
     *               Edit is disabled
     */
    public void setEditAction(EventEditAction action) {
        eventView.setEditAction(action);
    }

    @Override
    public void propertyChange(PropertyChangeEvent evt) {
        if (viewModel.getState().isOpen()) {
            // Drawn here as well as by the view's own listener, so the content is right
            // whatever order the two were registered in.
            eventView.refresh();
            if (dialog != null) {
                // An edit can rename the event while the dialog is open.
                dialog.setTitle(viewModel.getState().getName());
            }
            if (!showing) {
                showing = true;
                try {
                    showModal();
                }
                finally {
                    showing = false;
                }
            }
        }
        else {
            close();
        }
    }

    /**
     * Shows the dialog and waits until it is closed. A test replaces this, because a window cannot
     * be made without a display.
     */
    void showModal() {
        final Window owner = SwingUtilities.getWindowAncestor(anchor);
        dialog = new JDialog(owner, viewModel.getState().getName(), Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        dialog.setContentPane(eventView);
        dialog.getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), CLOSE_KEY);
        dialog.getRootPane().getActionMap().put(CLOSE_KEY, new AbstractAction() {
            private static final long serialVersionUID = 1L;

            @Override
            public void actionPerformed(ActionEvent event) {
                close();
            }
        });
        dialog.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent event) {
                viewModel.getState().setOpen(false);
            }
        });
        dialog.pack();
        dialog.setLocationRelativeTo(anchor);
        dialog.setVisible(true);
    }

    /**
     * Closes the dialog. The state is marked closed by the window closing, or here when there is
     * no window.
     */
    public void close() {
        viewModel.getState().setOpen(false);
        if (dialog != null) {
            dialog.dispose();
            dialog = null;
        }
    }
}
