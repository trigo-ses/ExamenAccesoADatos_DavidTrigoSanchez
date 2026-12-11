package com.davidtrigosanchez.dto;

import java.time.LocalDate;
import java.util.List;

public record MascotaRecord(
        Integer id,
        String nombre,
        String especie,
        LocalDate fechaNacimiento,
        String nombreDueno,
        String telefonoDueno,
        LocalDate ultimaVisita,
        List<VisitaRecord> visitas
) {}