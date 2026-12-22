package uk.gov.hmcts.reform.hmc.service;

import uk.gov.hmcts.reform.hmc.model.inpersonattendance.InPersonAttendanceResponse;

public interface InPersonAttendanceService {

    InPersonAttendanceResponse getInPersonAttendance(String caseRef, String clientS2SToken);
}
