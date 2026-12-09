
package edu.platform.enrollment.controller;

import edu.platform.enrollment.dto.EnrollmentRequest;
import edu.platform.enrollment.dto.EnrollmentResponse;
import edu.platform.enrollment.service.AuthenticatedUserService;
import edu.platform.enrollment.service.EnrollmentPersistenceService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api/enrollments")
public class EnrollmentWriteController {

    private final EnrollmentPersistenceService persistenceService;
    private final AuthenticatedUserService authenticatedUserService;

    public EnrollmentWriteController(
            EnrollmentPersistenceService persistenceService,
            AuthenticatedUserService authenticatedUserService) {
        this.persistenceService = persistenceService;
        this.authenticatedUserService = authenticatedUserService;
    }

    @PostMapping
    public Mono<EnrollmentResponse> createEnrollment(
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestBody EnrollmentRequest request) {

        if (request.courseId() == null) {
            return Mono.error(new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "courseId is required"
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

                    return persistenceService.create(
                            request.courseId(),
                            user.id(),
                            idempotencyKey
                    );
                });
    }
}
