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
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.MissingResourceException;
import java.util.Properties;
import java.util.Random;
import java.util.ResourceBundle;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * {@link FactGenerator} provides Chuck Norris facts.
 * @author cliffano
 */
public class FactGenerator {

    private static final String BUNDLE_NAME = FactGenerator.class.getName();

    private static final String FALLBACK_KEY = "fact.fallback";

    private static final String DEFAULT_FALLBACK = "Chuck Norris can divide by zero.";

    private static final Random RANDOM = new Random();

    private static final int FACT_COUNT;

    /** The file that lists the fact keys picked for successful builds. */
    static final String SUCCESS_FILE = "FactGenerator.success.properties";

    /** The file that lists the fact keys picked for failed builds. */
    static final String FAILURE_FILE = "FactGenerator.failure.properties";

    /** The file that lists the fact keys picked for unstable builds. */
    static final String UNSTABLE_FILE = "FactGenerator.unstable.properties";

    /** The file that lists the fact keys picked for aborted builds. */
    static final String ABORTED_FILE = "FactGenerator.aborted.properties";

    private static final Pattern FACT_KEY = Pattern.compile("fact\\.(\\d{1,9})");

    /** Indexes of the facts listed in {@link #SUCCESS_FILE}, picked for successful builds. */
    private static final List<Integer> SUCCESS_FACTS;

    /** Indexes of the facts listed in {@link #FAILURE_FILE}, picked for failed builds. */
    private static final List<Integer> FAILURE_FACTS;

    /** Indexes of the facts listed in {@link #UNSTABLE_FILE}, picked for unstable builds. */
    private static final List<Integer> UNSTABLE_FACTS;

    /** Indexes of the facts listed in {@link #ABORTED_FILE}, picked for aborted builds. */
    private static final List<Integer> ABORTED_FACTS;

    static {
        int count;
        try {
            ResourceBundle bundle =
                    ResourceBundle.getBundle(BUNDLE_NAME, Locale.ENGLISH, FactGenerator.class.getClassLoader());
            count = Integer.parseInt(bundle.getString("fact.count"));
        } catch (MissingResourceException | NumberFormatException e) {
            count = 1;
        }
        FACT_COUNT = count;
        SUCCESS_FACTS = listedFacts(SUCCESS_FILE, FACT_COUNT);
        FAILURE_FACTS = listedFacts(FAILURE_FILE, FACT_COUNT);
        UNSTABLE_FACTS = listedFacts(UNSTABLE_FILE, FACT_COUNT);
        ABORTED_FACTS = listedFacts(ABORTED_FILE, FACT_COUNT);
    }

    /**
     * Reads the fact keys listed in a file next to the facts. The keys are the same in every language.
     * @param fileName the file name, e.g. {@link #SUCCESS_FILE}
     * @param factCount the number of facts
     * @return the indexes, in order, or an empty list if the file is missing or cannot be read
     */
    static List<Integer> listedFacts(String fileName, int factCount) {
        try (InputStream in = FactGenerator.class.getResourceAsStream(fileName)) {
            if (in == null) {
                return List.of();
            }
            Properties keys = new Properties();
            keys.load(new InputStreamReader(in, StandardCharsets.UTF_8));
            return listedFacts(keys, factCount);
        } catch (IOException e) {
            return List.of();
        }
    }

    /**
     * Lists the indexes of the fact keys ({@code fact.N}) in a set of properties, ignoring other keys and facts
     * beyond the count.
     * @param keys the properties whose keys name facts
     * @param factCount the number of facts
     * @return the indexes, in order
     */
    static List<Integer> listedFacts(Properties keys, int factCount) {
        TreeSet<Integer> indexes = new TreeSet<>();
        for (String key : keys.stringPropertyNames()) {
            Matcher m = FACT_KEY.matcher(key);
            if (m.matches()) {
                int index = Integer.parseInt(m.group(1));
                if (index < factCount) {
                    indexes.add(index);
                }
            }
        }
        return List.copyOf(indexes);
    }

    /**
     * Retrieves a random fact index, from all the facts.
     * @return a random index into the facts list
     */
    public int randomIndex() {
        return RANDOM.nextInt(FACT_COUNT);
    }

    /**
     * Retrieves a random fact index that matches the build result: a success, failure, unstable or aborted fact for a
     * build with that result, and any fact for other results. A build that is still running and has not failed yet
     * ({@code null} result) counts as successful, as it does for Chuck's image.
     * @param result the build result, or null while the build is running
     * @return a random index into the facts list
     */
    public int randomIndex(Result result) {
        return pick(factsFor(result), FACT_COUNT, RANDOM);
    }

    /**
     * Gets the indexes of the facts that match a build result.
     * @param result the build result, or null while the build is running
     * @return the indexes, or an empty list if any fact matches
     */
    static List<Integer> factsFor(Result result) {
        if (result == null || Result.SUCCESS.equals(result)) {
            return SUCCESS_FACTS;
        }
        if (Result.FAILURE.equals(result)) {
            return FAILURE_FACTS;
        }
        if (Result.UNSTABLE.equals(result)) {
            return UNSTABLE_FACTS;
        }
        return Result.ABORTED.equals(result) ? ABORTED_FACTS : List.of();
    }

    /**
     * Picks a fact index from the pool, or from all the facts when the pool is empty (no fact is listed for the
     * result).
     * @param pool the fact indexes to pick from
     * @param factCount the number of facts
     * @param random the random number generator
     * @return the fact index
     */
    static int pick(List<Integer> pool, int factCount, Random random) {
        return pool.isEmpty() ? random.nextInt(factCount) : pool.get(random.nextInt(pool.size()));
    }

    /**
     * Picks a custom fact, or none so that a built-in fact is used. Every fact is equally likely: with the built-in
     * facts mixed in, a custom fact is picked as often as any single built-in fact.
     * @param customFacts the custom facts
     * @param customFactsOnly true to pick only from the custom facts
     * @return the custom fact, or null to use a built-in fact
     */
    public String randomCustomFact(List<String> customFacts, boolean customFactsOnly) {
        return randomCustomFact(customFacts, customFactsOnly, RANDOM);
    }

    static String randomCustomFact(List<String> customFacts, boolean customFactsOnly, Random random) {
        if (customFacts.isEmpty()) {
            return null;
        }
        int builtIn = customFactsOnly ? 0 : FACT_COUNT;
        int pick = random.nextInt(builtIn + customFacts.size());
        return pick < builtIn ? null : customFacts.get(pick - builtIn);
    }

    /**
     * Retrieves a fact by index for the given locale. If there is no fact with that index (for example because
     * facts were removed in a later release), the localized fallback fact is returned instead.
     * @param index the fact index
     * @param locale the locale to use for lookup
     * @return the localized fact string
     */
    public static String getFact(int index, Locale locale) {
        ResourceBundle bundle;
        try {
            bundle = ResourceBundle.getBundle(
                    BUNDLE_NAME,
                    locale,
                    FactGenerator.class.getClassLoader(),
                    ResourceBundle.Control.getNoFallbackControl(ResourceBundle.Control.FORMAT_DEFAULT));
        } catch (MissingResourceException e) {
            return DEFAULT_FALLBACK;
        }
        try {
            return bundle.getString("fact." + index);
        } catch (MissingResourceException e) {
            return bundle.containsKey(FALLBACK_KEY) ? bundle.getString(FALLBACK_KEY) : DEFAULT_FALLBACK;
        }
    }

    static String dailyFact(LocalDate date, Locale locale) {
        long day = date.toEpochDay();
        int index = Math.floorMod(day, FACT_COUNT);

        return getFact(index, locale);
    }
}
