package in.parkease.backend.common;

public record ApiEnvelope<T>(boolean success, T data, ApiError error) {

    public static <T> ApiEnvelope<T> success(T data) {
        return new ApiEnvelope<>(true, data, null);
    }

    public static ApiEnvelope<Void> error(String code, String message) {
        return new ApiEnvelope<>(false, null, new ApiError(code, message));
    }

    public record ApiError(String code, String message) {
    }
}
