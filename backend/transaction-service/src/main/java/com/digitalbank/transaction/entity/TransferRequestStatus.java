package com.digitalbank.transaction.entity;

/** WAITING = the code was sent. CONFIRMED = the right code came back, so it became a transaction. */
public enum TransferRequestStatus { WAITING, CONFIRMED }