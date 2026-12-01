package vn.rikkei.cinemabox.common;

/** Email đã tồn tại (409 CONFLICT). */
public class DuplicateEmailException extends RuntimeException {
    public DuplicateEmailException(String message) {
        super(message);
    }
}