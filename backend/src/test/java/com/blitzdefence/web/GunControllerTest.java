package com.blitzdefence.web;

import com.blitzdefence.domain.GameSession;
import com.blitzdefence.domain.GameStatus;
import com.blitzdefence.economy.GunPlacement;
import com.blitzdefence.economy.GunService;
import com.blitzdefence.economy.PlacedGun;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.util.List;
import java.util.NoSuchElementException;

import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(GunController.class)
class GunControllerTest {

    private static final String URL = "/api/sessions/1/guns";

    @Autowired private MockMvc mockMvc;
    @MockBean private GunService gunService;

    private static final GunPlacement STANDARD_GUN =
            new GunPlacement(4, 7, new PlacedGun("standard", 0, 0, 750));

    private static GameSession session(long steel) {
        return new GameSession("Player1", 1, 100, 1_000, steel, 1_000, 500, GameStatus.IN_PROGRESS);
    }

    private ResultActions postGun(String body) throws Exception {
        return mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    @Test
    void listsTheSessionsGuns() throws Exception {
        when(gunService.list(1L)).thenReturn(List.of(STANDARD_GUN));

        mockMvc.perform(get(URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].col").value(4))
                .andExpect(jsonPath("$[0].row").value(7))
                .andExpect(jsonPath("$[0].gun.gunId").value("standard"));
    }

    @Test
    void placingAGunReturns201WithTheGunAndUpdatedSteel() throws Exception {
        when(gunService.place(1L, 4, 7, "standard"))
                .thenReturn(new GunService.Result(STANDARD_GUN, session(250)));

        postGun("{\"col\":4,\"row\":7,\"gunId\":\"standard\"}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.gun.col").value(4))
                .andExpect(jsonPath("$.gun.gun.totalSteelSpent").value(750))
                .andExpect(jsonPath("$.session.steel").value(250));
    }

    @Test
    void anInvalidBodyIs400AndNeverReachesTheService() throws Exception {
        postGun("{\"col\":-1,\"row\":7,\"gunId\":\"standard\"}").andExpect(status().isBadRequest());
        postGun("{\"row\":7,\"gunId\":\"standard\"}").andExpect(status().isBadRequest());
        postGun("{\"col\":4,\"row\":7,\"gunId\":\"\"}").andExpect(status().isBadRequest());

        verify(gunService, never()).place(anyLong(), anyInt(), anyInt(), anyString());
    }

    @Test
    void anUnknownGunIs400() throws Exception {
        when(gunService.place(1L, 4, 7, "railgun"))
                .thenThrow(new IllegalArgumentException("Unknown gun id: railgun"));

        postGun("{\"col\":4,\"row\":7,\"gunId\":\"railgun\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Unknown gun id: railgun"));
    }

    @Test
    void aTakenTileOrShortageIs409() throws Exception {
        when(gunService.place(1L, 4, 7, "standard"))
                .thenThrow(new IllegalStateException("Tile (4, 7) is already taken"));

        postGun("{\"col\":4,\"row\":7,\"gunId\":\"standard\"}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("Tile (4, 7) is already taken"));
    }

    @Test
    void aConcurrentSessionUpdateIs409() throws Exception {
        when(gunService.place(1L, 4, 7, "standard"))
                .thenThrow(new OptimisticLockingFailureException("stale"));

        postGun("{\"col\":4,\"row\":7,\"gunId\":\"standard\"}").andExpect(status().isConflict());
    }

    @Test
    void aMissingSessionIs404() throws Exception {
        when(gunService.place(1L, 4, 7, "standard"))
                .thenThrow(new NoSuchElementException("No game session 1"));

        postGun("{\"col\":4,\"row\":7,\"gunId\":\"standard\"}").andExpect(status().isNotFound());
    }

    @Test
    void sellingAGunReturnsTheSoldGunAndRefundedSteel() throws Exception {
        when(gunService.sell(1L, 4, 7)).thenReturn(new GunService.Result(STANDARD_GUN, session(625)));

        mockMvc.perform(delete(URL + "/4/7"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.gun.gun.gunId").value("standard"))
                .andExpect(jsonPath("$.session.steel").value(625));
    }

    @Test
    void sellingAnEmptyTileIs404() throws Exception {
        when(gunService.sell(1L, 4, 7)).thenThrow(new NoSuchElementException("No gun at (4, 7)"));

        mockMvc.perform(delete(URL + "/4/7")).andExpect(status().isNotFound());
    }
}
