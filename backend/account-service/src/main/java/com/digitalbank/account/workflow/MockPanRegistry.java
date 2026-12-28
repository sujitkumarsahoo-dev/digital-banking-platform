package com.digitalbank.account.workflow;

import com.digitalbank.account.entity.PanRecord;
import com.digitalbank.account.repository.PanRecordRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;

/** Reads made-up PANs from our own table instead of calling the tax department. */
@Component
@RequiredArgsConstructor
public class MockPanRegistry implements PanRegistry {

    private final PanRecordRepository panRepository;

    @Override
    public Optional<String> findHolderName(String pan) {
        return panRepository.findById(pan).map(PanRecord::getHolderName);
    }
}