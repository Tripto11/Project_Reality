package com.projectreality.model;

/**
 * Citizen report verification workflow.
 * A report is NOT public until it reaches VERIFIED_OBSERVATION.
 * Verified Observation means the observation was checked - it is NOT
 * confirmed misconduct and never labels anyone corrupt.
 */
public enum ReportStatus {
    SUBMITTED("Submitted"),
    UNDER_REVIEW("Under Review"),
    MORE_EVIDENCE_NEEDED("More Evidence Needed"),
    VERIFIED_OBSERVATION("Verified Observation"),
    REFERRED("Referred to Authority"),
    RESPONSE_RECEIVED("Response Received"),
    CLOSED("Closed"),
    REJECTED("Rejected");

    private final String label;

    ReportStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public boolean isPublic() {
        return this == VERIFIED_OBSERVATION || this == REFERRED
                || this == RESPONSE_RECEIVED || this == CLOSED;
    }
}
