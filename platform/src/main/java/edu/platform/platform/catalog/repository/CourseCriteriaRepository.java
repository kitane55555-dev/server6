package edu.platform.platform.catalog.repository;

import edu.platform.platform.catalog.dto.CourseSearchRequest;
import edu.platform.platform.catalog.Course;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Repository
public class CourseCriteriaRepository {

    @PersistenceContext
    private EntityManager entityManager;

    public Page<Course> search(
            CourseSearchRequest request,
            Pageable pageable) {

        CriteriaBuilder cb = entityManager.getCriteriaBuilder();

        CriteriaQuery<Course> query = cb.createQuery(Course.class);
        Root<Course> course = query.from(Course.class);

        List<Predicate> predicates = buildPredicates(request, cb, course);

        query.select(course)
                .where(predicates.toArray(new Predicate[0]))
                .orderBy(
                        cb.asc(course.get("price")),
                        cb.asc(course.get("id"))
                );

        TypedQuery<Course> typedQuery = entityManager.createQuery(query);
        typedQuery.setFirstResult((int) pageable.getOffset());
        typedQuery.setMaxResults(pageable.getPageSize());

        List<Course> courses = typedQuery.getResultList();

        CriteriaQuery<Long> countQuery = cb.createQuery(Long.class);
        Root<Course> countRoot = countQuery.from(Course.class);

        List<Predicate> countPredicates =
                buildPredicates(request, cb, countRoot);

        countQuery.select(cb.count(countRoot))
                .where(countPredicates.toArray(new Predicate[0]));

        Long total = entityManager.createQuery(countQuery).getSingleResult();

        return new PageImpl<>(courses, pageable, total);
    }

    private List<Predicate> buildPredicates(
            CourseSearchRequest request,
            CriteriaBuilder cb,
            Root<Course> course) {

        List<Predicate> predicates = new ArrayList<>();

        if (request.getTitle() != null && !request.getTitle().isBlank()) {
            String title = request.getTitle()
                    .toLowerCase(Locale.ROOT)
                    .replace("\\", "\\\\")
                    .replace("%", "\\%")
                    .replace("_", "\\_");

            predicates.add(
                    cb.like(
                            cb.lower(course.get("title")),
                            "%" + title + "%",
                            '\\'
                    )
            );
        }

        if (request.getMinPrice() != null) {
            predicates.add(
                    cb.greaterThanOrEqualTo(
                            course.get("price"),
                            request.getMinPrice()
                    )
            );
        }

        if (request.getMaxPrice() != null) {
            predicates.add(
                    cb.lessThanOrEqualTo(
                            course.get("price"),
                            request.getMaxPrice()
                    )
            );
        }

        return predicates;
    }
}
