package com.davidtrigosanchez.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record VisitaRecord(
        Integer id,
        LocalDate fecha,
        String motivo,
        BigDecimal importe
) {}