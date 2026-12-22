package uk.gov.hmcts.reform.hmc.model.inpersonattendance;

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
@Schema(description = "Days and people only where someone is due in person today or later")
public class InPersonHearing {

    @JsonProperty("hearingID")
    @NotNull
    private Long hearingId;

    @NotNull
    private String hmcStatus;

    @Schema(description = "False when HMC can't tell everyone who is due in person, so an absence means nothing")
    @NotNull
    private boolean attendanceKnown;

    private String hmctsServiceCode;

    private String caseDeepLink;

    private List<InPersonHearingDay> hearingDaySchedule = new ArrayList<>();

    private List<InPersonParty> partyDetails = new ArrayList<>();

}
