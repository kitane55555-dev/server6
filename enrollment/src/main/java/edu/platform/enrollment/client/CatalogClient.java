package edu.platform.enrollment.client;

import edu.platform.enrollment.dto.CourseOffer;
import edu.platform.enrollment.variant.CourseVariant;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.service.annotation.GetExchange;
import reactor.core.publisher.Mono;

public interface CatalogClient {

    @GetExchange("/api/courses/{id}/offer")
    Mono<CourseOffer> getCourseOffer(
            @PathVariable Long id,
            @RequestHeader("Authorization") String authorization,
            @RequestHeader("API-Version") String apiVersion
    );

    @GetExchange("/api/courses/{id}/variant")
    Mono<CourseVariant> getCourseVariant(
            @PathVariable Long id,
            @RequestHeader("Authorization") String authorization,
            @RequestHeader("API-Version") String apiVersion
    );
}