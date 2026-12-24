package uk.gov.hmcts.reform.hmc.model.hearingattendance;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_EMPTY)
@Schema(description = "Days and people only where someone asked for is due today or later")
public class AttendanceHearing {

    @JsonProperty("hearingID")
    @NotNull
    private Long hearingId;

    @NotNull
    private String hmcStatus;

    @Schema(description = "False when HMC can't tell everyone asked for who is due, so an absence means nothing")
    @NotNull
    private boolean attendanceKnown;

    private String hmctsServiceCode;

    private String caseDeepLink;

    private List<AttendanceHearingDay> hearingDaySchedule = new ArrayList<>();

    private List<AttendanceParty> partyDetails = new ArrayList<>();

}
