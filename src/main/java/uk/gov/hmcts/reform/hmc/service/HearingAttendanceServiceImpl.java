package uk.gov.hmcts.reform.hmc.service;

import feign.FeignException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import uk.gov.hmcts.reform.hmc.ApplicationParams;
import uk.gov.hmcts.reform.hmc.client.datastore.model.DataStoreCaseDetails;
import uk.gov.hmcts.reform.hmc.data.SecurityUtils;
import uk.gov.hmcts.reform.hmc.exceptions.CaseCouldNotBeFoundException;
import uk.gov.hmcts.reform.hmc.exceptions.ServiceException;
import uk.gov.hmcts.reform.hmc.exceptions.ServiceNotAuthorisedException;
import uk.gov.hmcts.reform.hmc.helper.HearingAttendanceMapper;
import uk.gov.hmcts.reform.hmc.model.hearingattendance.HearingAttendanceResponse;
import uk.gov.hmcts.reform.hmc.repository.CaseHearingRequestRepository;
import uk.gov.hmcts.reform.hmc.repository.DataStoreRepository;

import java.util.List;

import static uk.gov.hmcts.reform.hmc.exceptions.ValidationError.CASE_ACCESS_CHECK_FAILED;
import static uk.gov.hmcts.reform.hmc.exceptions.ValidationError.SERVICE_NOT_AUTHORISED;

@Service
@Slf4j
public class HearingAttendanceServiceImpl implements HearingAttendanceService {

    private final CaseHearingRequestRepository caseHearingRequestRepository;
    private final HearingAttendanceMapper hearingAttendanceMapper;
    private final DataStoreRepository dataStoreRepository;
    private final SecurityUtils securityUtils;
    private final ApplicationParams applicationParams;

    public HearingAttendanceServiceImpl(CaseHearingRequestRepository caseHearingRequestRepository,
                                         HearingAttendanceMapper hearingAttendanceMapper,
                                         @Qualifier("defaultDataStoreRepository")
                                             DataStoreRepository dataStoreRepository,
                                         SecurityUtils securityUtils,
                                         ApplicationParams applicationParams) {
        this.caseHearingRequestRepository = caseHearingRequestRepository;
        this.hearingAttendanceMapper = hearingAttendanceMapper;
        this.dataStoreRepository = dataStoreRepository;
        this.securityUtils = securityUtils;
        this.applicationParams = applicationParams;
    }

    @Override
    public HearingAttendanceResponse getHearingAttendance(String caseRef, boolean inPersonOnly, String clientS2SToken) {
        String serviceName = securityUtils.getServiceNameFromS2SToken(clientS2SToken);
        if (!applicationParams.getHearingAttendanceServices().contains(serviceName)) {
            log.warn("Hearing attendance read refused for service: {}", serviceName);
            throw new ServiceNotAuthorisedException(SERVICE_NOT_AUTHORISED);
        }

        HearingAttendanceResponse response = canUserSeeCase(caseRef, serviceName)
            ? hearingAttendanceMapper.toHearingAttendanceResponse(
                caseRef, caseHearingRequestRepository.getHearingDetails(caseRef), inPersonOnly)
            : withheld(caseRef);
        log.info("Hearing attendance read by service: {}; in person only: {}; hearings: {}; parties: {}; "
                     + "withheld: {}", serviceName, inPersonOnly, response.getCaseHearings().size(),
                 countParties(response), response.isWithheld());
        return response;
    }

    private boolean canUserSeeCase(String caseRef, String serviceName) {
        try {
            // Fetched first, so a refusal here isn't taken for CCD refusing the case.
            securityUtils.getS2SToken();
        } catch (FeignException ex) {
            throw caseCheckFailed(serviceName, "service token status " + ex.status());
        }
        try {
            DataStoreCaseDetails caseDetails = dataStoreRepository.findCaseByCaseIdUsingExternalApi(caseRef);
            if (caseDetails == null || !caseRef.equals(caseDetails.getId())) {
                throw caseCheckFailed(serviceName, "CCD reply without the case");
            }
            return true;
        } catch (CaseCouldNotBeFoundException | FeignException.Forbidden ex) {
            // One answer for both, so a caller can't find out which cases exist.
            return false;
        } catch (FeignException ex) {
            throw caseCheckFailed(serviceName, "CCD status " + ex.status());
        }
    }

    // The Feign exception isn't passed on, as the shared handler logs and returns the reply in it.
    private ServiceException caseCheckFailed(String serviceName, String reason) {
        log.error("Hearing attendance read failed for service: {}; {}", serviceName, reason);
        return new ServiceException(CASE_ACCESS_CHECK_FAILED);
    }

    private HearingAttendanceResponse withheld(String caseRef) {
        HearingAttendanceResponse response = new HearingAttendanceResponse();
        response.setCaseRef(caseRef);
        response.setWithheld(true);
        response.setCaseHearings(List.of());
        return response;
    }

    private int countParties(HearingAttendanceResponse response) {
        return response.getCaseHearings().stream()
            .mapToInt(hearing -> hearing.getPartyDetails().size())
            .sum();
    }
}
