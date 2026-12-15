
package com.calibo.attendance.common.exception;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.http.MediaType;

import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import org.springframework.web.bind.annotation.*;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class GlobalExceptionHandlerWebTest {

    private MockMvc mockMvc;

    private LocalValidatorFactoryBean validator;

    @BeforeEach
    void setUp() {

        validator = new LocalValidatorFactoryBean();

        validator.afterPropertiesSet();

        mockMvc = MockMvcBuilders
                .standaloneSetup(new TestController())
                .setControllerAdvice(
                        new GlobalExceptionHandler()
                )
                .setValidator(validator)
                .build();
    }

    @AfterEach
    void tearDown() {

        if (validator != null) {
            validator.close();
        }
    }

    @RestController
    @RequestMapping("/test/errors")
    static class TestController {

        @GetMapping("/not-found")
        public void notFound() {

            throw new ResourceNotFoundException(
                    "Learner not found"
            );
        }

        @GetMapping("/duplicate")
        public void duplicate() {

            throw new DuplicateResourceException(
                    "Username already exists"
            );
        }

        @GetMapping("/business-rule")
        public void businessRule() {

            throw new BusinessRuleException(
                    "Attendance cannot be marked on a holiday"
            );
        }

        @GetMapping("/bad-request")
        public void badRequest() {

            throw new BadRequestException(
                    "Invalid request"
            );
        }

        @GetMapping("/unauthorized")
        public void unauthorized() {

            throw new UnauthorizedException();
        }

        @GetMapping("/forbidden")
        public void forbidden() {

            throw new ForbiddenException();
        }

        @GetMapping("/conflict")
        public void conflict() {

            throw new ConflictException(
                    "Record already modified"
            );
        }

        @GetMapping("/unexpected")
        public void unexpected() {

            throw new RuntimeException(
                    "Sensitive internal information"
            );
        }

        @GetMapping("/parameter")
        public String parameter(
                @RequestParam("batchId") Long batchId) {

            return batchId.toString();
        }

        @GetMapping("/positive")
        public String positive(
                @RequestParam("id")
                @Positive Long id) {

            return id.toString();
        }

        @GetMapping("/header")
        public String header(
                @RequestHeader("X-Test-Header")
                String value) {

            return value;
        }

        @PostMapping(
                value = "/validate",
                consumes = MediaType.APPLICATION_JSON_VALUE,
                produces = MediaType.APPLICATION_JSON_VALUE
        )
        public TestRequest validate(
                @Valid @RequestBody TestRequest request) {

            return request;
        }
    }

    record TestRequest(

            @NotBlank(
                    message = "Name is required"
            )
            String name

    ) {}

    @Test
    void shouldReturn404ForMissingResource()
            throws Exception {

        mockMvc.perform(
                        get("/test/errors/not-found")
                )
                .andExpect(status().isNotFound())
                .andExpect(
                        jsonPath("$.success").value(false)
                )
                .andExpect(
                        jsonPath("$.status").value(404)
                )
                .andExpect(
                        jsonPath("$.message")
                                .value("Learner not found")
                )
                .andExpect(
                        jsonPath("$.path")
                                .value("/test/errors/not-found")
                )
                .andExpect(
                        jsonPath("$.timestamp").exists()
                )
                .andExpect(
                        jsonPath("$.fieldErrors").isArray()
                );
    }

    @Test
    void shouldReturn409ForDuplicateResource()
            throws Exception {

        mockMvc.perform(
                        get("/test/errors/duplicate")
                )
                .andExpect(status().isConflict())
                .andExpect(
                        jsonPath("$.message")
                                .value("Username already exists")
                );
    }

    @Test
    void shouldReturn422ForBusinessRuleViolation()
            throws Exception {

        mockMvc.perform(
                        get("/test/errors/business-rule")
                )
                .andExpect(status().is(422))
                .andExpect(
                        jsonPath("$.error")
                                .value("Unprocessable Content")
                );
    }

    @Test
    void shouldReturn400ForBadRequest()
            throws Exception {

        mockMvc.perform(
                        get("/test/errors/bad-request")
                )
                .andExpect(status().isBadRequest())
                .andExpect(
                        jsonPath("$.status").value(400)
                );
    }

    @Test
    void shouldReturn401ForUnauthorized()
            throws Exception {

        mockMvc.perform(
                        get("/test/errors/unauthorized")
                )
                .andExpect(status().isUnauthorized())
                .andExpect(
                        jsonPath("$.status").value(401)
                );
    }

    @Test
    void shouldReturn403ForForbidden()
            throws Exception {

        mockMvc.perform(
                        get("/test/errors/forbidden")
                )
                .andExpect(status().isForbidden())
                .andExpect(
                        jsonPath("$.status").value(403)
                );
    }

    @Test
    void shouldReturn409ForConflict()
            throws Exception {

        mockMvc.perform(
                        get("/test/errors/conflict")
                )
                .andExpect(status().isConflict())
                .andExpect(
                        jsonPath("$.status").value(409)
                );
    }

    @Test
    void shouldReturnSafe500Response()
            throws Exception {

        mockMvc.perform(
                        get("/test/errors/unexpected")
                )
                .andExpect(
                        status().isInternalServerError()
                )
                .andExpect(
                        jsonPath("$.message")
                                .value(
                                        "An unexpected error occurred"
                                )
                )
                .andExpect(
                        content().string(
                                not(containsString(
                                        "Sensitive internal information"
                                ))
                        )
                )
                .andExpect(
                        jsonPath("$.trace").doesNotExist()
                )
                .andExpect(
                        jsonPath("$.exception").doesNotExist()
                );
    }

    @Test
    void shouldRejectMissingRequestParameter()
            throws Exception {

        mockMvc.perform(
                        get("/test/errors/parameter")
                )
                .andExpect(status().isBadRequest())
                .andExpect(
                        jsonPath("$.fieldErrors[0].field")
                                .value("batchId")
                );
    }

    @Test
    void shouldRejectInvalidParameterType()
            throws Exception {

        mockMvc.perform(
                        get("/test/errors/parameter")
                                .param("batchId", "abc")
                )
                .andExpect(status().isBadRequest())
                .andExpect(
                        jsonPath("$.fieldErrors[0].field")
                                .value("batchId")
                );
    }

    @Test
    void shouldRejectNonPositiveParameter()
            throws Exception {

        mockMvc.perform(
                        get("/test/errors/positive")
                                .param("id", "0")
                )
                .andExpect(status().isBadRequest())
                .andExpect(
                        jsonPath("$.fieldErrors").isNotEmpty()
                );
    }

    @Test
    void shouldRejectMissingRequestHeader()
            throws Exception {

        mockMvc.perform(
                        get("/test/errors/header")
                )
                .andExpect(status().isBadRequest())
                .andExpect(
                        jsonPath("$.fieldErrors[0].field")
                                .value("X-Test-Header")
                );
    }

    @Test
    void shouldRejectInvalidRequestBody()
            throws Exception {

        mockMvc.perform(
                        post("/test/errors/validate")
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content("""
                                        {
                                            "name": ""
                                        }
                                        """)
                )
                .andExpect(status().isBadRequest())
                .andExpect(
                        jsonPath("$.message")
                                .value("Request validation failed")
                )
                .andExpect(
                        jsonPath("$.fieldErrors[0].field")
                                .value("name")
                )
                .andExpect(
                        jsonPath("$.fieldErrors[0].message")
                                .value("Name is required")
                );
    }

    @Test
    void shouldRejectMalformedJson()
            throws Exception {

        mockMvc.perform(
                        post("/test/errors/validate")
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content("{invalid-json")
                )
                .andExpect(status().isBadRequest())
                .andExpect(
                        jsonPath("$.message")
                                .value(
                                        "Malformed JSON or invalid request body"
                                )
                );
    }

    @Test
    void shouldRejectMissingRequestBody()
            throws Exception {

        mockMvc.perform(
                        post("/test/errors/validate")
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                )
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldRejectUnsupportedHttpMethod()
            throws Exception {

        mockMvc.perform(
                        post("/test/errors/not-found")
                )
                .andExpect(
                        status().isMethodNotAllowed()
                )
                .andExpect(
                        header().string(
                                "Allow",
                                containsString("GET")
                        )
                )
                .andExpect(
                        jsonPath("$.status").value(405)
                );
    }

    @Test
    void shouldRejectUnsupportedContentType()
            throws Exception {

        mockMvc.perform(
                        post("/test/errors/validate")
                                .contentType(
                                        MediaType.TEXT_PLAIN
                                )
                                .content("plain text")
                )
                .andExpect(
                        status().isUnsupportedMediaType()
                )
                .andExpect(
                        jsonPath("$.status").value(415)
                );
    }

    @Test
    void shouldRejectUnsupportedResponseFormat()
            throws Exception {

        mockMvc.perform(
                        post("/test/errors/validate")
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .accept(
                                        MediaType.APPLICATION_XML
                                )
                                .content("""
                                        {
                                            "name": "Learner"
                                        }
                                        """)
                )
                .andExpect(status().isNotAcceptable())
                .andExpect(content().string(""));
    }

    @Test
    void shouldHandleUnknownEndpoint()
            throws Exception {

        mockMvc.perform(
                        get("/test/errors/unknown")
                )
                .andExpect(status().isNotFound())
                .andExpect(
                        jsonPath("$.status").value(404)
                );
    }

    @Test
    void shouldAcceptValidRequest()
            throws Exception {

        mockMvc.perform(
                        post("/test/errors/validate")
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content("""
                                        {
                                            "name": "Learner"
                                        }
                                        """)
                )
                .andExpect(status().isOk())
                .andExpect(
                        jsonPath("$.name").value("Learner")
                );
    }
}
