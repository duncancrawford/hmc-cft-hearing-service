package uk.gov.hmcts.reform.hmc.service;

import uk.gov.hmcts.reform.hmc.model.hearingattendance.HearingAttendanceResponse;

public interface HearingAttendanceService {

    HearingAttendanceResponse getHearingAttendance(String caseRef, boolean inPersonOnly, String clientS2SToken);
}
