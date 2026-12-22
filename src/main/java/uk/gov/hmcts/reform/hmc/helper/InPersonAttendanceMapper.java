package uk.gov.hmcts.reform.hmc.helper;

import org.springframework.stereotype.Component;
import uk.gov.hmcts.reform.hmc.data.CaseHearingRequestEntity;
import uk.gov.hmcts.reform.hmc.data.HearingAttendeeDetailsEntity;
import uk.gov.hmcts.reform.hmc.data.HearingChannelsEntity;
import uk.gov.hmcts.reform.hmc.data.HearingDayDetailsEntity;
import uk.gov.hmcts.reform.hmc.data.HearingEntity;
import uk.gov.hmcts.reform.hmc.data.HearingPartyEntity;
import uk.gov.hmcts.reform.hmc.data.HearingResponseEntity;
import uk.gov.hmcts.reform.hmc.data.IndividualDetailEntity;
import uk.gov.hmcts.reform.hmc.model.Attendee;
import uk.gov.hmcts.reform.hmc.model.PartyType;
import uk.gov.hmcts.reform.hmc.model.inpersonattendance.InPersonAttendanceResponse;
import uk.gov.hmcts.reform.hmc.model.inpersonattendance.InPersonHearing;
import uk.gov.hmcts.reform.hmc.model.inpersonattendance.InPersonHearingDay;
import uk.gov.hmcts.reform.hmc.model.inpersonattendance.InPersonParty;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import static org.apache.commons.lang3.StringUtils.isAllBlank;
import static org.apache.commons.lang3.StringUtils.isBlank;
import static uk.gov.hmcts.reform.hmc.domain.model.enums.HearingStatus.ADJOURNED;
import static uk.gov.hmcts.reform.hmc.domain.model.enums.HearingStatus.AWAITING_LISTING;
import static uk.gov.hmcts.reform.hmc.domain.model.enums.HearingStatus.CANCELLED;
import static uk.gov.hmcts.reform.hmc.domain.model.enums.HearingStatus.CLOSED;
import static uk.gov.hmcts.reform.hmc.domain.model.enums.HearingStatus.COMPLETED;
import static uk.gov.hmcts.reform.hmc.domain.model.enums.HearingStatus.HEARING_REQUESTED;

@Component
public class InPersonAttendanceMapper {

    private static final String IN_PERSON_CHANNEL = "INTER";
    // Every other status counts, as leaving out someone who does attend is worse than listing someone who doesn't.
    private static final Set<String> NOT_TAKING_PLACE =
        Set.of(CANCELLED.name(), CLOSED.name(), COMPLETED.name(), ADJOURNED.name());
    // Never listed yet, so having no days is expected.
    private static final Set<String> NOT_YET_LISTED = Set.of(HEARING_REQUESTED.name(), AWAITING_LISTING.name());
    private static final ZoneId UK = ZoneId.of("Europe/London");

    private final Clock utcClock;

    public InPersonAttendanceMapper(Clock utcClock) {
        this.utcClock = utcClock;
    }

    public InPersonAttendanceResponse toInPersonAttendanceResponse(String caseRef,
                                                                   List<CaseHearingRequestEntity> entities) {
        Set<String> sharedNames = getSharedNames(entities);

        InPersonAttendanceResponse response = new InPersonAttendanceResponse();
        response.setCaseRef(caseRef);
        response.setCaseHearings(entities.stream()
            .map(entity -> toHearing(entity, sharedNames))
            .sorted(Comparator.comparing(InPersonHearing::getHearingId).reversed())
            .toList());
        return response;
    }

