package vn.rikkei.cinemabox.booking;

/** Suất chiếu không đủ ghế (409 NOT_ENOUGH_SEATS). */
public class NotEnoughSeatsException extends RuntimeException {
    public NotEnoughSeatsException(String message) {
        super(message);
    }
}