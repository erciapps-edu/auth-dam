package es.ercilla.util;

import com.google.api.client.googleapis.auth.oauth2.GoogleIdToken;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdTokenVerifier;
import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.api.client.json.gson.GsonFactory;

import java.util.List;

public class GoogleService {

    private static final String CLIENT_ID =
            System.getenv("GOOGLE_CLIENT_ID");

    private final GoogleIdTokenVerifier verifier =
            new GoogleIdTokenVerifier.Builder(
                    new NetHttpTransport(),
                    GsonFactory.getDefaultInstance())
                    .setAudience(List.of(CLIENT_ID))
                    .build();

    public GoogleIdToken.Payload verificar(String token) throws Exception {

        GoogleIdToken idToken = verifier.verify(token);

        if (idToken == null)
            throw new Exception("Token de Google no válido");

        return idToken.getPayload();
    }
}