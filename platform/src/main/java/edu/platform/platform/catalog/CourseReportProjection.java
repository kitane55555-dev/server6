
package edu.platform.platform.catalog;

public interface CourseReportProjection {

    Long getCourseId();

    String getTitle();

    Long getActiveCount();

    Double getAverageRating();
}