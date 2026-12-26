package com.digitalbank.account.exception;

public class CommentRequiredException extends RuntimeException {
    public CommentRequiredException() {
        super("Please add a comment explaining this decision.");
    }
}