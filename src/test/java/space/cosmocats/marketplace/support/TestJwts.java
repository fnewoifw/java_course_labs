package space.cosmocats.marketplace.support;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.text.ParseException;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.List;

/**
 * Access tokens the way the OAuth 2.0 server would issue them, signed with the dev key
 * (src/test/resources/jwt/dev-signing-key.json). Its public part is what WireMock serves as JWKS.
 */
public final class TestJwts {

    public static final String ISSUER = "https://auth.cosmo-cats.market";
    public static final String AUDIENCE = "cosmo-cats-marketplace";

    private static final RSAKey DEV_KEY = loadDevKey();

    private TestJwts() {
    }

    /** {"keys": [public dev key]} - the body of /.well-known/jwks.json. */
    public static String jwks() {
        return new JWKSet(DEV_KEY.toPublicJWK()).toString();
    }

    public static String token(String subject, String... roles) {
        return sign(DEV_KEY, claims(subject, roles).build());
    }

    public static String expiredToken(String subject, String... roles) {
        Instant hourAgo = Instant.now().minus(Duration.ofHours(1));
        return sign(DEV_KEY, claims(subject, roles)
                .issueTime(Date.from(hourAgo.minus(Duration.ofMinutes(10))))
                .expirationTime(Date.from(hourAgo))
                .build());
    }

    private static JWTClaimsSet.Builder claims(String subject, String... roles) {
        Instant now = Instant.now();
        return new JWTClaimsSet.Builder()
                .issuer(ISSUER)
                .audience(AUDIENCE)
                .subject(subject)
                .issueTime(Date.from(now))
                .expirationTime(Date.from(now.plus(Duration.ofHours(1))))
                .claim("roles", List.of(roles));
    }

    private static String sign(RSAKey key, JWTClaimsSet claims) {
        try {
            SignedJWT jwt = new SignedJWT(
                    new JWSHeader.Builder(JWSAlgorithm.RS256).keyID(key.getKeyID()).build(), claims);
            jwt.sign(new RSASSASigner(key));
            return jwt.serialize();
        } catch (JOSEException e) {
            throw new IllegalStateException(e);
        }
    }

    private static RSAKey loadDevKey() {
        try (InputStream in = TestJwts.class.getResourceAsStream("/jwt/dev-signing-key.json")) {
            return RSAKey.parse(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } catch (ParseException e) {
            throw new IllegalStateException("Broken dev key", e);
        }
    }
}
