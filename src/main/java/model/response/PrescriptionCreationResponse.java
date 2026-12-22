package model.response;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public final class PrescriptionCreationResponse {
    private final Long id;
    private final boolean created;
}
