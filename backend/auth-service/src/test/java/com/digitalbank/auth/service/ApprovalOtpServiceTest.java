package com.digitalbank.auth.service;

import com.digitalbank.auth.entity.OtpChannel;
import com.digitalbank.auth.entity.OtpPurpose;
import com.digitalbank.auth.entity.User;
import com.digitalbank.auth.repository.UserRepository;
import com.digitalbank.auth.sender.OtpSender;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ApprovalOtpServiceTest {

    private static final Long RIYA = 3L;
    private static final String MOBILE = "8899001122";
    private static final String PAYEE = "500100000001";

    @Mock OtpService otpService;
    @Mock UserRepository userRepository;
    @Mock OtpSender smsSender;

    private ApprovalOtpService service;

    @BeforeEach
    void setUp() {
        service = new ApprovalOtpService(otpService, userRepository, List.of(smsSender));
    }

    @Test
    void send_goesToTheMobileWeHaveOnFile() {
        riyaExists();
        when(smsSender.channel()).thenReturn(OtpChannel.SMS);
        when(otpService.issue(MOBILE, OtpChannel.SMS, OtpPurpose.ADD_PAYEE, PAYEE)).thenReturn("123456");

        service.send(RIYA, OtpPurpose.ADD_PAYEE, PAYEE);

        verify(smsSender).send(MOBILE, "123456", OtpPurpose.ADD_PAYEE);
    }

    @Test
    void verify_checksTheSamePayee() {
        riyaExists();

        service.verify(RIYA, OtpPurpose.ADD_PAYEE, PAYEE, "123456");

        verify(otpService).verify(MOBILE, OtpPurpose.ADD_PAYEE, PAYEE, "123456");
    }

    @Test
    void loginCodes_cannotBeUsedHere() {
        assertThatThrownBy(() -> service.send(RIYA, OtpPurpose.LOGIN, PAYEE))
                .isInstanceOf(ResponseStatusException.class);
        verifyNoInteractions(otpService);
    }

    @Test
    void unknownCustomer_getsNoCode() {
        when(userRepository.findById(RIYA)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.send(RIYA, OtpPurpose.ADD_PAYEE, PAYEE))
                .isInstanceOf(ResponseStatusException.class);
        verifyNoInteractions(otpService);
    }

    private void riyaExists() {
        User riya = new User();
        riya.setId(RIYA);
        riya.setMobile(MOBILE);
        when(userRepository.findById(RIYA)).thenReturn(Optional.of(riya));   // new users are ACTIVE by default
    }
}