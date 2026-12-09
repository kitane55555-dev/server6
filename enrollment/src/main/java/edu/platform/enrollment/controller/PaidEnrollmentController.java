
package edu.platform.enrollment.controller;

import edu.platform.enrollment.dto.PaidEnrollmentRequest;
import edu.platform.enrollment.dto.PaidEnrollmentResponse;
import edu.platform.enrollment.service.AuthenticatedUserService;
import edu.platform.enrollment.service.PaidEnrollmentSagaService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api/enrollments")
public class PaidEnrollmentController {

    private final PaidEnrollmentSagaService sagaService;
    private final AuthenticatedUserService authenticatedUserService;

    public PaidEnrollmentController(
            PaidEnrollmentSagaService sagaService,
            AuthenticatedUserService authenticatedUserService) {
        this.sagaService = sagaService;
        this.authenticatedUserService = authenticatedUserService;
    }

    @PostMapping("/paid")
    public Mono<PaidEnrollmentResponse> createPaidEnrollment(
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestBody PaidEnrollmentRequest request) {

        if (request.courseId() == null || request.amount() == null) {
            return Mono.error(new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "courseId and amount are required"
            ));
        }

        if (request.amount().signum() <= 0) {
            return Mono.error(new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "amount must be greater than zero"
            ));
        }

        if (idempotencyKey.isBlank() || idempotencyKey.length() > 255) {
            return Mono.error(new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Idempotency-Key must contain 1 to 255 characters"
            ));
        }

        return authenticatedUserService.getCurrentUser(authorization)
                .flatMap(user -> {
                    if (!"STUDENT".equals(user.role())) {
                        return Mono.error(new ResponseStatusException(
                                HttpStatus.FORBIDDEN,
                                "Only students can enroll in courses"
                        ));
                    }

                    if (request.userId() != null
                            && !request.userId().equals(user.id())) {
                        return Mono.error(new ResponseStatusException(
                                HttpStatus.FORBIDDEN,
                                "Students can enroll only themselves"
                        ));
                    }

                    PaidEnrollmentRequest trustedRequest =
                            new PaidEnrollmentRequest(
                                    request.courseId(),
                                    user.id(),
                                    request.amount(),
                                    request.mode()
                            );

                    return sagaService.start(
                            trustedRequest,
                            idempotencyKey
                    );
                });
    }
}
