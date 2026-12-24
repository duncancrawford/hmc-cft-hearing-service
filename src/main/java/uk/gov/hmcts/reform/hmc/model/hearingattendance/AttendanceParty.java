package uk.gov.hmcts.reform.hmc.model.hearingattendance;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_EMPTY)
public class AttendanceParty {

    @JsonProperty("partyID")
    @NotNull
    private String partyId;

    @Schema(allowableValues = "IND, ORG")
    @NotNull
    private String partyType;

    private String partyRole;

    private String firstName;

    private String lastName;

    private String organisationName;

    @Schema(description = "IND only: true when another person on any of the case's hearings has the same name")
    private Boolean nameShared;

}
