package com.library.publicmanager.data;

import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.auth.FirebaseAuthException;
import com.google.firebase.firestore.FirebaseFirestoreException;

import org.junit.Test;

public class ErrorMapperTest {

    @Test
    public void map_translatesFirestoreAndAuthAndNetworkErrors() {
        FirebaseFirestoreException denied = mock(FirebaseFirestoreException.class);
        when(denied.getCode()).thenReturn(FirebaseFirestoreException.Code.PERMISSION_DENIED);
        assertTrue(ErrorMapper.map(denied, "fallback").contains("Permission denied"));

        FirebaseFirestoreException unavailable = mock(FirebaseFirestoreException.class);
        when(unavailable.getCode()).thenReturn(FirebaseFirestoreException.Code.UNAVAILABLE);
        assertTrue(ErrorMapper.map(unavailable, "fallback").contains("Cloud Firestore"));

        FirebaseAuthException emailInUse = mock(FirebaseAuthException.class);
        when(emailInUse.getErrorCode()).thenReturn("ERROR_EMAIL_ALREADY_IN_USE");
        assertTrue(ErrorMapper.map(emailInUse, "fallback").contains("already exists"));

        FirebaseNetworkException networkErr = mock(FirebaseNetworkException.class);
        assertTrue(ErrorMapper.map(networkErr, "fallback").contains("Network connection unavailable"));
    }
}
