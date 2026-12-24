package uk.gov.hmcts.reform.hmc.controllers;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import com.github.tomakehurst.wiremock.client.ResponseDefinitionBuilder;
import com.github.tomakehurst.wiremock.client.WireMock;
import com.github.tomakehurst.wiremock.http.Fault;
import com.github.tomakehurst.wiremock.stubbing.StubMapping;
import com.nimbusds.jose.JOSEException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cloud.contract.wiremock.AutoConfigureWireMock;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;
import uk.gov.hmcts.reform.hmc.data.RoleAssignmentResponse;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.anyRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.ok;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.stubFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlMatching;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.client.WireMock.verify;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static uk.gov.hmcts.reform.hmc.BaseTest.generateDummyS2SToken;
import static uk.gov.hmcts.reform.hmc.WiremockFixtures.stubReturn200RoleAssignments;
import static uk.gov.hmcts.reform.hmc.exceptions.ValidationError.CASE_ACCESS_CHECK_FAILED;
import static uk.gov.hmcts.reform.hmc.exceptions.ValidationError.SERVICE_NOT_AUTHORISED;
import static uk.gov.hmcts.reform.hmc.utils.KeyGenerator.getRsaJwk;

@SpringBootTest(properties = {
    "idam.s2s-authorised.services=xui_webapp,reader_service",
    "hearing-attendance.authorised-services=reader_service,not_on_general_list",
    "spring.cloud.openfeign.client.config.data-store-api.connect-timeout=1000",
    "spring.cloud.openfeign.client.config.data-store-api.read-timeout=1000"
})
@AutoConfigureMockMvc
@AutoConfigureWireMock(port = 0, stubs = "classpath:/wiremock-stubs")
@ActiveProfiles("itest")
@Sql(scripts = {"classpath:sql/delete-hearing-tables.sql", "classpath:sql/insert-hearing-attendance.sql"})
class HearingAttendanceControllerIT {
    // Note: Class cannot inherit from BaseTest as security filters need to be enabled for tests

    private static final String URL = "/hearingAttendance/";
    private static final String CASE_REF = "9999000000000012";
    private static final String FLAGGED_CASE_REF = "9999000000000020";
    private static final String NO_HEARINGS_CASE_REF = "9999000000000038";
    private static final String UNCLEAR_CASE_REF = "9999000000000046";
    private static final String CCD_BODY =
        "{\"id\":\"%s\",\"jurisdiction\":\"HIDDEN\",\"case_type\":\"HIDDEN\"}".formatted(CASE_REF);
    private static final String LISTED_SERVICE = "reader_service";
    private static final String GENERAL_SERVICE = "xui_webapp";
    private static final String USER_ID = "e8275d41-7f22-4ee7-8ed3-14644d6db096";
    private static final String SERVICE_AUTHORIZATION = "ServiceAuthorization";
    private static final String AUTHORIZATION = "Authorization";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    @Qualifier("requestMappingHandlerMapping")
    private RequestMappingHandlerMapping handlerMapping;

    @BeforeEach
    void setUp() {
        WireMock.resetAllRequests();
        // The user has no HMC role in any of these tests.
        RoleAssignmentResponse noRoles = new RoleAssignmentResponse();
        noRoles.setRoleAssignments(List.of());
        stubReturn200RoleAssignments(USER_ID, noRoles);
        for (String caseRef : List.of(CASE_REF, FLAGGED_CASE_REF, NO_HEARINGS_CASE_REF, UNCLEAR_CASE_REF)) {
            stubCcd(caseRef, okJson(CCD_BODY.replace(CASE_REF, caseRef)));
        }
    }

