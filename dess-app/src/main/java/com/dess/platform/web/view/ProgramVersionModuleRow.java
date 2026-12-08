package com.dess.platform.web.view;

import java.util.UUID;

/** One course attached to a program version. */
public record ProgramVersionModuleRow(UUID courseId, String courseCode,
                                      String courseTitle, int credits) {}
