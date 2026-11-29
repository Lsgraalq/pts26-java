package sk.uniba.fmph.dcs.power_grid;

import java.util.Optional;

// Java version of Variant[T, RequestError] from the design: holds either a value or an error.
public final class ActionResult<T> {

    private final T value;
    private final RequestError error;

    private ActionResult(final T value, final RequestError error) {
        this.value = value;
        this.error = error;
    }

    public static <T> ActionResult<T> success(final T value) {
        return new ActionResult<>(value, null);
    }

    public static <T> ActionResult<T> failure(final RequestError error) {
        return new ActionResult<>(null, error);
    }

    public static <T> ActionResult<T> failure(final String description) {
        return failure(new RequestError(description));
    }

    public boolean isSuccess() {
        return error == null;
    }

    public Optional<T> value() {
        return Optional.ofNullable(value);
    }

    public Optional<RequestError> error() {
        return Optional.ofNullable(error);
    }
}
