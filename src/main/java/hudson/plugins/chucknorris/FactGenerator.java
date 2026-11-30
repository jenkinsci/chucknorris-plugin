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
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.MissingResourceException;
import java.util.Random;
import java.util.ResourceBundle;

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

    /** Indexes of the facts tagged {@code fact.N.mood=success}, picked for successful builds. */
    private static final List<Integer> SUCCESS_FACTS;

    /** Indexes of the facts tagged {@code fact.N.mood=failure}, picked for failed builds. */
    private static final List<Integer> FAILURE_FACTS;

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
        ResourceBundle base;
        try {
            // The mood tags live in the base file only: a fact index means the same fact in every language.
            base = ResourceBundle.getBundle(
                    BUNDLE_NAME,
                    Locale.ROOT,
                    FactGenerator.class.getClassLoader(),
                    ResourceBundle.Control.getNoFallbackControl(ResourceBundle.Control.FORMAT_DEFAULT));
        } catch (MissingResourceException e) {
            base = null;
        }
        SUCCESS_FACTS = taggedFacts(base, "success", FACT_COUNT);
        FAILURE_FACTS = taggedFacts(base, "failure", FACT_COUNT);
    }

    /**
     * Lists the indexes of the facts tagged with the given mood.
     * @param bundle the facts, or null if they cannot be loaded
     * @param mood the mood, e.g. {@code success}
     * @param factCount the number of facts
     * @return the indexes, in order
     */
    static List<Integer> taggedFacts(ResourceBundle bundle, String mood, int factCount) {
        List<Integer> indexes = new ArrayList<>();
        if (bundle != null) {
            for (int i = 0; i < factCount; i++) {
                String key = "fact." + i + ".mood";
                if (bundle.containsKey(key) && mood.equals(bundle.getString(key).trim())) {
                    indexes.add(i);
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
     * Retrieves a random fact index that matches the build result: a success fact for a successful build, a failure
     * fact for a failed one, and any fact for other results. A build that is still running and has not failed yet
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
        return Result.FAILURE.equals(result) ? FAILURE_FACTS : List.of();
    }

    /**
     * Picks a fact index from the pool, or from all the facts when the pool is empty (no fact has the mood).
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
}
