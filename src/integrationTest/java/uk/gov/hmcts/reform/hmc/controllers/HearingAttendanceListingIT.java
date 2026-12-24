package uk.gov.hmcts.reform.hmc.controllers;

import com.azure.messaging.servicebus.ServiceBusReceivedMessage;
import com.azure.messaging.servicebus.ServiceBusReceivedMessageContext;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.tomakehurst.wiremock.client.WireMock;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;
import uk.gov.hmcts.reform.hmc.BaseTest;
import uk.gov.hmcts.reform.hmc.config.MessageType;
import uk.gov.hmcts.reform.hmc.service.InboundQueueService;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.stubFor;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static uk.gov.hmcts.reform.hmc.data.SecurityUtils.SERVICE_AUTHORIZATION;

@TestPropertySource(properties = "hearing-attendance.authorised-services=reader_service")
@Sql(scripts = {"classpath:sql/delete-hearing-tables.sql", "classpath:sql/insert-hearing-attendance.sql"})
class HearingAttendanceListingIT extends BaseTest {
    // Listings are saved by HMC's own code, as it adds an entry for the whole hearing to those for each day.

    private static final String CASE_REF = "9999000000000046";
    private static final long HEARING_ID = 2000000008L;
    private static final LocalDate TODAY = LocalDate.now();

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private InboundQueueService inboundQueueService;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    private int listings;

    @BeforeEach
    void setUp() {
        stubFor(WireMock.get("/cases/" + CASE_REF).willReturn(okJson("{\"id\":\"" + CASE_REF + "\"}")));
    }

    @Test
    void shouldGiveOneDayWithOneSessionOnce() throws Exception {
        list(whole(7, 7, "P10 INTER", "P11 VIDCVP"), session(7, 10, "P10 INTER", "P11 VIDCVP"));

        assertAnswer(true, day(7) + " P10");
    }

    @Test
    void shouldNotKnowWhenSomeoneRemoteInTheMorningIsInPersonInTheAfternoon() throws Exception {
        list(whole(7, 7, "P10 INTER", "P11 INTER"),
             session(7, 10, "P10 INTER", "P11 VIDCVP"), session(7, 14, "P11 INTER"));

        assertAnswer(false, day(7) + " P10");
    }

    @Test
    void shouldNotKnowWhenSomeoneRemoteEveryDayIsInPersonOnTheWholeHearingEntry() throws Exception {
        list(whole(7, 9, "P10 INTER", "P11 INTER"), session(7, 10, "P10 INTER", "P11 VIDCVP"),
             session(8, 10, "P10 INTER", "P11 VIDCVP"), session(9, 10, "P10 INTER", "P11 VIDCVP"));

        assertAnswer(false, day(7) + " P10", day(8) + " P10", day(9) + " P10");
    }

    @Test
    void shouldKnowWhenSomeoneInPersonOnADayIsRemoteOnTheWholeHearingEntry() throws Exception {
        list(whole(7, 7, "P10 INTER", "P11 VIDCVP"), session(7, 10, "P10 INTER", "P11 INTER"));

        assertAnswer(true, day(7) + " P10,P11");
    }

    @Test
    void shouldKnowWhenSomeoneInPersonOnAnyDayIsInPersonOnTheWholeHearingEntry() throws Exception {
        list(whole(-1, 7, "P10 INTER", "P11 INTER"),
             session(-1, 10, "P10 VIDCVP", "P11 INTER"), session(7, 10, "P10 INTER", "P11 VIDCVP"));

        assertAnswer(true, day(7) + " P10");
    }

    @Test
    void shouldGiveOnlyThoseDueOnTheDaysThatAreLeft() throws Exception {
        list(whole(-2, 1, "P10 INTER", "P11 INTER", "P12 INTER"),
             session(-2, 10, "P10 INTER"), session(-1, 10, "P11 INTER"), session(1, 10, "P12 INTER"));

        assertAnswer(true, day(1) + " P12");
    }

