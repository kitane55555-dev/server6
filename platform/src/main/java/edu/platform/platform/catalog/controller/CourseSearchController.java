
package edu.platform.platform.catalog.controller;

import edu.platform.platform.catalog.dto.CourseSearchRequest;
import edu.platform.platform.catalog.Course;
import edu.platform.platform.catalog.repository.CourseCriteriaRepository;
import edu.platform.platform.catalog.CourseRepository;
import edu.platform.platform.catalog.specification.CourseSpecifications;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;

@RestController
@RequestMapping("/api/courses/search")
public class CourseSearchController {

    private final CourseCriteriaRepository criteriaRepository;
    private final CourseRepository courseRepository;

    public CourseSearchController(
            CourseCriteriaRepository criteriaRepository,
            CourseRepository courseRepository) {
        this.criteriaRepository = criteriaRepository;
        this.courseRepository = courseRepository;
    }

    @GetMapping("/criteria")
    public Page<Course> searchWithCriteria(
            @RequestParam(required = false) String title,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        validateSearch(minPrice, maxPrice, page, size);

        CourseSearchRequest request = createRequest(title, minPrice, maxPrice);
        Pageable pageable = createPageable(page, size);

        return criteriaRepository.search(request, pageable);
    }

    @GetMapping("/specification")
    public Page<Course> searchWithSpecification(
            @RequestParam(required = false) String title,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        validateSearch(minPrice, maxPrice, page, size);

        CourseSearchRequest request = createRequest(title, minPrice, maxPrice);
        Pageable pageable = createPageable(page, size);

        return courseRepository.findAll(
                CourseSpecifications.search(request),
                pageable
        );
    }

    private CourseSearchRequest createRequest(
            String title,
            BigDecimal minPrice,
            BigDecimal maxPrice) {

        CourseSearchRequest request = new CourseSearchRequest();
        request.setTitle(title);
        request.setMinPrice(minPrice);
        request.setMaxPrice(maxPrice);
        return request;
    }

    private Pageable createPageable(int page, int size) {
        return PageRequest.of(
                page,
                size,
                Sort.by(
                        Sort.Order.asc("price"),
                        Sort.Order.asc("id")
                )
        );
    }

    private void validateSearch(
            BigDecimal minPrice,
            BigDecimal maxPrice,
            int page,
            int size) {

        if (minPrice != null && minPrice.compareTo(BigDecimal.ZERO) < 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "minPrice must not be negative"
            );
        }

        if (maxPrice != null && maxPrice.compareTo(BigDecimal.ZERO) < 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "maxPrice must not be negative"
            );
        }

        if (minPrice != null && maxPrice != null
                && minPrice.compareTo(maxPrice) > 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "minPrice must not exceed maxPrice"
            );
        }

        if (page < 0 || size < 1) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "page must be >= 0 and size must be >= 1"
            );
        }
    }
}
