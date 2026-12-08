package interface_adapter.notify_event;

import use_case.notify_event.NotifyEventOutputBoundary;
import use_case.notify_event.NotifyEventOutputData;

/**
 * Presenter translating Use Case 16 notification outcomes into human-readable summaries.
 */
public final class NotifyEventPresenter implements NotifyEventOutputBoundary {

    private final NotifyEventViewModel viewModel;

    /**
     * Creates a presenter updating the given notification view model.
     *
     * @param viewModel the observable view model
     */
    public NotifyEventPresenter(NotifyEventViewModel viewModel) {
        this.viewModel = viewModel;
    }

    @Override
    public void present(NotifyEventOutputData outputData) {
        final NotifyEventState state = new NotifyEventState();
        state.setNotifiedCount(outputData.getNotifiedCount());
        state.setFailedAttendees(outputData.getFailedAttendees());
        state.setAllFailuresRecorded(outputData.isAllFailuresRecorded());
        state.setSummaryMessage(buildSummary(outputData));
        viewModel.setState(state);
        viewModel.firePropertyChanged();
    }

    private static String buildSummary(NotifyEventOutputData outputData) {
        if (outputData.getFailedAttendees().isEmpty()) {
            if (outputData.getNotifiedCount() == 0) {
                return "No other attendees needed to be notified.";
            }
            return "Notified " + outputData.getNotifiedCount() + " attendee(s).";
        }
        final String base = "Notified " + outputData.getNotifiedCount()
                + " attendee(s); could not notify attendee IDs " + outputData.getFailedAttendees().keySet() + ".";
        return outputData.isAllFailuresRecorded()
                ? base
                : base + " Some failures could not be written to the failure log.";
    }
}