    @Test
    void shouldGiveDifferentPeopleOnEachOfThreeDays() throws Exception {
        list(whole(7, 9, "P10 INTER", "P11 INTER", "P12 INTER"),
             session(7, 10, "P10 INTER"), session(8, 10, "P11 INTER"), session(9, 10, "P12 INTER"));

        assertAnswer(true, day(7) + " P10", day(8) + " P11", day(9) + " P12");
    }

    @Test
    void shouldKnowWhenTheWholeHearingEntryGivesNoChannelForSomeoneRemote() throws Exception {
        list(whole(7, 7, "P10 INTER", "P11"), session(7, 10, "P10 INTER", "P11 VIDCVP"));

        assertAnswer(true, day(7) + " P10");
    }

    @Test
    void shouldNotKnowWhenAPastSessionWithSomeoneInPersonHasNoEnd() throws Exception {
        Map<String, Object> noEnd = session(-1, 10, "P10 INTER");
        noEnd.put("hearingEndTime", null);
        list(whole(-1, 7, "P10 INTER", "P11 INTER"), noEnd, session(7, 10, "P11 INTER"));

        assertAnswer(false, day(7) + " P11");
    }

    @Test
    void shouldKeepSomeoneOnlyInTheAfternoonSession() throws Exception {
        // HMC keeps only the earliest session's attendees for a day.
        list(whole(7, 7, "P10 INTER", "P11 INTER", "P12 VIDCVP"),
             session(7, 10, "P10 INTER"), session(7, 14, "P11 INTER", "P12 VIDCVP"));

        assertAnswer(true, day(7) + " P10", day(7) + " P11");
    }

    @Test
    void shouldIgnoreAWholeHearingEntryWithNoAttendees() throws Exception {
        list(whole(7, 8), session(7, 10, "P10 INTER"), session(8, 10, "P11 INTER"));

        assertAnswer(true, day(7) + " P10", day(8) + " P11");
    }

    @ParameterizedTest(name = "[{index}] whole-hearing entry has {0}, known {1}")
    @CsvSource({"P10 INTER, true", "P11 VIDCVP, true", "P11 INTER, false", "P11, false"})
    void shouldJudgeAWholeHearingEntryWithNoStartOnWhoItAdds(String attendee, boolean known) throws Exception {
        list(whole(null, null, attendee), session(7, 10, "P10 INTER"));

        assertAnswer(known, day(7) + " P10");
    }

    @Test
    void shouldUseTheWholeHearingEntryWhenThereAreNoSessions() throws Exception {
        list(whole(7, 7, "P10 INTER", "P11 VIDCVP"));

        assertAnswer(true, day(7) + " P10");
    }

    @Test
    void shouldNotKnowWhenTheOnlyEntryIsBlank() throws Exception {
        list(whole(null, null));
        assertAnswer(false);

        list(whole(7, 7));
        assertAnswer(false);
    }

    @Test
    void shouldFindTheWholeHearingEntryAfterAnUpdatedListing() throws Exception {
        list(whole(7, 7, "P10 INTER", "P12 INTER"), session(7, 10, "P10 INTER"));
        assertAnswer(true, day(7) + " P10", day(7) + " P12");

        list(whole(8, 9, "P10 VIDCVP", "P11 INTER"), session(8, 10, "P10 VIDCVP"), session(9, 10, "P11 INTER"));
        assertAnswer(true, day(9) + " P11");
    }

    @Test
    void shouldAlwaysSaveTheWholeHearingEntryLast() throws Exception {
        for (int days = 0; days <= 12; days++) {
            list(whole(1, 12, "P10 INTER"), IntStream.rangeClosed(1, days)
                .mapToObj(day -> session(13 - day, 10, "P10 INTER")).toArray(Map[]::new));
        }

        List<Long> responses = jdbcTemplate.queryForList(
            "select hearing_response_id from hearing_response where hearing_id = ?", Long.class, HEARING_ID);
        assertThat(responses).hasSize(13);
        List<Integer> sizes = new ArrayList<>();
        for (Long response : responses) {
            List<String> venues = jdbcTemplate.queryForList(
                "select venue_id from hearing_day_details where hearing_response_id = ? order by hearing_day_id",
                String.class, response);
            assertThat(venues.indexOf("whole")).isEqualTo(venues.size() - 1);
            sizes.add(venues.size());
        }
        assertThat(sizes).containsExactlyInAnyOrderElementsOf(IntStream.rangeClosed(1, 13).boxed().toList());
    }

