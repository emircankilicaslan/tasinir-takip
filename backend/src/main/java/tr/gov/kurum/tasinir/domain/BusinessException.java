package tr.gov.kurum.tasinir.domain;

/** İş kuralı ihlali; web katmanında HTTP 409 olarak döner. */
public class BusinessException extends RuntimeException {
    public BusinessException(String message) { super(message); }
}
