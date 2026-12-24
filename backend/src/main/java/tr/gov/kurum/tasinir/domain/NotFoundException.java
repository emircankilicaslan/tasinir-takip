package tr.gov.kurum.tasinir.domain;

public class NotFoundException extends RuntimeException {
    public NotFoundException(String what) { super(what + " bulunamadı"); }
}
