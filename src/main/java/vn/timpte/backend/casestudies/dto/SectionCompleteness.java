package vn.timpte.backend.casestudies.dto;

/** BR-82: which of sections 01 → 07 are filled in (warnings only, publishing does not need them). */
public record SectionCompleteness(boolean section01, boolean section02, boolean section03, boolean section04,
                                  boolean section05, boolean section06, boolean section07) {

    public int count() {
        boolean[] all = {section01, section02, section03, section04, section05, section06, section07};
        int count = 0;
        for (boolean done : all) if (done) count++;
        return count;
    }
}
