package com.library.publicmanager.data;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthException;
import com.google.firebase.firestore.FirebaseFirestore;
import com.library.publicmanager.data.model.StaffAccount;

import org.junit.Test;

public class AuthRepositoryTest {

    @Test
    @SuppressWarnings("unchecked")
    public void registerStaff_existingAuthEmailResumesSignIn() {
        FirebaseAuth auth = mock(FirebaseAuth.class);
        FirebaseFirestore firestore = mock(FirebaseFirestore.class);
        Task<AuthResult> registrationTask = mock(Task.class);
        Task<AuthResult> signInTask = mock(Task.class);
        String email = "staff@example.org";
        String password = "StrongPassword123";

        when(auth.createUserWithEmailAndPassword(email, password)).thenReturn(registrationTask);
        when(registrationTask.addOnSuccessListener(any(OnSuccessListener.class))).thenReturn(registrationTask);
        when(registrationTask.addOnFailureListener(any(OnFailureListener.class))).thenAnswer(invocation -> {
            OnFailureListener listener = invocation.getArgument(0);
            listener.onFailure(new FirebaseAuthException("ERROR_EMAIL_ALREADY_IN_USE", "Already registered"));
            return registrationTask;
        });
        when(auth.signInWithEmailAndPassword(email, password)).thenReturn(signInTask);
        when(signInTask.addOnSuccessListener(any(OnSuccessListener.class))).thenReturn(signInTask);
        when(signInTask.addOnFailureListener(any(OnFailureListener.class))).thenReturn(signInTask);

        AuthRepository repository = new AuthRepository(auth, firestore);
        ResultCallback<StaffAccount> callback = mock(ResultCallback.class);
        repository.registerStaff("Library Staff", email, password, callback);

        verify(auth).signInWithEmailAndPassword(email, password);
    }
}
