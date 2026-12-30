package hudson.plugins.chucknorris;

import static org.junit.jupiter.api.Assertions.*;

import hudson.model.Result;
import java.io.IOException;
import java.io.InputStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import java.util.Random;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class FactGeneratorTest {

    private static final int EXPECTED_FACT_COUNT = 108;

    private FactGenerator generator;

    @BeforeEach
    void setUp() {
        generator = new FactGenerator();
    }

    @Test
    void testRandomIndexGivesAtLeast2Indices() {
        int lastIndex = -1;
        for (int i = 0; i < 1000000; i++) {
            int currIndex = generator.randomIndex();
            if (lastIndex >= 0 && lastIndex != currIndex) {
                return;
            }
            lastIndex = currIndex;
        }
        fail("randomIndex should give at least 2 different indices in 1000000 tries.");
    }

    @Test
    void testGetFactReturnsNonEmpty() {
        String fact = FactGenerator.getFact(0, Locale.ENGLISH);
        assertNotNull(fact, "Fact should not be null");
        assertFalse(fact.isEmpty(), "Fact should not be empty");
    }

    @Test
    void testGetFactReturnsItalian() {
        String englishFact = FactGenerator.getFact(0, Locale.ENGLISH);
        String italianFact = FactGenerator.getFact(0, Locale.ITALIAN);
        assertNotEquals(englishFact, italianFact, "Italian fact should differ from English");
    }

    @Test
    void testGetFactReturnsGerman() {
        String englishFact = FactGenerator.getFact(0, Locale.ENGLISH);
        String germanFact = FactGenerator.getFact(0, Locale.GERMAN);
        assertNotEquals(englishFact, germanFact, "German fact should differ from English");
    }

    @Test
    void testGetFactReturnsBrazilianPortuguese() {
        String englishFact = FactGenerator.getFact(0, Locale.ENGLISH);
        String brazilianFact = FactGenerator.getFact(0, Locale.forLanguageTag("pt-BR"));
        assertNotEquals(englishFact, brazilianFact, "Brazilian Portuguese fact should differ from English");
    }

    @Test
    void testGetFactReturnsEuropeanPortuguese() {
        String englishFact = FactGenerator.getFact(0, Locale.ENGLISH);
        String europeanFact = FactGenerator.getFact(0, Locale.forLanguageTag("pt-PT"));
        assertNotEquals(englishFact, europeanFact, "European Portuguese fact should differ from English");
        assertEquals(
                europeanFact,
                FactGenerator.getFact(0, Locale.forLanguageTag("pt")),
                "pt and pt-PT should both use the European Portuguese facts");
        assertNotEquals(
                europeanFact,
                FactGenerator.getFact(0, Locale.forLanguageTag("pt-BR")),
                "pt-BR should keep its own Brazilian Portuguese facts");
    }

    @Test
    void testGetFactReturnsChinese() {
        String englishFact = FactGenerator.getFact(0, Locale.ENGLISH);
        String chineseFact = FactGenerator.getFact(0, Locale.SIMPLIFIED_CHINESE);
        assertNotEquals(englishFact, chineseFact, "Chinese fact should differ from English");
    }

    @Test
    void testGetFactReturnsTraditionalChinese() {
        String englishFact = FactGenerator.getFact(0, Locale.ENGLISH);
        String traditionalChineseFact = FactGenerator.getFact(0, Locale.TRADITIONAL_CHINESE);
        assertNotEquals(englishFact, traditionalChineseFact, "Traditional Chinese fact should differ from English");
    }

    @Test
    void testGetFactReturnsRussian() {
        String englishFact = FactGenerator.getFact(0, Locale.ENGLISH);
        String russianFact = FactGenerator.getFact(0, Locale.forLanguageTag("ru"));
        assertNotEquals(englishFact, russianFact, "Russian fact should differ from English");
    }

    @Test
    void testGetFactReturnsSpanish() {
        String englishFact = FactGenerator.getFact(0, Locale.ENGLISH);
        String localizedFact = FactGenerator.getFact(0, Locale.forLanguageTag("es"));
        assertNotEquals(englishFact, localizedFact, "Spanish fact should differ from English");
    }

    @Test
    void testGetFactReturnsFrench() {
        String englishFact = FactGenerator.getFact(0, Locale.ENGLISH);
        String localizedFact = FactGenerator.getFact(0, Locale.FRENCH);
        assertNotEquals(englishFact, localizedFact, "French fact should differ from English");
    }

    @Test
    void testGetFactReturnsJapanese() {
        String englishFact = FactGenerator.getFact(0, Locale.ENGLISH);
        String localizedFact = FactGenerator.getFact(0, Locale.JAPANESE);
        assertNotEquals(englishFact, localizedFact, "Japanese fact should differ from English");
    }

    @Test
    void testGetFactReturnsDutch() {
        String englishFact = FactGenerator.getFact(0, Locale.ENGLISH);
        String localizedFact = FactGenerator.getFact(0, Locale.forLanguageTag("nl"));
        assertNotEquals(englishFact, localizedFact, "Dutch fact should differ from English");
    }

    @Test
    void testMissingFactFallsBackToEnglishFallback() {
        assertEquals("Chuck Norris can divide by zero.", FactGenerator.getFact(999, Locale.ENGLISH));
        assertEquals("Chuck Norris can divide by zero.", FactGenerator.getFact(-1, Locale.ENGLISH));
    }

    @ParameterizedTest
    @ValueSource(strings = {"de", "it", "pt", "pt-PT", "pt-BR", "ru", "zh-CN", "zh-TW", "es", "ja", "fr", "nl"})
    void testMissingFactFallsBackToLocalizedFallback(String languageTag) {
        Locale locale = Locale.forLanguageTag(languageTag);
        String fallback = FactGenerator.getFact(999, locale);
        assertNotEquals(
                FactGenerator.getFact(999, Locale.ENGLISH),
                fallback,
                "Fallback fact for " + languageTag + " should not be the English text");
    }

    @Test
    void testAllFactsLoaded() {
        java.util.Set<Integer> uniqueIndices = new java.util.HashSet<>();
        for (int i = 0; i < 10000000; i++) {
            uniqueIndices.add(generator.randomIndex());
            if (uniqueIndices.size() >= EXPECTED_FACT_COUNT) {
                return;
            }
        }
        fail("Expected " + EXPECTED_FACT_COUNT + " unique fact indices but only found " + uniqueIndices.size());
    }

    /**
     * Reads each properties file directly (not via ResourceBundle, which would silently fall back to English)
     * and checks that it declares the right fact.count and defines every fact.N key, written in ASCII only.
     */
    @ParameterizedTest
    @ValueSource(
            strings = {
                "FactGenerator.properties",
                "FactGenerator_de.properties",
                "FactGenerator_it.properties",
                "FactGenerator_pt.properties",
                "FactGenerator_pt_BR.properties",
                "FactGenerator_zh_CN.properties",
                "FactGenerator_zh_TW.properties",
                "FactGenerator_ru.properties",
                "FactGenerator_es.properties",
                "FactGenerator_ja.properties",
                "FactGenerator_fr.properties",
                "FactGenerator_nl.properties"
            })
    void testEveryLocaleFileIsComplete(String fileName) throws IOException {
        byte[] raw;
        try (InputStream in = FactGenerator.class.getResourceAsStream(fileName)) {
            assertNotNull(in, fileName + " should exist");
            raw = in.readAllBytes();
        }
        for (byte b : raw) {
            assertTrue(b >= 0, fileName + " must be ASCII; escape other characters as \\uXXXX");
        }

        Properties props = new Properties();
        props.load(new StringReader(new String(raw, StandardCharsets.US_ASCII)));
        assertEquals(String.valueOf(EXPECTED_FACT_COUNT), props.getProperty("fact.count"), fileName + " fact.count");
        for (int i = 0; i < EXPECTED_FACT_COUNT; i++) {
            String fact = props.getProperty("fact." + i);
            assertNotNull(fact, fileName + " is missing fact." + i);
            assertFalse(fact.isBlank(), fileName + " has an empty fact." + i);
        }
        assertNull(props.getProperty("fact." + EXPECTED_FACT_COUNT), fileName + " has facts beyond fact.count");
        for (String key : props.stringPropertyNames()) {
            assertFalse(key.endsWith(".mood"), fileName + " tags " + key + "; use the result files instead");
        }
    }

    /**
     * Every line of a result file is an existing fact key, under a comment with the fact's English text, and every
     * key is loaded.
     */
    @ParameterizedTest
    @ValueSource(
            strings = {
                FactGenerator.SUCCESS_FILE,
                FactGenerator.FAILURE_FILE,
                FactGenerator.UNSTABLE_FILE,
                FactGenerator.ABORTED_FILE
            })
    void everyListedFactExists(String fileName) throws IOException {
        Properties english = new Properties();
        try (InputStream in = FactGenerator.class.getResourceAsStream("FactGenerator.properties")) {
            english.load(in);
        }
        List<String> lines;
        try (InputStream in = FactGenerator.class.getResourceAsStream(fileName)) {
            assertNotNull(in, fileName + " should exist");
            lines = new String(in.readAllBytes(), StandardCharsets.US_ASCII)
                    .lines()
                    .toList();
        }
        Pattern key = Pattern.compile("fact\\.(\\d+)");
        Set<Integer> listed = new HashSet<>();
        String previous = "";
        for (String line : lines) {
            String trimmed = line.trim();
            if (!trimmed.isEmpty() && !trimmed.startsWith("#")) {
                Matcher m = key.matcher(trimmed);
                assertTrue(m.matches(), fileName + ": " + trimmed + " is not a fact key");
                int index = Integer.parseInt(m.group(1));
                assertTrue(index < EXPECTED_FACT_COUNT, fileName + ": " + trimmed + " has no fact");
                assertEquals("# " + english.getProperty(trimmed), previous, fileName + ": comment above " + trimmed);
                assertTrue(listed.add(index), fileName + " lists " + trimmed + " twice");
            }
            previous = trimmed;
        }
        assertEquals(
                listed.stream().sorted().toList(),
                FactGenerator.listedFacts(fileName, EXPECTED_FACT_COUNT),
                "every key is loaded");
    }

    @Test
    void everyListedResultHasItsOwnFacts() {
        Set<Integer> seen = new HashSet<>();
        for (Result result : new Result[] {Result.SUCCESS, Result.FAILURE, Result.UNSTABLE, Result.ABORTED}) {
            List<Integer> facts = FactGenerator.factsFor(result);
            // Enough facts that builds of any of these results get some variety.
            assertTrue(facts.size() >= 10, result + " facts: " + facts);
            for (int index : facts) {
                assertTrue(seen.add(index), "fact." + index + " is a " + result + " fact listed for two results");
            }
        }
        assertTrue(FactGenerator.factsFor(Result.SUCCESS).contains(7), "fact.7 (code that optimizes itself)");
        assertTrue(FactGenerator.factsFor(Result.FAILURE).contains(44), "fact.44 (a bug flees screaming)");
        assertTrue(FactGenerator.factsFor(Result.UNSTABLE).contains(102), "fact.102 (tests are afraid of Chuck)");
        assertTrue(FactGenerator.factsFor(Result.ABORTED).contains(105), "fact.105 (builds abort themselves)");
    }

    @Test
    void everyListedResultUsesItsOwnFile() {
        assertEquals(
                FactGenerator.listedFacts(FactGenerator.SUCCESS_FILE, EXPECTED_FACT_COUNT),
                FactGenerator.factsFor(Result.SUCCESS));
        assertEquals(
                FactGenerator.listedFacts(FactGenerator.FAILURE_FILE, EXPECTED_FACT_COUNT),
                FactGenerator.factsFor(Result.FAILURE));
        assertEquals(
                FactGenerator.listedFacts(FactGenerator.UNSTABLE_FILE, EXPECTED_FACT_COUNT),
                FactGenerator.factsFor(Result.UNSTABLE));
        assertEquals(
                FactGenerator.listedFacts(FactGenerator.ABORTED_FILE, EXPECTED_FACT_COUNT),
                FactGenerator.factsFor(Result.ABORTED));
    }

    @Test
    void aRunningBuildCountsAsSuccessful() {
        assertEquals(FactGenerator.factsFor(Result.SUCCESS), FactGenerator.factsFor(null));
    }

    @Test
    void aResultWithoutItsOwnFactsPicksAnyFact() {
        assertEquals(List.of(), FactGenerator.factsFor(Result.NOT_BUILT));
    }

    @Test
    void randomIndexPicksOnlyFactsThatMatchTheResult() {
        for (Result result : new Result[] {Result.SUCCESS, Result.FAILURE, Result.UNSTABLE, Result.ABORTED, null}) {
            List<Integer> pool = FactGenerator.factsFor(result);
            for (int i = 0; i < 1000; i++) {
                int index = generator.randomIndex(result);
                assertTrue(pool.contains(index), index + " is not a " + result + " fact");
            }
        }
    }

    @Test
    void randomIndexForANotBuiltBuildCanPickAnUnlistedFact() {
        Set<Integer> listed = new HashSet<>(FactGenerator.factsFor(Result.SUCCESS));
        listed.addAll(FactGenerator.factsFor(Result.FAILURE));
        listed.addAll(FactGenerator.factsFor(Result.UNSTABLE));
        listed.addAll(FactGenerator.factsFor(Result.ABORTED));
        for (int i = 0; i < 100000; i++) {
            int index = generator.randomIndex(Result.NOT_BUILT);
            assertTrue(index >= 0 && index < EXPECTED_FACT_COUNT);
            if (!listed.contains(index)) {
                return;
            }
        }
        fail("a build that was not built should pick from all the facts");
    }

    @Test
    void pickUsesThePool() {
        assertEquals(8, FactGenerator.pick(List.of(7, 8), EXPECTED_FACT_COUNT, fixed(1)));
    }

    @Test
    void pickFallsBackToAllFactsWhenNoFactHasTheMood() {
        assertEquals(101, FactGenerator.pick(List.of(), EXPECTED_FACT_COUNT, fixed(101)));
    }

    @Test
    void listedFactsReadsFactKeysInOrderAndIgnoresOtherKeys() {
        Properties keys = new Properties();
        keys.setProperty("fact.2", "");
        keys.setProperty("fact.0", "");
        keys.setProperty("fact.3", "");
        keys.setProperty("fact.99999999999", "");
        keys.setProperty("fact.1.mood", "success");
        keys.setProperty("fact.x", "");
        keys.setProperty("count", "");

        assertEquals(List.of(0, 2), FactGenerator.listedFacts(keys, 3), "fact.3 and beyond are not facts");
        assertEquals(List.of(), FactGenerator.listedFacts(new Properties(), 3));
    }

    @Test
    void listedFactsOfAMissingFileIsEmpty() {
        assertEquals(List.of(), FactGenerator.listedFacts("FactGenerator.missing.properties", EXPECTED_FACT_COUNT));
    }

    @Test
    void noCustomFactsMeansABuiltInFact() {
        assertNull(FactGenerator.randomCustomFact(List.of(), true, fixed(0)));
    }

    @Test
    void customOnlyAlwaysPicksACustomFact() {
        List<String> custom = List.of("First.", "Second.");

        assertEquals("First.", FactGenerator.randomCustomFact(custom, true, fixed(0)));
        assertEquals("Second.", FactGenerator.randomCustomFact(custom, true, fixed(1)));
    }

    @Test
    void mixedPicksComeFromOnePoolOfBuiltInAndCustomFacts() {
        List<String> custom = List.of("First.", "Second.");
        int[] bound = new int[1];
        Random last = new Random() {
            @Override
            public int nextInt(int b) {
                bound[0] = b;
                return b - 1;
            }
        };

        assertNull(FactGenerator.randomCustomFact(custom, false, fixed(EXPECTED_FACT_COUNT - 1)), "a built-in pick");
        assertEquals("First.", FactGenerator.randomCustomFact(custom, false, fixed(EXPECTED_FACT_COUNT)));
        assertEquals("Second.", FactGenerator.randomCustomFact(custom, false, last));
        assertEquals(EXPECTED_FACT_COUNT + 2, bound[0], "every built-in and custom fact is equally likely");
    }

    @Test
    void testDailyFactWrapsAfterLastFact() {
        LocalDate nextCycle = LocalDate.EPOCH.plusDays(EXPECTED_FACT_COUNT);
        assertEquals(
                FactGenerator.getFact(EXPECTED_FACT_COUNT - 1, Locale.ENGLISH),
                FactGenerator.dailyFact(nextCycle.minusDays(1), Locale.ENGLISH));
        assertEquals(FactGenerator.getFact(0, Locale.ENGLISH), FactGenerator.dailyFact(nextCycle, Locale.ENGLISH));
    }

    @Test
    void testDailyFactChangesOnNextDay() {
        LocalDate date = LocalDate.EPOCH;

        assertEquals(FactGenerator.getFact(0, Locale.ENGLISH), FactGenerator.dailyFact(date, Locale.ENGLISH));

        assertEquals(
                FactGenerator.getFact(1, Locale.ENGLISH), FactGenerator.dailyFact(date.plusDays(1), Locale.ENGLISH));
    }

    @Test
    void testDailyFactRespectsLocale() {
        LocalDate date = LocalDate.EPOCH;

        assertEquals(FactGenerator.getFact(0, Locale.ITALIAN), FactGenerator.dailyFact(date, Locale.ITALIAN));
    }

    @ParameterizedTest
    @ValueSource(strings = {"de", "es", "fr", "it", "ja", "nl", "pt", "pt-BR", "ru", "zh-CN", "zh-TW"})
    void successAndFailureFactsAreTranslated(String languageTag) {
        Locale locale = Locale.forLanguageTag(languageTag);
        for (Result result : List.of(Result.SUCCESS, Result.FAILURE)) {
            for (int index : FactGenerator.factsFor(result)) {
                assertNotEquals(
                        FactGenerator.getFact(index, Locale.ENGLISH),
                        FactGenerator.getFact(index, locale),
                        "fact." + index + " (" + result + ") is not translated to " + languageTag);
            }
        }
    }

    private static Random fixed(int value) {
        return new Random() {
            @Override
            public int nextInt(int bound) {
                assertTrue(value < bound, value + " is outside the pool of " + bound);
                return value;
            }
        };
    }
}
