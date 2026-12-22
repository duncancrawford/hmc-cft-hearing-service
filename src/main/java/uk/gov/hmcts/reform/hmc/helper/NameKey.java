package uk.gov.hmcts.reform.hmc.helper;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * A name reduced to a key, so that case, accents, punctuation, a leading title and word order make no difference.
 */
public final class NameKey {

    private static final Set<String> TITLES = Set.of("mr", "mrs", "ms", "miss", "mx", "dr");
    // Letters that Unicode decomposition leaves whole.
    private static final Map<String, String> WHOLE_LETTERS = Map.of(
        "ø", "o", "ł", "l", "đ", "d", "ß", "ss", "æ", "ae", "œ", "oe", "þ", "th");
    // An apostrophe that Unicode counts as a letter.
    private static final int MODIFIER_APOSTROPHE = 0x02BC;

    private NameKey() {
    }

    /**
     * Gets the key for a name.
     *
     * @return the key, or an empty string when the name has no letters
     */
    public static String of(String firstName, String lastName) {
        List<String> words = Stream.of(firstName, lastName)
            .filter(Objects::nonNull)
            .flatMap(name -> Stream.of(name.split("(?U)\\s+")))
            .map(NameKey::normalise)
            .filter(word -> !word.isEmpty())
            .collect(Collectors.toCollection(ArrayList::new));
        while (words.size() > 2 && TITLES.contains(words.getFirst())) {
            words.removeFirst();
        }
        return words.stream().sorted().collect(Collectors.joining(" "));
    }

    private static String normalise(String word) {
        String lower = word.toLowerCase(Locale.ROOT);
        for (Map.Entry<String, String> letter : WHOLE_LETTERS.entrySet()) {
            lower = lower.replace(letter.getKey(), letter.getValue());
        }
        return Normalizer.normalize(lower, Normalizer.Form.NFKD).codePoints()
            .filter(letter -> Character.isLetter(letter) && letter != MODIFIER_APOSTROPHE)
            .collect(StringBuilder::new, StringBuilder::appendCodePoint, StringBuilder::append)
            .toString();
    }
}