    private InPersonHearing toHearing(CaseHearingRequestEntity entity, Set<String> sharedNames) {
        HearingEntity hearingEntity = entity.getHearing();
        Optional<HearingResponseEntity> response = hearingEntity.getLatestHearingResponse();
        List<HearingDayDetailsEntity> storedDays =
            nullToEmpty(response.map(HearingResponseEntity::getHearingDayDetails).orElse(null));

        InPersonHearing hearing = new InPersonHearing();
        hearing.setHearingId(hearingEntity.getId());
        // HMC's derived status fails when one of several days has no start.
        hearing.setHmcStatus(storedDays.stream().allMatch(this::hasStart)
                                 ? hearingEntity.getDerivedHearingStatus() : hearingEntity.getStatus());
        if (NOT_TAKING_PLACE.contains(hearingEntity.getStatus())) {
            hearing.setAttendanceKnown(true);
            return hearing;
        }

        Set<String> hearingChannels = getHearingChannels(hearingEntity, response);
        List<HearingDayDetailsEntity> attendanceDays = getAttendanceDays(storedDays, hearingChannels);
        List<HearingDayDetailsEntity> currentDays = getCurrentDays(attendanceDays);
        List<InPersonHearingDay> days = currentDays.stream()
            .map(day -> toHearingDay(day, hearingChannels))
            .filter(day -> !day.getAttendees().isEmpty())
            .toList();
        List<InPersonParty> parties = getInPersonParties(entity, days, sharedNames);
        hearing.setAttendanceKnown(areDaysKnown(hearingEntity.getStatus(), attendanceDays)
            && currentDays.stream().allMatch(day -> areChannelsKnown(day, hearingChannels))
            && !isAnyoneInPersonOnWholeHearingOnly(storedDays, hearingChannels)
            && !hasPastStartAndNoEnd(attendanceDays, hearingChannels)
            && isEveryoneNamed(days, parties));
        if (!days.isEmpty()) {
            hearing.setHmctsServiceCode(entity.getHmctsServiceCode());
            hearing.setCaseDeepLink(entity.getCaseUrlContextPath());
            hearing.setHearingDaySchedule(days);
            hearing.setPartyDetails(parties);
        }
        return hearing;
    }

    // HMC saves an entry for each session day, then one for the whole hearing. The daily ones say who is due when, so
    // the last only adds people on none of them, as HMC drops a second session's attendees from the daily entry.
    private List<HearingDayDetailsEntity> getAttendanceDays(List<HearingDayDetailsEntity> storedDays,
                                                            Set<String> hearingChannels) {
        if (storedDays.size() < 2) {
            return storedDays;
        }
        HearingDayDetailsEntity wholeHearing = getWholeHearing(storedDays);
        List<HearingDayDetailsEntity> attendanceDays = new ArrayList<>(getDailyEntries(storedDays));
        Set<String> dailyPartyIds = getPartyIds(attendanceDays, attendee -> true);
        List<HearingAttendeeDetailsEntity> addedAttendees =
            nullToEmpty(wholeHearing.getHearingAttendeeDetails()).stream()
                .filter(attendee -> !dailyPartyIds.contains(attendee.getPartyId()))
                .filter(attendee -> mayBeInPerson(attendee, hearingChannels))
                .toList();
        if (!addedAttendees.isEmpty()) {
            attendanceDays.add(copyWithAttendees(wholeHearing, addedAttendees));
        }
        return attendanceDays;
    }

    // HMC's entries then disagree about someone, and nothing says which is right.
    private boolean isAnyoneInPersonOnWholeHearingOnly(List<HearingDayDetailsEntity> storedDays,
                                                       Set<String> hearingChannels) {
        if (storedDays.size() < 2) {
            return false;
        }
        List<HearingDayDetailsEntity> dailyEntries = getDailyEntries(storedDays);
        Set<String> remotePartyIds = getPartyIds(dailyEntries, attendee -> true);
        remotePartyIds.removeAll(getPartyIds(dailyEntries, attendee -> isInPerson(attendee, hearingChannels)));
        // No hearing channels here: filling in a blank doesn't make it a disagreement.
        return getPartyIds(List.of(getWholeHearing(storedDays)), attendee -> isInPerson(attendee, Set.of()))
            .stream().anyMatch(remotePartyIds::contains);
    }

    // The last one saved. Nothing else marks it.
    private HearingDayDetailsEntity getWholeHearing(List<HearingDayDetailsEntity> storedDays) {
        return Collections.max(storedDays, Comparator.comparing(HearingDayDetailsEntity::getHearingDayId));
    }

    private List<HearingDayDetailsEntity> getDailyEntries(List<HearingDayDetailsEntity> storedDays) {
        HearingDayDetailsEntity wholeHearing = getWholeHearing(storedDays);
        return storedDays.stream().filter(day -> day != wholeHearing).toList();
    }

    private Set<String> getPartyIds(List<HearingDayDetailsEntity> days,
                                    Predicate<HearingAttendeeDetailsEntity> condition) {
        return days.stream()
            .flatMap(day -> nullToEmpty(day.getHearingAttendeeDetails()).stream())
            .filter(condition)
            .map(HearingAttendeeDetailsEntity::getPartyId)
            .filter(Objects::nonNull)
            .collect(Collectors.toSet());
    }

