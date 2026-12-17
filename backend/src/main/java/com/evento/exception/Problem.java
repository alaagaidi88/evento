package com.evento.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

public final class Problem {
    private Problem() {}
    public static ResponseStatusException missing(String what) { return new ResponseStatusException(HttpStatus.NOT_FOUND, what + " not found"); }
    public static ResponseStatusException invalid(String message) { return new ResponseStatusException(HttpStatus.BAD_REQUEST, message); }
    public static ResponseStatusException conflict(String message) { return new ResponseStatusException(HttpStatus.CONFLICT, message); }
    public static ResponseStatusException forbidden() { return new ResponseStatusException(HttpStatus.FORBIDDEN, "You do not have access to this resource"); }
}
