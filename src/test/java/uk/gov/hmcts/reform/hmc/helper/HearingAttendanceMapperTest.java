package uk.gov.hmcts.reform.hmc.helper;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import uk.gov.hmcts.reform.hmc.data.CaseHearingRequestEntity;
import uk.gov.hmcts.reform.hmc.data.HearingAttendeeDetailsEntity;
import uk.gov.hmcts.reform.hmc.data.HearingChannelsEntity;
import uk.gov.hmcts.reform.hmc.data.HearingDayDetailsEntity;
import uk.gov.hmcts.reform.hmc.data.HearingEntity;
import uk.gov.hmcts.reform.hmc.data.HearingPartyEntity;
import uk.gov.hmcts.reform.hmc.data.HearingResponseEntity;
import uk.gov.hmcts.reform.hmc.data.IndividualDetailEntity;
import uk.gov.hmcts.reform.hmc.domain.model.enums.HearingStatus;
import uk.gov.hmcts.reform.hmc.model.Attendee;
import uk.gov.hmcts.reform.hmc.model.PartyType;
import uk.gov.hmcts.reform.hmc.model.hearingattendance.AttendanceHearing;
import uk.gov.hmcts.reform.hmc.model.hearingattendance.HearingAttendanceResponse;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HearingAttendanceMapperTest {

    private static final String CASE_REF = "9999000000000012";
    private static final LocalDateTime TODAY = LocalDateTime.parse("2021-07-01T12:00:00");

    private HearingAttendanceMapper mapper = mapperAt("2021-07-01T12:00:00Z");

    @ParameterizedTest(name = "[{index}] status {0}")
    @EnumSource(value = HearingStatus.class, names = {"CANCELLED", "CLOSED", "COMPLETED", "ADJOURNED"})
    void shouldGiveIdAndStatusOnlyWhenHearingWillNotTakePlace(HearingStatus status) {
        assertIdAndStatusOnly(map(hearing(1L, status.name(), TODAY, "INTER", "P1")), status.name());
    }

    @ParameterizedTest(name = "[{index}] status {0}")
    @EnumSource(value = HearingStatus.class, mode = EnumSource.Mode.EXCLUDE,
        names = {"CANCELLED", "CLOSED", "COMPLETED", "ADJOURNED"})
    void shouldGivePeopleForEveryOtherStatus(HearingStatus status) {
        assertEquals(1, map(hearing(1L, status.name(), TODAY, "INTER", "P1")).getPartyDetails().size());
    }

    @Test
    void shouldIncludeTodayAndLeaveOutYesterday() {
        assertEquals(1, map(hearing(1L, "LISTED", TODAY, "INTER", "P1")).getHearingDaySchedule().size());

        CaseHearingRequestEntity yesterday = hearing(1L, "LISTED", TODAY.minusDays(1), "INTER", "P1");
        response(yesterday).getHearingDayDetails().get(0).setEndDateTime(TODAY.minusDays(1));
        assertIdAndStatusOnly(map(yesterday), "AWAITING_ACTUALS");
    }

    @ParameterizedTest(name = "[{index}] own channel {0}, hearing channel {1}, in person {2}")
    @CsvSource({
        "INTER, VID, true",
        "' inter ', VID, true",
        "VIDCVP, INTER, false",
        ", INTER, true",
        "' ', INTER, true",
        ", VID, false",
        ", , false"
    })
    void shouldUseOwnChannelThenHearingChannel(String ownChannel, String hearingChannel, boolean inPerson) {
        CaseHearingRequestEntity entity = hearing(1L, "LISTED", TODAY, ownChannel, "P1");
        entity.setHearingChannels(hearingChannel == null ? null : channels(hearingChannel));

        AttendanceHearing hearing = map(entity);

        assertEquals(inPerson, !hearing.getHearingDaySchedule().isEmpty());
        assertEquals(inPerson, !hearing.getPartyDetails().isEmpty());
        if (inPerson) {
            assertEquals("INTER",
                         hearing.getHearingDaySchedule().get(0).getAttendees().get(0).getHearingSubChannel());
        }
    }

    @ParameterizedTest(name = "[{index}] own channel {0}, hearing channels {1}, type {2}, known {3}")
    @CsvSource({
        "INTER, VID, INTER, true",
        "' vidcvp ', INTER, VIDCVP, true",
        ", INTER VID, INTER, true",
        "' ', VID, VID, true",
        ", TEL VID, , true",
        ", , , false"
    })
    void shouldGiveEveryoneWithTheirAttendanceTypeUnlessAskedForInPersonOnly(String ownChannel, String hearingChannels,
                                                                             String type, boolean known) {
        CaseHearingRequestEntity entity = hearing(1L, "LISTED", TODAY, ownChannel, "P1");
        entity.setHearingChannels(hearingChannels == null ? null
            : Stream.of(hearingChannels.split(" ")).flatMap(channel -> channels(channel).stream()).toList());

        AttendanceHearing everyone = mapEveryone(entity);

        assertEquals(List.of("P1"), attendeeIds(everyone, 0));
        assertEquals(type, everyone.getHearingDaySchedule().get(0).getAttendees().get(0).getHearingSubChannel());
        assertEquals("P1", everyone.getPartyDetails().get(0).getPartyId());
        assertEquals(known, everyone.isAttendanceKnown());
        assertEquals("INTER".equals(type), !map(entity).getHearingDaySchedule().isEmpty());
    }

    @Test
    void shouldAddSomeoneRemoteWhoIsOnlyOnTheWholeHearingEntryUnlessAskedForInPersonOnly() {
        CaseHearingRequestEntity entity = hearing(1L, "LISTED", TODAY, "INTER", "P1", "P2");
        response(entity).setHearingDayDetails(savedInOrder(
            day(TODAY, attendee("P1", "INTER")), day(TODAY, attendee("P1", "INTER"), attendee("P2", "VIDCVP"))));

        AttendanceHearing everyone = mapEveryone(entity);

        assertEquals(List.of("P2"), attendeeIds(everyone, 1));
        assertEquals(1, map(entity).getHearingDaySchedule().size());
    }

    @Test
    void shouldNotKnowEveryoneWhenARemoteHearingListsNobodyOrARemotePersonsEntryMayNotBeOver() {
        CaseHearingRequestEntity nobody = hearing(1L, "LISTED", TODAY, "INTER", "P1");
        nobody.setHearingChannels(channels("VID"));
        response(nobody).setHearingDayDetails(List.of(day(TODAY)));
        CaseHearingRequestEntity noEnd = hearing(1L, "LISTED", TODAY.minusDays(1), "VIDCVP", "P1");
        CaseHearingRequestEntity noName = hearing(1L, "LISTED", TODAY, "VIDCVP", "P1");
        noName.getHearingParties().get(0).setIndividualDetailEntity(null);

        for (CaseHearingRequestEntity entity : List.of(nobody, noEnd, noName)) {
            assertFalse(mapEveryone(entity).isAttendanceKnown());
            assertTrue(map(entity).isAttendanceKnown());
        }
    }

    @Test
    void shouldKeepAnAttendeeWhosePartyIsNotOnTheLatestRequest() {
        CaseHearingRequestEntity entity = hearing(1L, "LISTED", TODAY, "INTER", "P1");
        entity.setHearingParties(List.of());

        AttendanceHearing hearing = map(entity);

        assertEquals("P1", hearing.getHearingDaySchedule().get(0).getAttendees().get(0).getPartyId());
        assertTrue(hearing.getPartyDetails().isEmpty());
        assertFalse(hearing.isAttendanceKnown());
    }

    @ParameterizedTest(name = "[{index}] start {0}, now {1}, due {2}")
    @CsvSource({
        // Stored in UTC, so 23:00 in summer is midnight the next day in the UK.
        "2021-07-01T23:00:00, 2021-07-02T22:59:00Z, true",
        "2021-07-01T23:00:00, 2021-07-02T23:00:00Z, false",
        "2021-07-01T10:00:00, 2021-07-01T22:59:00Z, true",
        "2021-07-01T10:00:00, 2021-07-01T23:00:00Z, false",
        "2021-01-10T23:00:00, 2021-01-10T23:59:00Z, true",
        "2021-01-10T23:00:00, 2021-01-11T00:00:00Z, false"
    })
    void shouldCompareUkDates(LocalDateTime start, String now, boolean due) {
        mapper = mapperAt(now);

        CaseHearingRequestEntity entity = hearing(1L, "LISTED", start, "INTER", "P1");
        response(entity).getHearingDayDetails().get(0).setEndDateTime(start);

        AttendanceHearing hearing = map(entity);

        assertEquals(due, !hearing.getHearingDaySchedule().isEmpty());
        assertTrue(hearing.isAttendanceKnown());
    }

    @ParameterizedTest(name = "[{index}] started yesterday, ends {0}, due {1}")
    @CsvSource({"2021-07-02T16:00:00, true", "2021-07-01T09:00:00, true", "2021-06-30T23:00:00, true",
        "2021-06-30T22:59:00, false"})
    void shouldKeepADayRowUntilItsEndDateHasPassed(LocalDateTime end, boolean due) {
        CaseHearingRequestEntity entity = hearing(1L, "LISTED", TODAY.minusDays(1), "INTER", "P1");
        response(entity).getHearingDayDetails().get(0).setEndDateTime(end);

        assertEquals(due, !map(entity).getHearingDaySchedule().isEmpty());
    }

    @ParameterizedTest(name = "[{index}] started {0} days ago with no end, channel {1}, known {2}")
    @CsvSource({"1, INTER, false", "1, , false", "1, VIDCVP, true", "0, INTER, true"})
    void shouldSayWhenAnEntryWithNoEndMayNotBeOver(int daysAgo, String channel, boolean known) {
        AttendanceHearing hearing = map(hearing(1L, "LISTED", TODAY.minusDays(daysAgo), channel, "P1"));

        assertEquals(known, hearing.isAttendanceKnown());
        assertEquals(daysAgo > 0, hearing.getHearingDaySchedule().isEmpty());
    }

    @Test
    void shouldUseTheLatestResponseOnly() {
        CaseHearingRequestEntity entity = hearing(1L, "LISTED", TODAY, "INTER", "P1", "P2");
        HearingResponseEntity newer = response(entity);
        HearingResponseEntity older = response(hearing(1L, "LISTED", TODAY, "INTER", "P2"));
        older.setRequestTimeStamp(newer.getRequestTimeStamp().minusHours(1));
        newer.setHearingDayDetails(List.of(day(TODAY, attendee("P1", "INTER"))));
        entity.getHearing().setHearingResponses(List.of(older, newer));

        AttendanceHearing hearing = map(entity);

        assertEquals(List.of("P1"), attendeeIds(hearing, 0));
        assertEquals(1, hearing.getPartyDetails().size());
    }

    @Test
    void shouldGiveDaysInDateOrderWithOnlyThoseInPersonOnEach() {
        CaseHearingRequestEntity entity = hearing(1L, "LISTED", TODAY, "INTER", "P1", "P2");
        response(entity).setHearingDayDetails(savedInOrder(
            day(TODAY.plusDays(1), attendee("P1", "VIDCVP"), attendee("P2", "INTER")),
            day(TODAY, attendee("P1", "INTER"), attendee("P2", "INTER")),
            day(TODAY, attendee("P1", "INTER"), attendee("P2", "INTER"))));

        AttendanceHearing hearing = map(entity);

        assertEquals(TODAY, hearing.getHearingDaySchedule().get(0).getHearingStartDateTime());
        assertEquals(List.of("P1", "P2"), attendeeIds(hearing, 0));
        assertEquals(List.of("P2"), attendeeIds(hearing, 1));
        assertEquals(2, hearing.getHearingDaySchedule().size());
        assertTrue(hearing.isAttendanceKnown());
    }

    @ParameterizedTest(name = "[{index}] answered request {0}, latest request {1}, in person {2}")
    @CsvSource({"INTER, VID, true", "VID, INTER, false"})
    void shouldTakeTheHearingChannelFromTheRequestTheResponseAnswers(String answered, String latest, boolean inPerson) {
        CaseHearingRequestEntity entity = hearing(1L, "UPDATE_REQUESTED", TODAY, null, "P1");
        entity.setVersionNumber(2);
        entity.setHearingChannels(channels(latest));
        CaseHearingRequestEntity answeredRequest = new CaseHearingRequestEntity();
        answeredRequest.setVersionNumber(1);
        answeredRequest.setHearingChannels(channels(answered));
        entity.getHearing().setCaseHearingRequests(List.of(entity, answeredRequest));

        AttendanceHearing hearing = map(entity);

        assertEquals(inPerson, !hearing.getHearingDaySchedule().isEmpty());
        assertTrue(hearing.isAttendanceKnown());
    }

    @ParameterizedTest(name = "[{index}] status {0}, known {1}")
    @CsvSource({
        "HEARING_REQUESTED, true", "AWAITING_LISTING, true", "CANCELLED, true", "CLOSED, true", "COMPLETED, true",
        "ADJOURNED, true", "LISTED, false", "UPDATE_REQUESTED, false", "UPDATE_SUBMITTED, false",
        "CANCELLATION_REQUESTED, false", "CANCELLATION_SUBMITTED, false", "EXCEPTION, false"
    })
    void shouldSayWhetherNoDaysMeansNobodyIsDue(String status, boolean known) {
        CaseHearingRequestEntity noResponse = hearing(1L, status, TODAY, "INTER", "P1");
        noResponse.getHearing().setHearingResponses(null);
        CaseHearingRequestEntity noDays = hearing(1L, status, TODAY, "INTER", "P1");
        response(noDays).setHearingDayDetails(List.of());
        CaseHearingRequestEntity noStart = hearing(1L, status, null, "INTER", "P1");

        for (CaseHearingRequestEntity entity : List.of(noResponse, noDays, noStart)) {
            AttendanceHearing hearing = map(entity);
            assertEquals(known, hearing.isAttendanceKnown());
            assertTrue(hearing.getHearingDaySchedule().isEmpty());
        }
    }

    @Test
    void shouldGiveTheKnownDaysWhenTheWholeHearingEntryHasNoStart() {
        CaseHearingRequestEntity entity = hearing(1L, "LISTED", TODAY, "INTER", "P1");
        response(entity).setHearingDayDetails(
            savedInOrder(day(TODAY, attendee("P1", "INTER")), day(null, attendee("P2", "INTER"))));

        AttendanceHearing hearing = map(entity);

        assertEquals("LISTED", hearing.getHmcStatus());
        assertEquals(List.of("P1"), attendeeIds(hearing, 0));
        assertFalse(hearing.isAttendanceKnown());
    }

    @ParameterizedTest(name = "[{index}] hearing channel {0}, daily {1}, whole hearing {2}, known {3}")
    @CsvSource({
        "INTER, VIDCVP, , true",
        "VID, VIDCVP, , true",
        "INTER, VIDCVP, INTER, false",
        "VID, , INTER, false"
    })
    void shouldOnlyCountAStatedInPersonChannelAsDisagreeing(String hearingChannel, String daily, String whole,
                                                            boolean known) {
        CaseHearingRequestEntity entity = hearing(1L, "LISTED", TODAY, "INTER", "P1", "P2");
        entity.setHearingChannels(channels(hearingChannel));
        response(entity).setHearingDayDetails(savedInOrder(
            day(TODAY, attendee("P1", "INTER"), attendee("P2", daily)), day(TODAY, attendee("P2", whole))));

        AttendanceHearing hearing = map(entity);

        assertEquals(List.of("P1"), attendeeIds(hearing, 0));
        assertEquals(1, hearing.getHearingDaySchedule().size());
        assertEquals(known, hearing.isAttendanceKnown());
    }

    @Test
    void shouldNotMatchAttendeesWithNoPartyIdBetweenEntries() {
        CaseHearingRequestEntity entity = hearing(1L, "LISTED", TODAY, "INTER", "P1");
        response(entity).setHearingDayDetails(savedInOrder(
            day(TODAY, attendee("P1", "INTER"), attendee(null, "VIDCVP")), day(TODAY, attendee(null, "INTER"))));

        AttendanceHearing hearing = map(entity);

        assertEquals(2, hearing.getHearingDaySchedule().size());
        assertFalse(hearing.isAttendanceKnown());
    }

    @ParameterizedTest(name = "[{index}] hearing channel {0}, known {1}")
    @CsvSource({"INTER, false", ", false", "VID, true"})
    void shouldSayWhetherAnEmptyAttendeeListMeansNobodyIsDue(String hearingChannel, boolean known) {
        CaseHearingRequestEntity entity = hearing(1L, "LISTED", TODAY, "INTER", "P1");
        entity.setHearingChannels(hearingChannel == null ? null : channels(hearingChannel));
        response(entity).setHearingDayDetails(List.of(day(TODAY)));

        assertEquals(known, map(entity).isAttendanceKnown());
    }

    @ParameterizedTest
    @CsvSource({"INTER, false", "VID, true"})
    void shouldNotKnowWhenAnEmptyAttendeeListMayNotBeOver(String hearingChannel, boolean known) {
        CaseHearingRequestEntity entity = hearing(1L, "LISTED", TODAY, "INTER", "P1");
        entity.setHearingChannels(channels(hearingChannel));
        HearingDayDetailsEntity noEnd = day(TODAY.minusDays(1));
        noEnd.setEndDateTime(null);
        response(entity).setHearingDayDetails(List.of(noEnd));

        assertEquals(known, map(entity).isAttendanceKnown());
        assertFalse(mapEveryone(entity).isAttendanceKnown());
    }

    @Test
    void shouldIgnoreAnEmptyAttendeeListOnADayThatHasPassed() {
        CaseHearingRequestEntity entity = hearing(1L, "LISTED", TODAY, "INTER", "P1");
        entity.setHearingChannels(channels("INTER"));
        HearingDayDetailsEntity passed = day(TODAY.minusDays(1));
        passed.setEndDateTime(TODAY.minusDays(1).plusHours(1));
        response(entity).setHearingDayDetails(
            savedInOrder(passed, day(TODAY, attendee("P1", "INTER")), day(TODAY.minusDays(1))));

        assertTrue(map(entity).isAttendanceKnown());
    }

    @Test
    void shouldSayWhenAnAttendeeHasNoChannelAnywhere() {
        CaseHearingRequestEntity entity = hearing(1L, "LISTED", TODAY, "INTER", "P1", "P2");
        response(entity).setHearingDayDetails(
            List.of(day(TODAY, attendee("P1", "INTER"), attendee("P2", null))));

        AttendanceHearing hearing = map(entity);

        assertEquals(List.of("P1"), attendeeIds(hearing, 0));
        assertFalse(hearing.isAttendanceKnown());
    }

    @Test
    void shouldSayWhenTheWholeHearingEntryAddsSomeoneWithNoChannelAnywhere() {
        CaseHearingRequestEntity entity = hearing(1L, "LISTED", TODAY, "INTER", "P1", "P2");
        response(entity).setHearingDayDetails(
            savedInOrder(day(TODAY, attendee("P1", "INTER")), day(TODAY, attendee("P1", null), attendee("P2", null))));

        AttendanceHearing hearing = map(entity);

        assertEquals(1, hearing.getHearingDaySchedule().size());
        assertFalse(hearing.isAttendanceKnown());
    }

    @Test
    void shouldSayWhenSomeoneDueHasNoPartyIdOrNoName() {
        CaseHearingRequestEntity noId = hearing(1L, "LISTED", TODAY, "INTER", "P1");
        response(noId).setHearingDayDetails(
            List.of(day(TODAY, attendee("P1", "INTER"), attendee(null, "INTER"))));
        CaseHearingRequestEntity noName = hearing(2L, "LISTED", TODAY, "INTER", "P1");
        noName.getHearingParties().get(0).setIndividualDetailEntity(null);

        assertFalse(map(noId).isAttendanceKnown());
        assertFalse(map(noName).isAttendanceKnown());
    }

    @ParameterizedTest(name = "[{index}] {0}")
    @EnumSource(PartyType.class)
    void shouldGiveThePartyRole(PartyType partyType) {
        CaseHearingRequestEntity entity = hearing(1L, "LISTED", TODAY, "INTER", "P1");
        entity.getHearingParties().get(0).setPartyType(partyType);
        entity.getHearingParties().get(0).setPartyRoleType("APPL");

        assertEquals("APPL", map(entity).getPartyDetails().get(0).getPartyRole());
    }

    @Test
    void shouldMarkANameSharedWithSomeoneOnAPastRemoteHearing() {
        CaseHearingRequestEntity other = hearing(2L, "COMPLETED", TODAY.minusDays(1), "VIDCVP", "P2");

        assertTrue(mapAll(hearing(1L, "LISTED", TODAY, "INTER", "P1"), other).getCaseHearings().get(1)
                       .getPartyDetails().get(0).getNameShared());
    }

    @Test
    void shouldNotMarkANameSharedWhenThePartyIsTheSame() {
        CaseHearingRequestEntity other = hearing(2L, "COMPLETED", TODAY.minusDays(1), "VIDCVP", "P1");

        assertFalse(mapAll(hearing(1L, "LISTED", TODAY, "INTER", "P1"), other).getCaseHearings().get(1)
                        .getPartyDetails().get(0).getNameShared());
    }

    @Test
    void shouldNotMarkNamesWithNoLettersAsShared() {
        CaseHearingRequestEntity first = hearing(1L, "LISTED", TODAY, "INTER", "P1");
        CaseHearingRequestEntity second = hearing(2L, "LISTED", TODAY, "INTER", "P2");
        List.of(first, second).forEach(entity -> {
            entity.getHearingParties().get(0).getIndividualDetailEntity().setFirstName("-");
            entity.getHearingParties().get(0).getIndividualDetailEntity().setLastName("1");
        });

        mapAll(first, second).getCaseHearings()
            .forEach(hearing -> assertFalse(hearing.getPartyDetails().get(0).getNameShared()));
    }

    private static HearingAttendanceMapper mapperAt(String now) {
        return new HearingAttendanceMapper(Clock.fixed(Instant.parse(now), ZoneOffset.UTC));
    }

    private static HearingResponseEntity response(CaseHearingRequestEntity entity) {
        return entity.getHearing().getHearingResponses().get(0);
    }

    private static List<String> attendeeIds(AttendanceHearing hearing, int day) {
        return hearing.getHearingDaySchedule().get(day).getAttendees().stream().map(Attendee::getPartyId).toList();
    }

    private static List<HearingChannelsEntity> channels(String type) {
        HearingChannelsEntity channel = new HearingChannelsEntity();
        channel.setHearingChannelType(type);
        return List.of(channel);
    }

    private static HearingAttendeeDetailsEntity attendee(String partyId, String channel) {
        HearingAttendeeDetailsEntity attendee = new HearingAttendeeDetailsEntity();
        attendee.setPartyId(partyId);
        attendee.setPartySubChannelType(channel);
        return attendee;
    }

    private static HearingDayDetailsEntity day(LocalDateTime start, HearingAttendeeDetailsEntity... attendees) {
        HearingDayDetailsEntity day = new HearingDayDetailsEntity();
        day.setStartDateTime(start);
        day.setHearingAttendeeDetails(List.of(attendees));
        return day;
    }

    private static List<HearingDayDetailsEntity> savedInOrder(HearingDayDetailsEntity... days) {
        for (int i = 0; i < days.length; i++) {
            days[i].setHearingDayId((long) i);
        }
        return List.of(days);
    }

    private AttendanceHearing map(CaseHearingRequestEntity entity) {
        return mapAll(entity).getCaseHearings().get(0);
    }

    private HearingAttendanceResponse mapAll(CaseHearingRequestEntity... entities) {
        return mapper.toHearingAttendanceResponse(CASE_REF, List.of(entities), true);
    }

    private AttendanceHearing mapEveryone(CaseHearingRequestEntity entity) {
        return mapper.toHearingAttendanceResponse(CASE_REF, List.of(entity), false).getCaseHearings().get(0);
    }

    private void assertIdAndStatusOnly(AttendanceHearing hearing, String status) {
        assertEquals(1L, hearing.getHearingId());
        assertEquals(status, hearing.getHmcStatus());
        assertNull(hearing.getHmctsServiceCode());
        assertNull(hearing.getCaseDeepLink());
        assertTrue(hearing.getHearingDaySchedule().isEmpty());
        assertTrue(hearing.getPartyDetails().isEmpty());
    }

    private CaseHearingRequestEntity hearing(Long id, String status, LocalDateTime start, String channel,
                                             String... partyIds) {
        HearingResponseEntity response = new HearingResponseEntity();
        response.setRequestVersion(1);
        response.setRequestTimeStamp(TODAY);
        response.setHearingDayDetails(List.of(day(start, Stream.of(partyIds)
            .map(partyId -> attendee(partyId, channel)).toArray(HearingAttendeeDetailsEntity[]::new))));
        HearingEntity hearing = new HearingEntity();
        hearing.setId(id);
        hearing.setStatus(status);
        hearing.setHearingResponses(List.of(response));

        CaseHearingRequestEntity entity = new CaseHearingRequestEntity();
        entity.setVersionNumber(1);
        entity.setHearing(hearing);
        entity.setHmctsServiceCode("TEST");
        entity.setCaseUrlContextPath("https://cases.example.test/1");
        entity.setHearingParties(Stream.of(partyIds).map(this::party).toList());
        hearing.setCaseHearingRequests(List.of(entity));
        return entity;
    }

    private HearingPartyEntity party(String partyId) {
        IndividualDetailEntity individual = new IndividualDetailEntity();
        individual.setFirstName("Ada");
        individual.setLastName("Example");
        HearingPartyEntity party = new HearingPartyEntity();
        party.setPartyReference(partyId);
        party.setPartyType(PartyType.IND);
        party.setIndividualDetailEntity(individual);
        return party;
    }
}
