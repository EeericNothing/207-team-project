package interface_adapter;

/**
 * What the application calls itself.
 *
 * <p>It is written once rather than in each screen that mentions it. A name repeated
 * across files is a name that ends up spelled two ways, and this one appears both in
 * the window's title and in what the log-in screen says.</p>
 */
public final class ApplicationName {

    /**
     * The product name.
     *
     * <p>The application's reason to exist is finding the time a group is free, which
     * is the overlap of what its members are each available for.</p>
     */
    public static final String NAME = "Overlap";

    private ApplicationName() {
    }
}
