package com.dess.academic.application;

import java.util.UUID;

/** Read view of a class group for other modules. */
public record StudentGroupView(UUID id, String code, String name,
                               String owningUnitId, boolean active)
{
}