    private void assertAnswer(boolean known, String... days) throws Exception {
        String body = mockMvc.perform(get("/hearingAttendance/" + CASE_REF + "?inPersonOnly=true")
                                          .header(SERVICE_AUTHORIZATION, generateDummyS2SToken("reader_service")))
            .andExpect(status().isOk())
            .andReturn().getResponse().getContentAsString();
        JsonNode hearing = null;
        for (JsonNode each : objectMapper.readTree(body).get("caseHearings")) {
            if (each.get("hearingID").asLong() == HEARING_ID) {
                hearing = each;
            }
        }
        List<String> actual = new ArrayList<>();
        for (JsonNode day : hearing.path("hearingDaySchedule")) {
            actual.add(day.get("hearingStartDateTime").asText().substring(0, 10) + " "
                           + String.join(",", day.get("attendees").findValuesAsText("partyID")));
        }
        assertThat(actual).containsExactlyInAnyOrder(days);
        assertThat(hearing.get("attendanceKnown").asBoolean()).isEqualTo(known);
    }

    @SafeVarargs
    private void list(Map<String, Object> whole, Map<String, Object>... sessions) throws Exception {
        Map<String, Object> hearing = new HashMap<>(whole);
        hearing.put("hearingCaseVersionId", 2);
        hearing.put("hearingCaseStatus", Map.of("code", "100"));
        hearing.put("hearingSessions", sessions);
        Map<String, Object> message = Map.of(
            "meta", Map.of("timestamp", LocalDateTime.of(2025, 1, 1, 0, 0).plusHours(listings++).toString(),
                           "transactionIdCaseHQ", "transaction"),
            "hearing", hearing);
        ServiceBusReceivedMessage received = mock(ServiceBusReceivedMessage.class);
        when(received.getApplicationProperties()).thenReturn(
            Map.of("hearing_id", String.valueOf(HEARING_ID), "message_type", MessageType.HEARING_RESPONSE));
        ServiceBusReceivedMessageContext context = mock(ServiceBusReceivedMessageContext.class);
        when(context.getMessage()).thenReturn(received);

        inboundQueueService.processMessage(objectMapper.valueToTree(message), context);
    }

    private static Map<String, Object> session(int day, int hour, String... attendees) {
        return entry(TODAY.plusDays(day).atTime(hour, 0), TODAY.plusDays(day).atTime(hour + 2, 0), "session",
                     attendees);
    }

    private static Map<String, Object> whole(Integer firstDay, Integer lastDay, String... attendees) {
        return entry(firstDay == null ? null : TODAY.plusDays(firstDay).atTime(10, 0),
                     lastDay == null ? null : TODAY.plusDays(lastDay).atTime(16, 0), "whole", attendees);
    }

    private static Map<String, Object> entry(LocalDateTime start, LocalDateTime end, String venue,
                                             String... attendees) {
        Map<String, Object> entry = new HashMap<>();
        entry.put("hearingStartTime", start == null ? null : start.toString());
        entry.put("hearingEndTime", end == null ? null : end.toString());
        entry.put("hearingVenue", Map.of("locationReferences", List.of(Map.of("key", "EPIMS", "value", venue))));
        entry.put("hearingRoom", Map.of("locationName", "room"));
        entry.put("hearingAttendees", Stream.of(attendees).map(attendee -> {
            String[] idAndChannel = attendee.split(" ");
            Map<String, Object> value = new HashMap<>(Map.of("entityId", idAndChannel[0]));
            if (idAndChannel.length > 1) {
                value.put("hearingChannel", Map.of("code", idAndChannel[1]));
            }
            return value;
        }).toList());
        return entry;
    }

    private static String day(int offset) {
        return TODAY.plusDays(offset).toString();
    }
}
