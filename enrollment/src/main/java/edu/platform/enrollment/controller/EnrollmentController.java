package edu.platform.enrollment.controller;

import edu.platform.enrollment.dto.CourseOffer;
import edu.platform.enrollment.dto.CourseOfferV2;
import edu.platform.enrollment.metrics.EnrollmentMetrics;
import edu.platform.enrollment.service.EnrollmentService;
import edu.platform.enrollment.variant.CourseVariant;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.core.publisher.Mono;

import java.util.Optional;

@RestController
@RequestMapping("/api")
public class EnrollmentController {

    private static final String API_VERSION_1 = "1.0";
    private static final String API_VERSION_2 = "2.0";

    private final EnrollmentService enrollmentService;
    private final EnrollmentMetrics enrollmentMetrics;

    public EnrollmentController(
            EnrollmentService enrollmentService,
            EnrollmentMetrics enrollmentMetrics) {

        this.enrollmentService = enrollmentService;
        this.enrollmentMetrics = enrollmentMetrics;
    }

    @GetMapping("/enrollment-offers")
    public Mono<?> getEnrollmentOffer(
            @RequestParam Long courseId,
            @RequestHeader(
                    value = "API-Version",
                    required = false
            ) String apiVersion,
            @RequestHeader(
                    value = "Authorization",
                    required = false
            ) String authorizationHeader) {

        if (apiVersion == null || apiVersion.isBlank()) {
            return Mono.error(new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "API-Version header is required"
            ));
        }

        if (!API_VERSION_1.equals(apiVersion)
                && !API_VERSION_2.equals(apiVersion)) {

            return Mono.error(new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Unknown API-Version: " + apiVersion
            ));
        }

        if (API_VERSION_1.equals(apiVersion)) {
            return enrollmentService
                    .getEnrollmentOffer(
                            courseId,
                            authorizationHeader,
                            apiVersion
                    )
                    .doOnSuccess(offer -> {
                        if (offer != null) {
                            enrollmentMetrics.success(
                                    "get_enrollment_offer_v1"
                            );
                        }
                    })
                    .doOnError(error ->
                            enrollmentMetrics.error(
                                    "get_enrollment_offer_v1"
                            )
                    );
        }

        Mono<CourseOffer> offerMono = enrollmentService.getEnrollmentOffer(
                courseId,
                authorizationHeader,
                apiVersion
        );

        Mono<Optional<CourseVariant>> variantMono = enrollmentService
                .getCourseVariant(
                        courseId,
                        authorizationHeader,
                        apiVersion
                )
                .map(Optional::of)
                .onErrorResume(
                        WebClientResponseException.ServiceUnavailable.class,
                        error -> Mono.empty()
                )
                .defaultIfEmpty(Optional.empty());

        return offerMono
                .zipWith(
                        variantMono,
                        (offer, variantOptional) -> {

                            if (variantOptional.isEmpty()) {
                                return new CourseOfferV2(
                                        offer.courseId(),
                                        offer.title(),
                                        offer.description(),
                                        offer.summary(),
                                        offer.price(),
                                        null,
                                        false
                                );
                            }

                            CourseVariant variant =
                                    variantOptional.get();

                            return new CourseOfferV2(
                                    offer.courseId(),
                                    offer.title(),
                                    offer.description(),
                                    offer.summary(),
                                    offer.price(),
                                    variant.averageRating(),
                                    true
                            );
                        }
                )
                .doOnSuccess(response ->
                        enrollmentMetrics.success(
                                "get_enrollment_offer_v2"
                        )
                )
                .doOnError(error ->
                        enrollmentMetrics.error(
                                "get_enrollment_offer_v2"
                        )
                );
    }
}