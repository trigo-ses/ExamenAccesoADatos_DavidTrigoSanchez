package com.davidtrigosanchez.service;

import com.davidtrigosanchez.dto.MascotaRecord;
import com.davidtrigosanchez.dto.VisitaRecord;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class FicherosService {

    private final ObjectMapper mapper;

    public FicherosService() {
        this.mapper = new ObjectMapper();
        this.mapper.registerModule(new JavaTimeModule());
    }

    // H1: Cargar mascotas.json en memoria
    public List<MascotaRecord> leerMascotas(String rutaJson) throws IOException {
        File file = new File(rutaJson);
        return mapper.readValue(file, new TypeReference<List<MascotaRecord>>() {});
    }

    // H2: Generar agenda en fichero de texto para un día concreto
    public void generarAgenda(List<MascotaRecord> mascotas, LocalDate fecha, String rutaSalida) throws IOException {
        record LineaAgenda(String nombreMascota, String motivo) {}

        List<LineaAgenda> visitasDelDia = new ArrayList<>();

        for (MascotaRecord m : mascotas) {
            if (m.visitas() != null) {
                for (VisitaRecord v : m.visitas()) {
                    if (fecha.equals(v.fecha())) {
                        visitasDelDia.add(new LineaAgenda(m.nombre(), v.motivo()));
                    }
                }
            }
        }

        visitasDelDia.sort(Comparator.comparing(LineaAgenda::nombreMascota));

        try (BufferedWriter writer = new BufferedWriter(new FileWriter(rutaSalida))) {
            writer.write("AGENDA DEL " + fecha);
            writer.newLine();
            writer.write("=======================");
            writer.newLine();

            if (visitasDelDia.isEmpty()) {
                writer.write("No hay visitas programadas para este día.");
                writer.newLine();
            } else {
                for (LineaAgenda linea : visitasDelDia) {
                    writer.write(linea.nombreMascota() + " - " + linea.motivo());
                    writer.newLine();
                }
            }

            writer.newLine();
            writer.write("Total de visitas: " + visitasDelDia.size());
        }
    }
}