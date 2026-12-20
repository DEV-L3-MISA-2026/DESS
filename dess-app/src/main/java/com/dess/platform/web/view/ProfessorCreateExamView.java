package com.dess.platform.web.view;

import java.util.List;
import java.util.Map;

import com.dess.shared.i18n.Messages;

/**
 * Professor form: create an assessment, or a retake, for one taught course.
 *
 * <p>The course comes from the teaching assignment and cannot be changed in
 * the form. For a new assessment the group choice is limited to the groups
 * of that taught offering. For a retake the course, group and type come
 * from the original assessment.</p>
 */
public final class ProfessorCreateExamView implements PageView
{
    private final PageChrome chrome;
    private final String offeringId;
    private final String retakeOfId;
    private final String originalTitle;
    private final String course;
    private final String hierarchy;
    private List<Option> courseOptions = List.of();
    private final List<Option> groupOptions;
    private final List<Option> typeOptions;
    private final Map<String, String> form;
    private final Map<String, String> errors;
    private final boolean retake;

    public ProfessorCreateExamView(String offeringId, String retakeOfId,
                                   String originalTitle, String course,
                                   String hierarchy, List<Option> groupOptions,
                                   List<Option> typeOptions,
                                   Map<String, String> form,
                                   Map<String, String> errors)
    {
        this.retake = retakeOfId != null && !retakeOfId.isBlank();
        this.chrome = PageChrome.builder(
                        Messages.get(retake
                                ? "professor.createRetake.title"
                                : "professor.createExam.title"),
                        Messages.get("professor.context"), "professor-create-exam",
                        "/WEB-INF/views/professor/create-exam.jsp")
                .description(Messages.get(retake
                        ? "professor.createRetake.description"
                        : "professor.createExam.description"))
                .breadcrumb(Messages.get("professor.courses.title"),
                        "/app/professor/courses")
                .build();
        this.offeringId = offeringId;
        this.retakeOfId = retake ? retakeOfId : "";
        this.originalTitle = originalTitle == null ? "" : originalTitle;
        this.course = course == null ? "" : course;
        this.hierarchy = hierarchy == null ? "" : hierarchy;
        this.groupOptions = List.copyOf(groupOptions);
        this.typeOptions = List.copyOf(typeOptions);
        this.form = Map.copyOf(form);
        this.errors = Map.copyOf(errors);
    }

    @Override
    public PageChrome getChrome() { return chrome; }
    public String getOfferingId() { return offeringId; }
    public String getRetakeOfId() { return retakeOfId; }
    public String getOriginalTitle() { return originalTitle; }
    public String getCourse() { return course; }
    public String getHierarchy() { return hierarchy; }
    public List<Option> getCourseOptions() { return courseOptions; }
    public ProfessorCreateExamView withCourseOptions(List<Option> options) {
        this.courseOptions = options == null ? List.of() : List.copyOf(options);
        return this;
    }
    public List<Option> getGroupOptions() { return groupOptions; }
    public List<Option> getTypeOptions() { return typeOptions; }
    public Map<String, String> getForm() { return form; }
    public Map<String, String> getErrors() { return errors; }
    public boolean isRetake() { return retake; }
}
