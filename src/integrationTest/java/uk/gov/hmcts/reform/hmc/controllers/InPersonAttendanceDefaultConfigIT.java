package uk.gov.hmcts.reform.hmc.controllers;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;
import uk.gov.hmcts.reform.hmc.BaseTest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static uk.gov.hmcts.reform.hmc.data.SecurityUtils.SERVICE_AUTHORIZATION;
import static uk.gov.hmcts.reform.hmc.exceptions.ValidationError.SERVICE_NOT_AUTHORISED;

class InPersonAttendanceDefaultConfigIT extends BaseTest {

    @Autowired
    private MockMvc mockMvc;

    @ParameterizedTest
    @ValueSource(strings = {"xui_webapp", "hmc_hmi_inbound_adapter", "sscs", "fis_hmc_api", "pcs_api", "prl-cos-api"})
    void shouldReturn403ForEveryServiceUntilOneIsAdded(String service) throws Exception {
        assertThat(applicationParams.getInPersonAttendanceServices()).isEmpty();
        mockMvc.perform(get("/inPersonAttendance/9999000000000012")
                            .header(SERVICE_AUTHORIZATION, generateDummyS2SToken(service)))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.errors[0]").value(SERVICE_NOT_AUTHORISED));
    }
}
