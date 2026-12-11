package com.davidtrigosanchez;

import com.davidtrigosanchez.dto.MascotaRecord;
import com.davidtrigosanchez.model.Mascota;
import com.davidtrigosanchez.model.Visita;
import com.davidtrigosanchez.service.FicherosService;
import com.davidtrigosanchez.service.HibernateService;
import com.davidtrigosanchez.service.JdbcService;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public class Main {
    public static void main(String[] args) {
        FicherosService ficherosService = new FicherosService();
        JdbcService jdbcService = new JdbcService();
        HibernateService hibernateService = new HibernateService();

        try {
            // H1: leerMascotas
            System.out.println("=== H1: leerMascotas ===");
            List<MascotaRecord> mascotasJson = ficherosService.leerMascotas("mascotas.json");
            mascotasJson.forEach(System.out::println);

            // H2: generarAgenda
            System.out.println("\n=== H2: generarAgenda ===");
            ficherosService.generarAgenda(mascotasJson, LocalDate.of(2026, 5, 18), "agenda_2026-05-18.txt");
            ficherosService.generarAgenda(mascotasJson, LocalDate.of(2026, 12, 25), "agenda_2026-12-25.txt");
            System.out.println("Agendas generadas correctamente.");

            // H3: importarMascotas
            System.out.println("\n=== H3: importarMascotas ===");
            System.out.println("1ª ejecución: " + jdbcService.importarMascotas(mascotasJson) + " insertadas.");
            System.out.println("2ª ejecución: " + jdbcService.importarMascotas(mascotasJson) + " insertadas.");













        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            hibernateService.cerrar();
        }
    }
}