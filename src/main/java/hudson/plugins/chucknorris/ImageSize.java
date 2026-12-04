package hudson.plugins.chucknorris;

import java.util.Locale;

/**
 * How tall Chuck's image is on the build page and the job page, set under Manage Jenkins &gt; Appearance &gt; Chuck
 * Norris. The heights are in {@code chucknorris.css}.
 */
public enum ImageSize {

    /** Up to 160px high. */
    SMALL,
    /** Up to 268px high, the size used before this setting existed. */
    MEDIUM,
    /** Up to 400px high, the height of the artwork. */
    LARGE;

    /**
     * Gets the name shown in the image size list.
     * @return the display name
     */
    public String getDisplayName() {
        switch (this) {
            case SMALL:
                return Messages.ImageSize_Small();
            case LARGE:
                return Messages.ImageSize_Large();
            default:
                return Messages.ImageSize_Medium();
        }
    }

    /**
     * Gets the CSS modifier class added to Chuck's image for this size.
     * @return the CSS class, e.g. {@code chuck-image--large}
     */
    public String getCssClass() {
        return "chuck-image--" + name().toLowerCase(Locale.ROOT);
    }
}
