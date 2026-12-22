package uk.gov.hmcts.reform.hmc.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import org.hibernate.validator.constraints.LuhnCheck;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import uk.gov.hmcts.reform.hmc.exceptions.ValidationError;
import uk.gov.hmcts.reform.hmc.model.inpersonattendance.InPersonAttendanceResponse;
import uk.gov.hmcts.reform.hmc.service.InPersonAttendanceService;

import static org.springframework.http.MediaType.APPLICATION_JSON_VALUE;
import static uk.gov.hmcts.reform.hmc.data.SecurityUtils.SERVICE_AUTHORIZATION;

@RestController
@Validated
public class InPersonAttendanceController {

    private final InPersonAttendanceService inPersonAttendanceService;

    public InPersonAttendanceController(InPersonAttendanceService inPersonAttendanceService) {
        this.inPersonAttendanceService = inPersonAttendanceService;
    }

    @GetMapping(path = "/inPersonAttendance/{ccdCaseRef}", produces = APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.OK)
    @Operation(summary = "Get who is due in person at a case's hearings, today or later",
        description = "For services on this endpoint's own allow-list. Lists every hearing on the case by id and "
            + "status, with days and people only where someone is due in person, and says when HMC can't tell. If CCD "
            + "does not show the case to the user, the answer is withheld and lists no hearings.")
    @ApiResponse(responseCode = "200", description = "Success (with content)")
    @ApiResponse(responseCode = "400", description = "One or more of the following reasons:"
        + "\n1) " + ValidationError.CASE_REF_EMPTY
        + "\n2) " + ValidationError.CASE_REF_INVALID_LENGTH
        + "\n3) " + ValidationError.CASE_REF_INVALID)
    @ApiResponse(responseCode = "401", description = "Unauthorised")
    @ApiResponse(responseCode = "403", description = ValidationError.SERVICE_NOT_AUTHORISED)
    @ApiResponse(responseCode = "500", description = ValidationError.CASE_ACCESS_CHECK_FAILED)

    public InPersonAttendanceResponse getInPersonAttendance(
        @RequestHeader(SERVICE_AUTHORIZATION) String clientS2SToken,
        @PathVariable("ccdCaseRef") @Valid
        @NotEmpty(message = ValidationError.CASE_REF_EMPTY)
        @Size(min = 16, max = 16, message = ValidationError.CASE_REF_INVALID_LENGTH)
        @LuhnCheck(message = ValidationError.CASE_REF_INVALID, ignoreNonDigitCharacters = false) String ccdCaseRef) {
        return inPersonAttendanceService.getInPersonAttendance(ccdCaseRef, clientS2SToken);
    }
}
