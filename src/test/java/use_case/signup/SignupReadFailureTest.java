package use_case.signup;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

import data_access.InMemoryUserDataAccessObject;
import data_access.PlainTextPasswordHasher;
import entity.CommonUserFactory;
import use_case.DataAccessException;

/** Read failures during validation must be presented, just like a failed account insert. */
class SignupReadFailureTest {
    @Test
    void usernameAndEmailLookupOutagesDoNotEscapeTheUseCase() {
        for (boolean failAtUsername : new boolean[]{true, false}) {
            final InMemoryUserDataAccessObject store = new InMemoryUserDataAccessObject() {
                @Override
                public boolean existsByName(String username) {
                    if (failAtUsername) {
                        throw new DataAccessException("offline");
                    }
                    return false;
                }

                @Override
                public boolean existsByEmail(String email) {
                    throw new DataAccessException("offline");
                }
            };
            final String[] failure = new String[1];
            final SignupOutputBoundary output = new SignupOutputBoundary() {
                @Override
                public void prepareSuccessView(SignupOutputData result) {
                    throw new AssertionError("An unavailable repository cannot create an account.");
                }

                @Override
                public void prepareFailView(String message) {
                    failure[0] = message;
                }

                @Override
                public void switchToLoginView() {
                    // Navigation is not part of this failure path.
                }
            };
            assertDoesNotThrow(() -> new SignupInteractor(store, output, new CommonUserFactory(),
                    new PlainTextPasswordHasher()).execute(
                            new SignupInputData("alice", "alice@example.com", "pw", "pw")));
            assertNotNull(failure[0]);
            assertNull(store.get("alice"));
        }
    }
}
