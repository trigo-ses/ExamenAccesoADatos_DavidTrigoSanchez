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


        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            hibernateService.cerrar();
        }
    }
}