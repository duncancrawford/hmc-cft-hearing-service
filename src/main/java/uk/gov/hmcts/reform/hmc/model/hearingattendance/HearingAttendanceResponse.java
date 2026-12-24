package uk.gov.hmcts.reform.hmc.model.hearingattendance;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
public class HearingAttendanceResponse {

    @NotNull
    private String caseRef;

    @Schema(description = "True when CCD refuses the user this case or has no such case, so no hearings are given")
    @NotNull
    private boolean withheld;

    @NotNull
    private List<AttendanceHearing> caseHearings;

}
