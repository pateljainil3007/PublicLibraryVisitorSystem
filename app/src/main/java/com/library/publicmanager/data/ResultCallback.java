package com.library.publicmanager.data;

/**
 * Generic asynchronous callback for repository operations.
 */
public interface ResultCallback<T> {
    void onSuccess(T result);

    void onError(String message);
}
