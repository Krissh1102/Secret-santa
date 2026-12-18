package com.secretsanta.exception;

public class ApiException extends RuntimeException {
    private final int status;
    public ApiException(int status, String message) { super(message); this.status = status; }
    public int status() { return status; }

    public static ApiException bad(String m) { return new ApiException(400, m); }
    public static ApiException forbidden(String m) { return new ApiException(403, m); }
    public static ApiException notFound() { return new ApiException(404, "Not found"); }
    public static ApiException conflict(String m) { return new ApiException(409, m); }
    public static ApiException unprocessable(String m) { return new ApiException(422, m); }
}
