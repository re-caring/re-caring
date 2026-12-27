package com.recaring.device.implement;

import com.recaring.device.dataaccess.entity.WardDeviceToken;
import com.recaring.device.dataaccess.repository.WardDeviceTokenRepository;
import com.recaring.device.event.DeviceTokenRevokedEvent;
import com.recaring.device.fixture.DeviceFixture;
import com.recaring.device.vo.DeviceTokenHash;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;

@ExtendWith(MockitoExtension.class)
@DisplayName("WardDeviceTokenManager 단위 테스트")
class WardDeviceTokenManagerTest {

    @InjectMocks
    private WardDeviceTokenManager wardDeviceTokenManager;

    @Mock
    private WardDeviceTokenRepository wardDeviceTokenRepository;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @Captor
    private ArgumentCaptor<WardDeviceToken> tokenCaptor;

    @Captor
    private ArgumentCaptor<DeviceTokenRevokedEvent> revokedCaptor;

    @Test
    @DisplayName("발급 이력이 없는 보호대상자는 반환한 원문 토큰의 해시만 새 행에 저장된다")
    void issueToken_saves_only_hash_of_returned_token_when_no_previous_token() {
        // given
        given(wardDeviceTokenRepository.findByWardKey(DeviceFixture.WARD_KEY)).willReturn(Optional.empty());

        // when
        String issued = wardDeviceTokenManager.issueToken(DeviceFixture.WARD_KEY);

        // then
        then(wardDeviceTokenRepository).should().save(tokenCaptor.capture());
        WardDeviceToken saved = tokenCaptor.getValue();
        assertThat(saved.getWardKey()).isEqualTo(DeviceFixture.WARD_KEY);
        assertThat(saved.getTokenHash()).isEqualTo(DeviceTokenHash.of(issued).value());
        assertThat(saved.getTokenHash()).isNotEqualTo(issued);
        then(eventPublisher).should(never()).publishEvent(any());
    }

    @Test
    @DisplayName("재발급하면 새 토큰이 아니라 직전 토큰의 해시로 폐기 이벤트를 발행한다")
    void issueToken_publishes_revocation_for_previous_token_hash_on_reissue() {
        // given
        WardDeviceToken existing = DeviceFixture.createDeviceToken(DeviceFixture.WARD_KEY);
        given(wardDeviceTokenRepository.findByWardKey(DeviceFixture.WARD_KEY)).willReturn(Optional.of(existing));

        // when
        String issued = wardDeviceTokenManager.issueToken(DeviceFixture.WARD_KEY);

        // then
        then(eventPublisher).should().publishEvent(revokedCaptor.capture());
        assertThat(revokedCaptor.getValue().wardKey()).isEqualTo(DeviceFixture.WARD_KEY);
        assertThat(revokedCaptor.getValue().tokenHash()).isEqualTo(DeviceFixture.createDeviceTokenHash());
        assertThat(existing.getTokenHash()).isEqualTo(DeviceTokenHash.of(issued).value());
    }

    @Test
    @DisplayName("재발급은 기존 행을 갱신할 뿐 새 행을 저장하지 않는다")
    void issueToken_does_not_insert_new_row_on_reissue() {
        // given
        WardDeviceToken existing = DeviceFixture.createDeviceToken(DeviceFixture.WARD_KEY);
        given(wardDeviceTokenRepository.findByWardKey(DeviceFixture.WARD_KEY)).willReturn(Optional.of(existing));

        // when
        wardDeviceTokenManager.issueToken(DeviceFixture.WARD_KEY);

        // then
        then(wardDeviceTokenRepository).should(never()).save(any());
    }

    @Test
    @DisplayName("탈퇴로 토큰을 지우면 보유하던 토큰의 해시로 폐기 이벤트를 발행한다")
    void deleteByWardKey_publishes_revocation_for_held_token_hash() {
        // given
        WardDeviceToken existing = DeviceFixture.createDeviceToken(DeviceFixture.WARD_KEY);
        given(wardDeviceTokenRepository.findByWardKey(DeviceFixture.WARD_KEY)).willReturn(Optional.of(existing));

        // when
        wardDeviceTokenManager.deleteByWardKey(DeviceFixture.WARD_KEY);

        // then
        then(wardDeviceTokenRepository).should().deleteByWardKey(DeviceFixture.WARD_KEY);
        then(eventPublisher).should().publishEvent(revokedCaptor.capture());
        assertThat(revokedCaptor.getValue().wardKey()).isEqualTo(DeviceFixture.WARD_KEY);
        assertThat(revokedCaptor.getValue().tokenHash()).isEqualTo(DeviceFixture.createDeviceTokenHash());
    }

    @Test
    @DisplayName("발급받은 토큰이 없는 회원이 탈퇴하면 폐기 이벤트를 발행하지 않는다")
    void deleteByWardKey_publishes_nothing_when_no_token() {
        // given
        given(wardDeviceTokenRepository.findByWardKey(DeviceFixture.WARD_KEY)).willReturn(Optional.empty());

        // when
        wardDeviceTokenManager.deleteByWardKey(DeviceFixture.WARD_KEY);

        // then
        then(eventPublisher).should(never()).publishEvent(any());
    }
}
