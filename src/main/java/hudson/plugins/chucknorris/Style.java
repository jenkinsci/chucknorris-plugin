/**
 * Copyright (c) 2009 Cliffano Subagio
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in
 * all copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN
 * THE SOFTWARE.
 */
package hudson.plugins.chucknorris;

import hudson.model.Result;
import java.util.Locale;

/**
 * This class provides various Chuck Norris' styles.
 * @author cliffano
 */
public enum Style {

    /**
     * A happy Chuck Norris showing a thumb up.
     */
    THUMB_UP,
    /**
     * An alert Chuck Norris with a martial arts stance.
     */
    ALERT,
    /**
     * A total bad ass Chuck Norris ready to give you a good ass whoopin'.
     */
    BAD_ASS,
    /**
     * A disappointed Chuck Norris, for builds that were aborted or never built.
     */
    DISAPPOINTED;

    /**
     * Gets the style corresponding to the build result.
     * @param result
     *            the build result
     * @return the style
     */
    public static final Style get(final Result result) {
        Style style;
        if (Result.FAILURE.equals(result)) {
            style = BAD_ASS;
        } else if (Result.SUCCESS.equals(result)) {
            style = THUMB_UP;
        } else if (Result.ABORTED.equals(result) || Result.NOT_BUILT.equals(result)) {
            style = DISAPPOINTED;
        } else {
            style = ALERT;
        }
        return style;
    }

    /**
     * Gets the CSS modifier class added to Chuck's image for this style, so the
     * image can be styled per build result.
     * @return the CSS class, e.g. {@code chuck-style--bad_ass}
     */
    public String getCssClass() {
        return "chuck-style--" + name().toLowerCase(Locale.ROOT);
    }

    /**
     * Gets the file name of Chuck's image for this style, under the plugin's
     * {@code images} directory.
     * @return the image file name, e.g. {@code bad_ass.png}
     */
    public String getImageFile() {
        return name().toLowerCase(Locale.ROOT) + ".png";
    }

    public String getAltText(Locale locale) {
        return switch (this) {
            case THUMB_UP -> Messages._Style_ThumbUp().toString(locale);
            case ALERT -> Messages._Style_Alert().toString(locale);
            case BAD_ASS -> Messages._Style_BadAss().toString(locale);
            case DISAPPOINTED -> Messages._Style_Disappointed().toString(locale);
        };
    }
}
