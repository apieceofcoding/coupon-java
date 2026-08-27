package com.apiece.coupon.api;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.apiece.coupon.application.IssuanceDltReplayService;
import com.apiece.coupon.application.IssuanceDltService;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class AdminIssuanceDltControllerTest {

    private final IssuanceDltService issuanceDltService = mock(IssuanceDltService.class);
    private final IssuanceDltReplayService issuanceDltReplayService =
            mock(IssuanceDltReplayService.class);
    private final MockMvc mockMvc = MockMvcBuilders
            .standaloneSetup(new AdminIssuanceDltController(issuanceDltService, issuanceDltReplayService))
            .build();

    @Test
    @DisplayName("선택한 DLT 로그 ID를 replay한다")
    void replaysSelectedDltLogIds() throws Exception {
        when(issuanceDltReplayService.replay(List.of(7L, 8L))).thenReturn(2);

        mockMvc.perform(
                        post("/admin/issuance/dlt/replay")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"ids\":[7,8]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.replayedCount").value(2));

        verify(issuanceDltReplayService, times(1)).replay(List.of(7L, 8L));
    }
}
