package com.dess.academic.application;

import com.dess.academic.domain.AcademicProgram;
import com.dess.academic.domain.ProgramVersion;

/** Résultat de la création atomique d'un programme avec sa première version. */
public record ProgramWithFirstVersion(AcademicProgram program, ProgramVersion version) {}
