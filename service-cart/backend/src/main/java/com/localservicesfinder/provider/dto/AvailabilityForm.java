package com.localservicesfinder.provider.dto;

import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

public class AvailabilityForm {

    private boolean busy;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate busyUntil;

    public boolean isBusy() {
        return busy;
    }

    public void setBusy(boolean busy) {
        this.busy = busy;
    }

    public LocalDate getBusyUntil() {
        return busyUntil;
    }

    public void setBusyUntil(LocalDate busyUntil) {
        this.busyUntil = busyUntil;
    }
}
