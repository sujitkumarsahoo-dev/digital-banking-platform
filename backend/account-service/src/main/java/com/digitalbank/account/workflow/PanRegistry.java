package com.digitalbank.account.workflow;

import java.util.Optional;

/** Tells us who a PAN belongs to. A real tax-department client can replace the mock later. */
public interface PanRegistry {

    /** Empty if the PAN doesn't exist. */
    Optional<String> findHolderName(String pan);
}