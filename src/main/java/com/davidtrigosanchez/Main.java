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

            // H4: registrarVisita
            System.out.println("\n=== H4: registrarVisita ===");
            jdbcService.registrarVisita(1, LocalDate.of(2026, 12, 11), "Primera vacuna", new BigDecimal("40.00"));
            System.out.println("Visita registrada para Luna (ID 1).");

            // H5: facturacionPorMascota
            System.out.println("\n=== H5: facturacionPorMascota ===");
            System.out.println("Facturación Nala (ID 3): " + jdbcService.facturacionPorMascota(3) + " €");

            // H6: guardarMascotaConVisitas
            System.out.println("\n=== H6: guardarMascotaConVisitas ===");
            Mascota nueva = new Mascota("Rocky", "Perro", LocalDate.of(2021, 5, 20), "Carlos Gómez", "611223344");
            nueva.addVisita(new Visita(LocalDate.of(2026, 10, 1), "Urgencia", new BigDecimal("95.00")));
            nueva.addVisita(new Visita(LocalDate.of(2026, 10, 15), "Revisión", new BigDecimal("30.00")));
            hibernateService.guardarMascotaConVisitas(nueva);
            System.out.println("Guardada mascota con ID: " + nueva.getId());

            // H7: buscarFichaCompleta
            System.out.println("\n=== H7: buscarFichaCompleta ===");
            Mascota ficha = hibernateService.buscarFichaCompleta(4);
            System.out.println(ficha);
            ficha.getVisitas().forEach(v -> System.out.println("  -> " + v));

            // H8: moverVisita
            System.out.println("\n=== H8: moverVisita ===");
            hibernateService.moverVisita(1, 1);
            System.out.println("Visita ID 1 movida a Luna (ID 1).");

            // H9: visitasCaras
            System.out.println("\n=== H9: visitasCaras ===");
            List<Visita> caras = hibernateService.visitasCaras(new BigDecimal("35.00"));
            for (Visita v : caras) {
                System.out.printf("Fecha: %s | Motivo: %s | Importe: %.2f € | Mascota: %s | Dueño: %s%n",
                        v.getFecha(), v.getMotivo(), v.getImporte(),
                        v.getMascota().getNombre(), v.getMascota().getNombreDueno());
            }

        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            hibernateService.cerrar();
        }
    }
}