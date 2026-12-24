package tr.gov.kurum.tasinir.domain;

/** Bu arayüzü uygulayan varlıkların her değişikliği audit_logs tablosuna yazılır. */
public interface Audited {
    Long getId();
}
