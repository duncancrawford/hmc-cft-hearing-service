package uk.gov.hmcts.reform.hmc.model.hearingattendance;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;
import uk.gov.hmcts.reform.hmc.model.Attendee;

import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
public class AttendanceHearingDay {

    @Schema(description = "UTC, with no offset. Can be in the past when the entry covers several days")
    @NotNull
    private LocalDateTime hearingStartDateTime;

    @Schema(description = "UTC, with no offset")
    private LocalDateTime hearingEndDateTime;

    private String hearingVenueId;

    @NotNull
    private List<Attendee> attendees;

}