    @Test
    void shouldReturnOnlyPeopleDueInPersonAndNoOtherField() throws Exception {
        LocalDate today = LocalDate.now();
        String expected = """
            {
              "caseRef": "9999000000000012",
              "withheld": false,
              "caseHearings": [
                {"hearingID": 2000000005, "hmcStatus": "AWAITING_ACTUALS", "attendanceKnown": true},
                {"hearingID": 2000000004, "hmcStatus": "LISTED", "attendanceKnown": true},
                {"hearingID": 2000000003, "hmcStatus": "COMPLETED", "attendanceKnown": true},
                {"hearingID": 2000000002, "hmcStatus": "CANCELLED", "attendanceKnown": true},
                {
                  "hearingID": 2000000001,
                  "hmcStatus": "AWAITING_ACTUALS",
                  "attendanceKnown": true,
                  "hmctsServiceCode": "TEST",
                  "caseDeepLink": "https://cases.example.test/9999000000000012",
                  "hearingDaySchedule": [
                    {
                      "hearingStartDateTime": "%1$sT10:00:00",
                      "hearingEndDateTime": "%1$sT16:00:00",
                      "hearingVenueId": "venue9002",
                      "attendees": [
                        {"partyID": "ORG1", "hearingSubChannel": "INTER"},
                        {"partyID": "P1", "hearingSubChannel": "INTER"},
                        {"partyID": "P3", "hearingSubChannel": "INTER"}
                      ]
                    },
                    {
                      "hearingStartDateTime": "%2$sT10:00:00",
                      "hearingEndDateTime": "%2$sT16:00:00",
                      "hearingVenueId": "venue9010",
                      "attendees": [
                        {"partyID": "P3", "hearingSubChannel": "INTER"}
                      ]
                    }
                  ],
                  "partyDetails": [
                    {"partyID": "ORG1", "partyType": "ORG", "partyRole": "LEGAL",
                     "organisationName": "Example Organisation"},
                    {"partyID": "P1", "partyType": "IND", "partyRole": "APPL", "firstName": "Zoë",
                     "lastName": "Example-One", "nameShared": true},
                    {"partyID": "P3", "partyType": "IND", "partyRole": "WITN", "firstName": "Ada",
                     "lastName": "Three", "nameShared": false}
                  ]
                }
              ]
            }
            """.formatted(today.plusDays(7), today.plusDays(9));

        read(CASE_REF, LISTED_SERVICE)
            .andExpect(status().isOk())
            .andExpect(content().json(expected, JsonCompareMode.STRICT))
            .andExpect(content().string(not(containsString("HIDDEN"))));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "?inPersonOnly=false"})
    void shouldGiveEveryoneAndHowTheyAttendUnlessAskedForInPersonOnly(String query) throws Exception {
        read(CASE_REF, LISTED_SERVICE, query)
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.caseHearings[1].hearingDaySchedule[0].attendees[0].partyID").value("P4"))
            .andExpect(jsonPath("$.caseHearings[1].hearingDaySchedule[0].attendees[0].hearingSubChannel")
                           .value("VIDCVP"))
            .andExpect(jsonPath("$.caseHearings[1].partyDetails[0].partyID").value("P4"))
            .andExpect(jsonPath("$.caseHearings[4].hearingDaySchedule.length()").value(3))
            .andExpect(jsonPath("$.caseHearings[4].hearingDaySchedule[0].attendees[*].partyID")
                           .value(contains("ORG1", "P1", "P2", "P3")))
            .andExpect(jsonPath("$.caseHearings[4].hearingDaySchedule[0].attendees[*].hearingSubChannel")
                           .value(contains("INTER", "INTER", "VIDCVP", "INTER")))
            .andExpect(content().string(not(containsString("HIDDEN-ra"))))
            .andExpect(content().string(not(containsString("HIDDEN@example.test"))));
    }

    @Test
    void shouldGiveANullTypeWhenNothingSaysHowSomeoneAttends() throws Exception {
        jdbcTemplate.update("update hearing_attendee_details set party_sub_channel_type = null where id = 9009");
        jdbcTemplate.update("insert into hearing_channels (hearing_channels_id, hearing_channel_type, case_hearing_id)"
                                + " values (9100, 'TEL', 9004)");

        read(CASE_REF, LISTED_SERVICE, "")
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("{\"hearingSubChannel\":null,\"partyID\":\"P4\"}")));
    }

    @Test
    void shouldReturn400ForAnInPersonOnlyThatIsNotTrueOrFalse() throws Exception {
        read(CASE_REF, LISTED_SERVICE, "?inPersonOnly=maybe").andExpect(status().isBadRequest());
    }

    @ParameterizedTest
    @ValueSource(ints = {403, 404})
    void shouldSayOnlyWithheldWhenCcdRefusesOrCannotFindTheCase(int ccdStatus) throws Exception {
        stubCcd(CASE_REF, aResponse().withStatus(ccdStatus).withBody(CCD_BODY));

        read(CASE_REF, LISTED_SERVICE)
            .andExpect(status().isOk())
            .andExpect(content().string("{\"caseRef\":\"9999000000000012\",\"withheld\":true,\"caseHearings\":[]}"));
    }

    @Test
    void shouldGiveTheSameAnswerForACaseHmcHoldsAndOneItDoesNotWhenCcdRefuses() throws Exception {
        stubCcd(CASE_REF, aResponse().withStatus(403));
        stubCcd(NO_HEARINGS_CASE_REF, aResponse().withStatus(404));

        String refused = read(CASE_REF, LISTED_SERVICE).andReturn().getResponse().getContentAsString();
        String notFound = read(NO_HEARINGS_CASE_REF, LISTED_SERVICE).andReturn().getResponse().getContentAsString();

        assertThat(refused).contains(CASE_REF).isEqualTo(notFound.replace(NO_HEARINGS_CASE_REF, CASE_REF));
    }

    @ParameterizedTest
    @MethodSource("ccdFailures")
    void shouldReturnAnErrorWithoutCcdsReplyWhenCcdFails(ResponseDefinitionBuilder ccdReply) throws Exception {
        stubCcd(CASE_REF, ccdReply);

        read(CASE_REF, LISTED_SERVICE)
            .andExpect(status().isInternalServerError())
            .andExpect(jsonPath("$.errors.length()").value(1))
            .andExpect(jsonPath("$.errors[0]").value(CASE_ACCESS_CHECK_FAILED))
            .andExpect(content().string(not(containsString("HIDDEN"))))
            .andExpect(content().string(not(containsString("caseHearings"))));
    }

    private static Stream<ResponseDefinitionBuilder> ccdFailures() {
        return Stream.of(
            aResponse().withStatus(400).withBody(CCD_BODY),
            aResponse().withStatus(401).withBody(CCD_BODY),
            aResponse().withStatus(500).withBody(CCD_BODY),
            aResponse().withStatus(503).withBody(CCD_BODY),
            okJson("HIDDEN not JSON"),
            // Success, but without the case.
            okJson(""),
            aResponse().withStatus(204),
            okJson("{}"),
            okJson("null"),
            okJson(CCD_BODY.replace(CASE_REF, FLAGGED_CASE_REF)),
            aResponse().withFault(Fault.CONNECTION_RESET_BY_PEER),
            // Longer than the read timeout set for this class.
            okJson(CCD_BODY).withFixedDelay(3000)
        );
    }

    @ParameterizedTest
    @ValueSource(ints = {403, 404})
    void shouldReturnAnErrorWhenHmcCannotGetItsOwnServiceToken(int tokenStatus) throws Exception {
        StubMapping refusal = stubFor(WireMock.post("/s2s/lease").willReturn(aResponse().withStatus(tokenStatus)));
        try {
            read(CASE_REF, LISTED_SERVICE)
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.errors[0]").value(CASE_ACCESS_CHECK_FAILED));
        } finally {
            WireMock.removeStub(refusal);
        }
    }

    @Test
    void shouldSayWhenItCannotTellWhoIsDueAndStillGiveTheDaysItKnows() throws Exception {
        read(UNCLEAR_CASE_REF, LISTED_SERVICE)
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.caseHearings[0].hearingID").value(2000000009L))
            .andExpect(jsonPath("$.caseHearings[0].hmcStatus").value("LISTED"))
            .andExpect(jsonPath("$.caseHearings[0].attendanceKnown").value(false))
            .andExpect(jsonPath("$.caseHearings[0].hearingDaySchedule.length()").value(1))
            .andExpect(jsonPath("$.caseHearings[0].hearingDaySchedule[0].hearingVenueId").value("venue9012"))
            .andExpect(jsonPath("$.caseHearings[0].partyDetails[0].lastName").value("Six"))
            .andExpect(jsonPath("$.caseHearings[1].hearingID").value(2000000008L))
            .andExpect(jsonPath("$.caseHearings[1].attendanceKnown").value(false))
            .andExpect(jsonPath("$.caseHearings[1].hearingDaySchedule").doesNotExist());
    }

    @Test
    void shouldLetCcdDecideWhateverHmcsOwnRestrictedFlagSays() throws Exception {
        read(FLAGGED_CASE_REF, LISTED_SERVICE)
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.withheld").value(false))
            .andExpect(jsonPath("$.caseHearings.length()").value(2))
            .andExpect(jsonPath("$.caseHearings[0].partyDetails[0].partyID").value("P5"))
            .andExpect(jsonPath("$.caseHearings[1].partyDetails[0].partyID").value("P5"));
    }

    @Test
    void shouldReturnNoHearingsAndNotWithheldWhenCcdShowsACaseWithNone() throws Exception {
        read(NO_HEARINGS_CASE_REF, LISTED_SERVICE)
            .andExpect(status().isOk())
            .andExpect(content().json("""
                {"caseRef": "9999000000000038", "withheld": false, "caseHearings": []}
                """, JsonCompareMode.STRICT));
    }

    @Test
    void shouldAskCcdOnceAsTheCallersUserAndNeverCallRoleAssignmentOrIdamUserInfo() throws Exception {
        String userToken = userToken();
        mockMvc.perform(get(URL + CASE_REF)
                            .header(SERVICE_AUTHORIZATION, serviceToken(LISTED_SERVICE))
                            .header(AUTHORIZATION, userToken))
            .andExpect(status().isOk());

        verify(1, anyRequestedFor(urlMatching("/cases.*")));
        verify(1, getRequestedFor(urlPathEqualTo("/cases/" + CASE_REF))
            .withHeader(AUTHORIZATION, equalTo(userToken)));
        verify(0, anyRequestedFor(urlMatching("/searchCases.*")));
        verify(0, anyRequestedFor(urlMatching("/am/role-assignments.*")));
        verify(0, anyRequestedFor(urlPathEqualTo("/o/userinfo")));
    }

    @Test
    void shouldReturn403ForAServiceOnTheGeneralListOnly() throws Exception {
        read(CASE_REF, GENERAL_SERVICE)
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.errors[0]").value(SERVICE_NOT_AUTHORISED));
        verify(0, anyRequestedFor(urlMatching("/cases.*")));
    }

    @Test
    void shouldReturn403ForAServiceNotOnTheGeneralList() throws Exception {
        read(CASE_REF, "not_on_general_list")
            .andExpect(status().isForbidden())
            .andExpect(content().string(""));
        verify(0, anyRequestedFor(urlMatching("/cases.*")));
    }

    @Test
    void shouldReturn401WithoutAServiceToken() throws Exception {
        mockMvc.perform(get(URL + CASE_REF).header(AUTHORIZATION, userToken()))
            .andExpect(status().isUnauthorized());
    }

    @ParameterizedTest
    // Too short and too long but with a good check digit, then the right length with a bad one.
    @ValueSource(strings = {"999900000000012", "99990000000000012", "9999000000000013"})
    void shouldReturn400ForAnInvalidCaseReference(String caseRef) throws Exception {
        read(caseRef, LISTED_SERVICE).andExpect(status().isBadRequest());
    }

    @Test
    void shouldReturn401WithoutAUserTokenOnEveryEndpoint() throws Exception {
        String s2sToken = serviceToken(LISTED_SERVICE);
        List<String> notRefused = new ArrayList<>();
        List<String> checked = new ArrayList<>();
        for (var mapping : handlerMapping.getHandlerMethods().entrySet()) {
            if (!mapping.getValue().getBeanType().getPackageName().equals("uk.gov.hmcts.reform.hmc.controllers")
                || mapping.getValue().getBeanType().equals(RootController.class)) {
                continue;
            }
            for (String path : mapping.getKey().getPatternValues()) {
                for (RequestMethod method : mapping.getKey().getMethodsCondition().getMethods()) {
                    String endpoint = method + " " + path;
                    checked.add(endpoint);
                    int status = mockMvc.perform(request(HttpMethod.valueOf(method.name()), path, CASE_REF)
                                                     .contentType(MediaType.APPLICATION_JSON)
                                                     .content("{}")
                                                     .header(SERVICE_AUTHORIZATION, s2sToken))
                        .andReturn().getResponse().getStatus();
                    if (status != 401) {
                        notRefused.add(endpoint + " gave " + status);
                    }
                }
            }
        }
        assertThat(checked).hasSizeGreaterThan(10).contains("GET /hearingAttendance/{ccdCaseRef}");
        assertThat(notRefused).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "/hearings/9999000000000012",
        "/hearing/2000000001",
        "/hearingActuals/2000000001",
        "/partiesNotified/2000000001"
    })
    void shouldStillReturn403OnOtherEndpointsForAUserWithNoRole(String path) throws Exception {
        mockMvc.perform(get(path)
                            .header(SERVICE_AUTHORIZATION, serviceToken(LISTED_SERVICE))
                            .header(AUTHORIZATION, userToken()))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.errors[0]").value(containsString(USER_ID)));
    }

    private void stubCcd(String caseRef, ResponseDefinitionBuilder reply) {
        stubFor(WireMock.get("/cases/" + caseRef).willReturn(reply));
    }

    private ResultActions read(String caseRef, String service) throws Exception {
        return read(caseRef, service, "?inPersonOnly=true");
    }

    private ResultActions read(String caseRef, String service, String query) throws Exception {
        return mockMvc.perform(get(URL + caseRef + query)
                                   .header(SERVICE_AUTHORIZATION, serviceToken(service))
                                   .header(AUTHORIZATION, userToken()));
    }

    private String serviceToken(String service) {
        String token = generateDummyS2SToken(service);
        stubFor(WireMock.get("/s2s/details")
                    .withHeader(AUTHORIZATION, equalTo("Bearer " + token))
                    .willReturn(ok(service)));
        return token;
    }

    private String userToken() throws JOSEException {
        return "Bearer " + JWT.create()
            .withHeader(Map.of("typ", "JWT", "alg", "RS256", "kid", "23456789"))
            .withSubject("user@example.test")
            .withIssuer("http://localhost:9002/o")
            .withIssuedAt(Instant.now())
            .withExpiresAt(Instant.now().plusSeconds(3600))
            .sign(Algorithm.RSA256(getRsaJwk().toRSAPublicKey(), getRsaJwk().toRSAPrivateKey()));
    }
}
