package uk.gov.hmcts.reform.hmc.helper;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;

class NameKeyTest {

    @ParameterizedTest(name = "[{index}] {0} {1} has key {2}")
    @CsvSource({
        "Ada, Example, ada example",
        "EXAMPLE, ada, ada example",
        "Zoë, Smith-Jones, smithjones zoe",
        "Łukasz, Møller, lukasz moller",
        "Mary Ann, O'Example, ann mary oexample",
        "Mary, OʼExample, mary oexample",
        "Mr Ada, Example, ada example",
        "Dr. Ada, Example, ada example",
        "Mr, Example, example mr",
        "ada\u00a0beth, Example, ada beth example",
        ", Example, example"
    })
    void shouldIgnoreCaseAccentsPunctuationTitleAndOrder(String firstName, String lastName, String expected) {
        assertEquals(expected, NameKey.of(firstName, lastName));
    }

    @Test
    void shouldBeEmptyWhenThereAreNoLetters() {
        assertEquals("", NameKey.of("-", "123"));
        assertEquals("", NameKey.of(null, null));
    }
}
