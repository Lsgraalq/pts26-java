package sk.uniba.fmph.dcs.power_grid;

import java.util.Optional;

// Java version of {@code Variant[T, RequestError]} from the design: holds either a value or an error.
public final class Result<T> {

    private final T value;
    private final RequestError error;

    private Result(final T value, final RequestError error) {
        this.value = value;
        this.error = error;
    }

    public static <T> Result<T> ok(final T value) {
        return new Result<>(value, null);
    }

    public static <T> Result<T> error(final RequestError error) {
        return new Result<>(null, error);
    }

    public static <T> Result<T> error(final String description) {
        return error(new RequestError(description));
    }

    public boolean isOk() {
        return error == null;
    }

    public T getValue() {
        assert isOk();
        return value;
    }

    public Optional<RequestError> getError() {
        return Optional.ofNullable(error);
    }
}
