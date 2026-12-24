package uk.gov.hmcts.reform.hmc.service;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import feign.FeignException;
import feign.Request;
import feign.Response;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.slf4j.LoggerFactory;
import uk.gov.hmcts.reform.hmc.ApplicationParams;
import uk.gov.hmcts.reform.hmc.client.datastore.model.DataStoreCaseDetails;
import uk.gov.hmcts.reform.hmc.data.SecurityUtils;
import uk.gov.hmcts.reform.hmc.exceptions.CaseCouldNotBeFoundException;
import uk.gov.hmcts.reform.hmc.exceptions.ServiceException;
import uk.gov.hmcts.reform.hmc.exceptions.ServiceNotAuthorisedException;
import uk.gov.hmcts.reform.hmc.helper.HearingAttendanceMapper;
import uk.gov.hmcts.reform.hmc.model.hearingattendance.AttendanceHearing;
import uk.gov.hmcts.reform.hmc.model.hearingattendance.AttendanceParty;
import uk.gov.hmcts.reform.hmc.model.hearingattendance.HearingAttendanceResponse;
import uk.gov.hmcts.reform.hmc.repository.CaseHearingRequestRepository;
import uk.gov.hmcts.reform.hmc.repository.DataStoreRepository;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verifyNoInteractions;
import static uk.gov.hmcts.reform.hmc.exceptions.ValidationError.CASE_ACCESS_CHECK_FAILED;
import static uk.gov.hmcts.reform.hmc.exceptions.ValidationError.CASE_NOT_FOUND;
import static uk.gov.hmcts.reform.hmc.exceptions.ValidationError.SERVICE_NOT_AUTHORISED;

@ExtendWith(MockitoExtension.class)
class HearingAttendanceServiceTest {

    private static final String CASE_REF = "9999000000000012";
    private static final String TOKEN = "token";

    @Mock
    private CaseHearingRequestRepository caseHearingRequestRepository;
    @Mock
    private HearingAttendanceMapper hearingAttendanceMapper;
    @Mock
    private DataStoreRepository dataStoreRepository;
    @Mock
    private SecurityUtils securityUtils;
    @Mock
    private ApplicationParams applicationParams;

    private final Logger logger = (Logger) LoggerFactory.getLogger(HearingAttendanceServiceImpl.class);
    private final ListAppender<ILoggingEvent> logs = new ListAppender<>();
    private HearingAttendanceService service;

    @BeforeEach
    void setUp() {
        logs.start();
        logger.addAppender(logs);
        service = new HearingAttendanceServiceImpl(caseHearingRequestRepository, hearingAttendanceMapper,
                                                    dataStoreRepository, securityUtils, applicationParams);
        given(applicationParams.getHearingAttendanceServices()).willReturn(List.of("reader_service"));
    }

    @AfterEach
    void tearDown() {
        logger.detachAppender(logs);
    }

    @Test
    void shouldLogOneLineWithTheServiceAndCountsOnly() {
        AttendanceParty party = new AttendanceParty();
        party.setFirstName("Ada");
        AttendanceHearing withPerson = new AttendanceHearing();
        withPerson.setPartyDetails(List.of(party));
        HearingAttendanceResponse response = new HearingAttendanceResponse();
        response.setCaseHearings(List.of(withPerson, new AttendanceHearing()));
        given(securityUtils.getServiceNameFromS2SToken(TOKEN)).willReturn("reader_service");
        given(dataStoreRepository.findCaseByCaseIdUsingExternalApi(CASE_REF))
            .willReturn(DataStoreCaseDetails.builder().id(CASE_REF).build());
        given(caseHearingRequestRepository.getHearingDetails(CASE_REF)).willReturn(List.of());
        given(hearingAttendanceMapper.toHearingAttendanceResponse(CASE_REF, List.of(), true)).willReturn(response);

        assertEquals(response, service.getHearingAttendance(CASE_REF, true, TOKEN));

        assertThat(logs.list).extracting(ILoggingEvent::getFormattedMessage).containsExactly(
            "Hearing attendance read by service: reader_service; in person only: true; hearings: 2; "
                + "parties: 1; withheld: false");
    }

    @ParameterizedTest
    @MethodSource("refusals")
    void shouldWithholdWithoutReadingHearingsWhenCcdRefuses(RuntimeException refusal) {
        given(securityUtils.getServiceNameFromS2SToken(TOKEN)).willReturn("reader_service");
        given(dataStoreRepository.findCaseByCaseIdUsingExternalApi(CASE_REF)).willThrow(refusal);

        HearingAttendanceResponse response = service.getHearingAttendance(CASE_REF, true, TOKEN);

        assertEquals(CASE_REF, response.getCaseRef());
        assertTrue(response.isWithheld());
        assertThat(response.getCaseHearings()).isEmpty();
        verifyNoInteractions(caseHearingRequestRepository, hearingAttendanceMapper);
        assertThat(logs.list).extracting(ILoggingEvent::getFormattedMessage).containsExactly(
            "Hearing attendance read by service: reader_service; in person only: true; hearings: 0; "
                + "parties: 0; withheld: true");
    }

