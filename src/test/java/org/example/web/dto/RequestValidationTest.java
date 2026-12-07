package org.example.web.dto;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.math.BigDecimal;
import java.util.Set;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RequestValidationTest {
    private static Validator validator;

    @BeforeAll
    static void setUpValidator() {
        validator = Validation.buildDefaultValidatorFactory().getValidator();
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidRequests")
    void invalidRequestsShouldBeRejected(String description, Object request) {
        Set<ConstraintViolation<Object>> violations = validator.validate(request);
        assertFalse(violations.isEmpty(), description);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("validRequests")
    void validRequestsShouldBeAccepted(String description, Object request) {
        Set<ConstraintViolation<Object>> violations = validator.validate(request);
        assertTrue(violations.isEmpty(), () -> violations.toString());
    }

    private static Stream<Arguments> invalidRequests() {
        return Stream.of(
                Arguments.of("blank task description",
                        new CreateTaskRequest(" ", BigDecimal.ZERO, BigDecimal.ZERO, 0)),
                Arguments.of("task description exceeds maximum",
                        new CreateTaskRequest("x".repeat(256), BigDecimal.ZERO, BigDecimal.ZERO, 0)),
                Arguments.of("null task prices",
                        new CreateTaskRequest("Task", null, null, null)),
                Arguments.of("negative task prices",
                        new CreateTaskRequest("Task", new BigDecimal("-0.01"), new BigDecimal("-1"), 0)),
                Arguments.of("invalid task decimal precision",
                        new CreateTaskRequest("Task", new BigDecimal("123456789.123"), new BigDecimal("1.001"), -1)),
                Arguments.of("blank client name",
                        new RegisterClientRequest(" ", "123")),
                Arguments.of("long client name",
                        new RegisterClientRequest("x".repeat(151), "123")),
                Arguments.of("blank client phone",
                        new RegisterClientRequest("Client", " ")),
                Arguments.of("long client phone",
                        new RegisterClientRequest("Client", "x".repeat(51))),
                Arguments.of("blank mechanic fields",
                        new RegisterMechanicRequest(" ", " ")),
                Arguments.of("long mechanic name",
                        new RegisterMechanicRequest("x".repeat(151), "Engine")),
                Arguments.of("long mechanic specialization",
                        new RegisterMechanicRequest("Mechanic", "x".repeat(101))),
                Arguments.of("blank car fields",
                        new RegisterCarRequest(" ", " ", " ", 1886, 1L)),
                Arguments.of("long car fields",
                        new RegisterCarRequest("x".repeat(51), "x".repeat(101),
                                "x".repeat(101), 1886, 1L)),
                Arguments.of("manufacturing year before boundary",
                        new RegisterCarRequest("VIN", "Brand", "Model", 1885, 1L)),
                Arguments.of("null car year",
                        new RegisterCarRequest("VIN", "Brand", "Model", null, 1L)),
                Arguments.of("null car owner",
                        new RegisterCarRequest("VIN", "Brand", "Model", 1886, null))
        );
    }

    private static Stream<Arguments> validRequests() {
        return Stream.of(
                Arguments.of("valid task boundary",
                        new CreateTaskRequest("Task", new BigDecimal("99999999.99"),
                                BigDecimal.ZERO, 0)),
                Arguments.of("valid client boundary",
                        new RegisterClientRequest("x".repeat(150), "x".repeat(50))),
                Arguments.of("valid mechanic boundary",
                        new RegisterMechanicRequest("x".repeat(150), "x".repeat(100))),
                Arguments.of("valid car boundary",
                        new RegisterCarRequest("x".repeat(50), "x".repeat(100),
                                "x".repeat(100), 1886, 1L))
        );
    }
}
