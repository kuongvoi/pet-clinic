package org.springframework.samples.petclinic.security;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.samples.petclinic.model.RefreshToken;
import org.springframework.samples.petclinic.repository.RefreshTokenRepository;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RefreshTokenServiceTests {

    private static final String OLD_TOKEN = "old-refresh-token";
    private static final String NEW_TOKEN = "new-refresh-token";
    private static final String USERNAME = "admin";
    private static final long REFRESH_EXPIRATION_MS = 604800000L; // 7 ngày

    @Mock
    private RefreshTokenRepository refreshTokenRepository;

    @Mock
    private UserDetailsService userDetailsService;

    @Mock
    private JwtTokenUtil jwtTokenUtil;

    @InjectMocks
    private RefreshTokenService refreshTokenService;

    private RefreshToken buildToken(String token, boolean revoked, Instant expiryDate) {
        RefreshToken refreshToken = new RefreshToken();
        refreshToken.setToken(token);
        refreshToken.setUsername(USERNAME);
        refreshToken.setRevoked(revoked);
        refreshToken.setExpiryDate(expiryDate);
        refreshToken.setCreatedAt(Instant.now().minus(1, ChronoUnit.DAYS));
        return refreshToken;
    }

    private UserDetails buildUserDetails(boolean enabled) {
        return new User(USERNAME, "encoded-password", enabled, true, true, true,
            List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));
    }

    @Test
    void refreshAccessToken_validToken_returnsNewTokenPair() {
        RefreshToken oldToken = buildToken(OLD_TOKEN, false, Instant.now().plus(1, ChronoUnit.DAYS));
        UserDetails userDetails = buildUserDetails(true);

        when(refreshTokenRepository.findByToken(OLD_TOKEN)).thenReturn(Optional.of(oldToken));
        when(userDetailsService.loadUserByUsername(USERNAME)).thenReturn(userDetails);
        when(jwtTokenUtil.generateToken(userDetails)).thenReturn("new-access-token");
        when(jwtTokenUtil.generateRefreshToken()).thenReturn(NEW_TOKEN);
        when(jwtTokenUtil.getRefreshExpiration()).thenReturn(REFRESH_EXPIRATION_MS);
        when(refreshTokenRepository.save(any(RefreshToken.class))).thenAnswer(invocation -> invocation.getArgument(0));

        RefreshTokenResult result = refreshTokenService.refreshAccessToken(OLD_TOKEN);

        assertThat(result.accessToken()).isEqualTo("new-access-token");
        assertThat(result.refreshToken()).isEqualTo(NEW_TOKEN);
        assertThat(result.userDetails().getUsername()).isEqualTo(USERNAME);

        ArgumentCaptor<RefreshToken> captor = ArgumentCaptor.forClass(RefreshToken.class);
        verify(refreshTokenRepository, org.mockito.Mockito.times(2)).save(captor.capture());

        RefreshToken savedOldToken = captor.getAllValues().get(0);
        assertThat(savedOldToken.getToken()).isEqualTo(OLD_TOKEN);
        assertThat(savedOldToken.isRevoked()).isTrue();

        RefreshToken savedNewToken = captor.getAllValues().get(1);
        assertThat(savedNewToken.getToken()).isEqualTo(NEW_TOKEN);
        assertThat(savedNewToken.getUsername()).isEqualTo(USERNAME);
        assertThat(savedNewToken.isRevoked()).isFalse();
        Instant expectedExpiry = Instant.now().plusMillis(REFRESH_EXPIRATION_MS);
        assertThat(savedNewToken.getExpiryDate()).isCloseTo(expectedExpiry, org.assertj.core.api.Assertions.within(5, ChronoUnit.SECONDS));
    }

    @Test
    void refreshAccessToken_revokedToken_throwsSecurityException() {
        RefreshToken revokedToken = buildToken(OLD_TOKEN, true, Instant.now().plus(1, ChronoUnit.DAYS));
        when(refreshTokenRepository.findByToken(OLD_TOKEN)).thenReturn(Optional.of(revokedToken));

        assertThrows(SecurityException.class, () -> refreshTokenService.refreshAccessToken(OLD_TOKEN));

        verify(jwtTokenUtil, never()).generateToken(any());
        verify(refreshTokenRepository, never()).save(any());
    }

    @Test
    void refreshAccessToken_expiredToken_throwsTokenExpiredException() {
        RefreshToken expiredToken = buildToken(OLD_TOKEN, false, Instant.now().minus(1, ChronoUnit.DAYS));
        when(refreshTokenRepository.findByToken(OLD_TOKEN)).thenReturn(Optional.of(expiredToken));

        assertThrows(TokenExpiredException.class, () -> refreshTokenService.refreshAccessToken(OLD_TOKEN));

        verify(jwtTokenUtil, never()).generateToken(any());
        verify(refreshTokenRepository, never()).save(any());
    }

    @Test
    void refreshAccessToken_tokenNotFound_throwsSecurityException() {
        when(refreshTokenRepository.findByToken("unknown-token")).thenReturn(Optional.empty());

        assertThrows(SecurityException.class, () -> refreshTokenService.refreshAccessToken("unknown-token"));

        verify(refreshTokenRepository, never()).save(any());
    }

    @Test
    void refreshAccessToken_userDisabled_throwsSecurityException() {
        RefreshToken oldToken = buildToken(OLD_TOKEN, false, Instant.now().plus(1, ChronoUnit.DAYS));
        UserDetails disabledUser = buildUserDetails(false);

        when(refreshTokenRepository.findByToken(OLD_TOKEN)).thenReturn(Optional.of(oldToken));
        when(userDetailsService.loadUserByUsername(USERNAME)).thenReturn(disabledUser);

        assertThrows(SecurityException.class, () -> refreshTokenService.refreshAccessToken(OLD_TOKEN));

        verify(refreshTokenRepository, never()).save(any());
    }

    @Test
    void refreshAccessToken_userDeleted_throwsSecurityException() {
        RefreshToken oldToken = buildToken(OLD_TOKEN, false, Instant.now().plus(1, ChronoUnit.DAYS));

        when(refreshTokenRepository.findByToken(OLD_TOKEN)).thenReturn(Optional.of(oldToken));
        when(userDetailsService.loadUserByUsername(USERNAME)).thenThrow(new UsernameNotFoundException(USERNAME));

        assertThrows(SecurityException.class, () -> refreshTokenService.refreshAccessToken(OLD_TOKEN));

        verify(refreshTokenRepository, never()).save(any());
    }

    @Test
    void revoke_existingToken_setsRevokedTrue() {
        RefreshToken token = buildToken(OLD_TOKEN, false, Instant.now().plus(1, ChronoUnit.DAYS));
        when(refreshTokenRepository.findByToken(OLD_TOKEN)).thenReturn(Optional.of(token));

        refreshTokenService.revoke(OLD_TOKEN);

        ArgumentCaptor<RefreshToken> captor = ArgumentCaptor.forClass(RefreshToken.class);
        verify(refreshTokenRepository).save(captor.capture());
        assertThat(captor.getValue().isRevoked()).isTrue();
    }

    @Test
    void revoke_nonExistentToken_doesNothing() {
        when(refreshTokenRepository.findByToken("unknown-token")).thenReturn(Optional.empty());

        refreshTokenService.revoke("unknown-token");

        verify(refreshTokenRepository, never()).save(any());
    }
}