    private static Stream<RuntimeException> refusals() {
        return Stream.of(feignFailure(403), new CaseCouldNotBeFoundException(CASE_NOT_FOUND));
    }

    @Test
    void shouldFailAndLogOnlyTheStatusWhenCcdFails() {
        given(securityUtils.getServiceNameFromS2SToken(TOKEN)).willReturn("reader_service");
        given(dataStoreRepository.findCaseByCaseIdUsingExternalApi(CASE_REF)).willThrow(feignFailure(500));

        Exception exception = assertThrows(ServiceException.class,
                                           () -> service.getHearingAttendance(CASE_REF, true, TOKEN));

        assertEquals(CASE_ACCESS_CHECK_FAILED, exception.getMessage());
        verifyNoInteractions(caseHearingRequestRepository, hearingAttendanceMapper);
        assertThat(logs.list).extracting(ILoggingEvent::getFormattedMessage).containsExactly(
            "Hearing attendance read failed for service: reader_service; CCD status 500");
        assertNull(logs.list.get(0).getThrowableProxy());
    }

    @ParameterizedTest
    @ValueSource(ints = {403, 404, 500})
    void shouldFailWhenHmcCannotGetItsOwnServiceToken(int tokenStatus) {
        given(securityUtils.getServiceNameFromS2SToken(TOKEN)).willReturn("reader_service");
        given(securityUtils.getS2SToken()).willThrow(feignFailure(tokenStatus));

        Exception exception = assertThrows(ServiceException.class,
                                           () -> service.getHearingAttendance(CASE_REF, true, TOKEN));

        assertEquals(CASE_ACCESS_CHECK_FAILED, exception.getMessage());
        verifyNoInteractions(dataStoreRepository, caseHearingRequestRepository, hearingAttendanceMapper);
        assertThat(logs.list).extracting(ILoggingEvent::getFormattedMessage).containsExactly(
            "Hearing attendance read failed for service: reader_service; service token status " + tokenStatus);
    }

    @ParameterizedTest
    @MethodSource("repliesWithoutTheCase")
    void shouldFailWhenCcdSucceedsWithoutTheCase(DataStoreCaseDetails reply) {
        given(securityUtils.getServiceNameFromS2SToken(TOKEN)).willReturn("reader_service");
        given(dataStoreRepository.findCaseByCaseIdUsingExternalApi(CASE_REF)).willReturn(reply);

        assertThrows(ServiceException.class, () -> service.getHearingAttendance(CASE_REF, true, TOKEN));

        verifyNoInteractions(caseHearingRequestRepository, hearingAttendanceMapper);
        assertThat(logs.list).extracting(ILoggingEvent::getFormattedMessage).containsExactly(
            "Hearing attendance read failed for service: reader_service; CCD reply without the case");
    }

    private static Stream<DataStoreCaseDetails> repliesWithoutTheCase() {
        return Stream.of(null, DataStoreCaseDetails.builder().build(),
                         DataStoreCaseDetails.builder().id("9999000000000020").build());
    }

    @Test
    void shouldStillAskCcdWhenAccessControlIsOff() {
        lenient().when(applicationParams.isAccessControlEnabled()).thenReturn(false);
        given(securityUtils.getServiceNameFromS2SToken(TOKEN)).willReturn("reader_service");
        given(dataStoreRepository.findCaseByCaseIdUsingExternalApi(CASE_REF)).willThrow(feignFailure(403));

        assertTrue(service.getHearingAttendance(CASE_REF, true, TOKEN).isWithheld());

        verifyNoInteractions(caseHearingRequestRepository);
    }

    @Test
    void shouldRefuseAnUnlistedServiceBeforeReadingAnything() {
        given(securityUtils.getServiceNameFromS2SToken(TOKEN)).willReturn("other_service");

        Exception exception = assertThrows(ServiceNotAuthorisedException.class,
                                           () -> service.getHearingAttendance(CASE_REF, true, TOKEN));

        assertEquals(SERVICE_NOT_AUTHORISED, exception.getMessage());
        verifyNoInteractions(dataStoreRepository, caseHearingRequestRepository, hearingAttendanceMapper);
        assertThat(logs.list).extracting(ILoggingEvent::getFormattedMessage)
            .containsExactly("Hearing attendance read refused for service: other_service");
    }

    private static FeignException feignFailure(int status) {
        Request request = Request.create(Request.HttpMethod.GET, "/cases/" + CASE_REF, Map.of(), null,
                                         StandardCharsets.UTF_8, null);
        return FeignException.errorStatus("getCase", Response.builder().status(status).request(request)
            .body("reply from CCD", StandardCharsets.UTF_8).build());
    }
}
