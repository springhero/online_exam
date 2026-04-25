package com.onlineexam.platform.dto;

import java.util.List;

public record CandidateAssignmentRequest(
        List<Long> candidateIds
) {
}