    // A copy, so the stored entry isn't changed.
    private HearingDayDetailsEntity copyWithAttendees(HearingDayDetailsEntity entity,
                                                      List<HearingAttendeeDetailsEntity> attendees) {
        HearingDayDetailsEntity copy = new HearingDayDetailsEntity();
        copy.setStartDateTime(entity.getStartDateTime());
        copy.setEndDateTime(entity.getEndDateTime());
        copy.setVenueId(entity.getVenueId());
        copy.setHearingAttendeeDetails(attendees);
        return copy;
    }

    private boolean areDaysKnown(String status, List<HearingDayDetailsEntity> attendanceDays) {
        return attendanceDays.stream().noneMatch(this::hasStart)
            ? NOT_YET_LISTED.contains(status) : attendanceDays.stream().allMatch(this::hasStart);
    }

    // Nothing then says whether the entry is over.
    private boolean hasPastStartAndNoEnd(List<HearingDayDetailsEntity> attendanceDays, Set<String> hearingChannels) {
        LocalDate today = getToday();
        return attendanceDays.stream()
            .filter(day -> hasStart(day) && day.getEndDateTime() == null)
            .filter(day -> !isTodayOrLater(day.getStartDateTime(), today))
            .flatMap(day -> nullToEmpty(day.getHearingAttendeeDetails()).stream())
            .anyMatch(attendee -> mayBeInPerson(attendee, hearingChannels));
    }

    private boolean areChannelsKnown(HearingDayDetailsEntity day, Set<String> hearingChannels) {
        List<HearingAttendeeDetailsEntity> attendees = nullToEmpty(day.getHearingAttendeeDetails());
        if (attendees.isEmpty()) {
            // Someone should be on the list, unless the whole hearing is remote.
            return !hearingChannels.isEmpty() && !hearingChannels.contains(IN_PERSON_CHANNEL);
        }
        return attendees.stream().allMatch(attendee -> isChannelKnown(attendee, hearingChannels));
    }

    private boolean isChannelKnown(HearingAttendeeDetailsEntity attendee, Set<String> hearingChannels) {
        return !hearingChannels.isEmpty() || !isBlank(attendee.getPartySubChannelType());
    }

    // The attendee's own channel decides; the hearing's channels only stand in for a missing one.
    private boolean isInPerson(HearingAttendeeDetailsEntity attendee, Set<String> hearingChannels) {
        return isBlank(attendee.getPartySubChannelType())
            ? hearingChannels.contains(IN_PERSON_CHANNEL)
            : IN_PERSON_CHANNEL.equals(normaliseChannel(attendee.getPartySubChannelType()));
    }

    private boolean mayBeInPerson(HearingAttendeeDetailsEntity attendee, Set<String> hearingChannels) {
        return isInPerson(attendee, hearingChannels) || !isChannelKnown(attendee, hearingChannels);
    }

    private boolean isEveryoneNamed(List<InPersonHearingDay> days, List<InPersonParty> parties) {
        Set<String> namedPartyIds = parties.stream()
            .filter(party -> !isAllBlank(party.getFirstName(), party.getLastName(), party.getOrganisationName()))
            .map(InPersonParty::getPartyId)
            .collect(Collectors.toSet());
        return namedPartyIds.containsAll(getAttendeeIds(days));
    }

    // From the request the response answers, as a later request may have changed them.
    private Set<String> getHearingChannels(HearingEntity hearing, Optional<HearingResponseEntity> response) {
        return response.stream()
            .flatMap(answer -> hearing.getCaseHearingRequests().stream()
                .filter(request -> Objects.equals(request.getVersionNumber(), answer.getRequestVersion())))
            .flatMap(request -> nullToEmpty(request.getHearingChannels()).stream())
            .map(HearingChannelsEntity::getHearingChannelType)
            .filter(channel -> !isBlank(channel))
            .map(this::normaliseChannel)
            .collect(Collectors.toSet());
    }

    private List<HearingDayDetailsEntity> getCurrentDays(List<HearingDayDetailsEntity> attendanceDays) {
        LocalDate today = getToday();
        return attendanceDays.stream()
            .filter(this::hasStart)
            // One entry can cover several dates, so it counts until its end has passed.
            .filter(day -> isTodayOrLater(day.getStartDateTime(), today) || isTodayOrLater(day.getEndDateTime(), today))
            .sorted(Comparator.comparing(HearingDayDetailsEntity::getStartDateTime))
            .toList();
    }

