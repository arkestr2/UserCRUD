package com.example.usercrud.controller;

import com.example.usercrud.dto.UserListResponseDto;
import com.example.usercrud.dto.UserRequestDto;
import com.example.usercrud.dto.UserResponseDto;
import com.example.usercrud.exception.UserNotFoundException;
import com.example.usercrud.service.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(UserController.class)
class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    private static final Instant CREATED_AT = Instant.parse("2026-01-01T00:00:00Z");

    private static UserResponseDto user() {
        return new UserResponseDto(1L, "test", "test@email.com", 30, CREATED_AT);
    }

    @Test
    void findAllReturnsDataEnvelope() throws Exception {
        when(userService.findAll()).thenReturn(new UserListResponseDto(List.of(user())));

        mockMvc.perform(get("/users"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].id").value(1))
                .andExpect(jsonPath("$.data[0].name").value("test"))
                .andExpect(jsonPath("$.data[0].email").value("test@email.com"))
                .andExpect(jsonPath("$.data[0].age").value(30))
                .andExpect(jsonPath("$.data[0].createdAt").exists());
    }

    @Test
    void findAllEmptyReturnsEmptyDataArray() throws Exception {
        when(userService.findAll()).thenReturn(new UserListResponseDto(List.of()));

        mockMvc.perform(get("/users"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").isEmpty());
    }

    @Test
    void findByIdValidReturnsUserResponseDto() throws Exception {
        when(userService.findById(1L)).thenReturn(user());

        mockMvc.perform(get("/users/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("test"));
    }

    @Test
    void findByIdNonexistentReturns404ProblemDetail() throws Exception {
        when(userService.findById(99L)).thenThrow(new UserNotFoundException(99L));

        mockMvc.perform(get("/users/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("User Not Found"))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.detail").value("User not found by ID: 99"));
    }

    @Test
    void saveValidReturnsUserResponseDto() throws Exception {
        when(userService.save(any())).thenReturn(user());

        mockMvc.perform(post("/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"test\",\"email\":\"test@email.com\",\"age\":30}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));

        verify(userService).save(new UserRequestDto("test", "test@email.com", 30));
    }

    @Test
    void saveInvalidReturns400() throws Exception {
        mockMvc.perform(post("/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"\",\"email\":\"not-an-email\",\"age\":17}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Bad Request"));

        verify(userService, never()).save(any());
    }

    @Test
    void saveMalformedJsonReturns400() throws Exception {
        mockMvc.perform(post("/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{broken"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Bad Request"));
    }

    @Test
    void updateValidReturnsUserResponseDto() throws Exception {
        when(userService.update(eq(1L), any()))
                .thenReturn(new UserResponseDto(1L, "updated_name", "updated@email.com", 30, CREATED_AT));

        mockMvc.perform(put("/users/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"updated_name\",\"email\":\"updated@email.com\",\"age\":30}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("updated_name"));

        verify(userService).update(1L, new UserRequestDto("updated_name", "updated@email.com", 30));
    }

    @Test
    void updateInvalidReturns400() throws Exception {
        mockMvc.perform(put("/users/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"test\",\"email\":\"not-an-email\",\"age\":30}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Bad Request"));

        verify(userService, never()).update(any(), any());
    }

    @Test
    void deleteValidCallsServiceAndReturns200() throws Exception {
        mockMvc.perform(delete("/users/1"))
                .andExpect(status().isOk());

        verify(userService).delete(1L);
    }

    @Test
    void nonNumericIdReturns400() throws Exception {
        mockMvc.perform(get("/users/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Bad Request"));
    }
}