    private LocalDate getToday() {
        return LocalDate.ofInstant(utcClock.instant(), UK);
    }

    private boolean hasStart(HearingDayDetailsEntity day) {
        return day.getStartDateTime() != null;
    }

    private boolean isTodayOrLater(LocalDateTime utcDateTime, LocalDate today) {
        return utcDateTime != null
            && !utcDateTime.atOffset(ZoneOffset.UTC).atZoneSameInstant(UK).toLocalDate().isBefore(today);
    }

    private InPersonHearingDay toHearingDay(HearingDayDetailsEntity entity, Set<String> hearingChannels) {
        InPersonHearingDay day = new InPersonHearingDay();
        day.setHearingStartDateTime(entity.getStartDateTime());
        day.setHearingEndDateTime(entity.getEndDateTime());
        day.setHearingVenueId(entity.getVenueId());
        day.setAttendees(nullToEmpty(entity.getHearingAttendeeDetails()).stream()
            .filter(attendee -> isInPerson(attendee, hearingChannels))
            .map(this::toAttendee)
            .sorted(Comparator.comparing(Attendee::getPartyId, Comparator.nullsLast(Comparator.naturalOrder())))
            .toList());
        return day;
    }

    private Attendee toAttendee(HearingAttendeeDetailsEntity entity) {
        Attendee attendee = new Attendee();
        attendee.setPartyId(entity.getPartyId());
        // Always the resolved channel, so a caller never needs the hearing's channels.
        attendee.setHearingSubChannel(IN_PERSON_CHANNEL);
        return attendee;
    }

    private List<InPersonParty> getInPersonParties(CaseHearingRequestEntity entity, List<InPersonHearingDay> days,
                                                   Set<String> sharedNames) {
        Set<String> partyIds = getAttendeeIds(days);
        return nullToEmpty(entity.getHearingParties()).stream()
            .filter(party -> partyIds.contains(party.getPartyReference()))
            .map(party -> toParty(party, sharedNames))
            .sorted(Comparator.comparing(InPersonParty::getPartyId))
            .toList();
    }

    private Set<String> getAttendeeIds(List<InPersonHearingDay> days) {
        return days.stream()
            .flatMap(day -> day.getAttendees().stream())
            .map(Attendee::getPartyId)
            .collect(Collectors.toSet());
    }

    private InPersonParty toParty(HearingPartyEntity entity, Set<String> sharedNames) {
        InPersonParty party = new InPersonParty();
        party.setPartyId(entity.getPartyReference());
        party.setPartyType(entity.getPartyType().getLabel());
        party.setPartyRole(entity.getPartyRoleType());
        if (entity.getPartyType() == PartyType.ORG) {
            if (entity.getOrganisationDetailEntity() != null) {
                party.setOrganisationName(entity.getOrganisationDetailEntity().getOrganisationName());
            }
        } else {
            party.setNameShared(sharedNames.contains(getNameKey(entity)));
            if (entity.getIndividualDetailEntity() != null) {
                party.setFirstName(entity.getIndividualDetailEntity().getFirstName());
                party.setLastName(entity.getIndividualDetailEntity().getLastName());
            }
        }
        return party;
    }

    // Everyone on every hearing counts, remote or past included, but one party on several hearings counts once.
    private Set<String> getSharedNames(List<CaseHearingRequestEntity> entities) {
        Map<String, Set<String>> partyIdsByName = new HashMap<>();
        entities.stream()
            .flatMap(entity -> nullToEmpty(entity.getHearingParties()).stream())
            .filter(party -> party.getPartyType() == PartyType.IND)
            .forEach(party -> partyIdsByName.computeIfAbsent(getNameKey(party), key -> new HashSet<>())
                .add(party.getPartyReference()));
        partyIdsByName.remove("");
        return partyIdsByName.entrySet().stream()
            .filter(entry -> entry.getValue().size() > 1)
            .map(Map.Entry::getKey)
            .collect(Collectors.toSet());
    }

    private String getNameKey(HearingPartyEntity party) {
        IndividualDetailEntity individual = party.getIndividualDetailEntity();
        return individual == null ? "" : NameKey.of(individual.getFirstName(), individual.getLastName());
    }

    private String normaliseChannel(String channel) {
        return channel.trim().toUpperCase(Locale.ROOT);
    }

    private <T> List<T> nullToEmpty(List<T> list) {
        return list == null ? List.of() : list;
    }
}
